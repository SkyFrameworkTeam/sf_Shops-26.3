package com.skyframework.shops.economy;

import com.skyframework.shops.SfShops;
import com.skyframework.shops.config.ShopsConfig;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.lang.reflect.Method;
import java.util.Collection;

/**
 * Common Economy API de Patbox (Fabric, mod id "common-economy-api", comprobado en 1.1.1). Es la API comun de
 * economia en Fabric: cualquier mod de dinero que la implemente funciona con las tiendas. Clases usadas:
 * {@code eu.pb4.common.economy.api.CommonEconomy} (getCurrency/getCurrencies), {@code EconomyCurrency#provider()},
 * {@code EconomyProvider#getDefaultAccount(ServerPlayer, EconomyCurrency)} y en {@code EconomyAccount}:
 * balance(), canDecreaseBalance(long), decreaseBalance(long), increaseBalance(long), que devuelven
 * {@code EconomyTransaction#isSuccessful()}. Formato: {@code EconomyCurrency#formatValue(long, boolean)}.
 */
final class CommonEconomyApiEconomy implements EconomyProvider {
	private static final String API = "eu.pb4.common.economy.api.";

	private final Object currency;
	private final Object provider;
	private final Method getDefaultAccount;
	private final Method balance;
	private final Method canDecrease;
	private final Method decrease;
	private final Method increase;
	private final Method isSuccessful;
	private final Method formatValue;

	private CommonEconomyApiEconomy(Object currency) throws ReflectiveOperationException {
		this.currency = currency;
		Class<?> currencyClass = Class.forName(API + "EconomyCurrency");
		Class<?> providerClass = Class.forName(API + "EconomyProvider");
		Class<?> accountClass = Class.forName(API + "EconomyAccount");
		Class<?> transactionClass = Class.forName(API + "EconomyTransaction");
		this.provider = currencyClass.getMethod("provider").invoke(currency);
		this.getDefaultAccount = providerClass.getMethod("getDefaultAccount", ServerPlayer.class, currencyClass);
		this.balance = accountClass.getMethod("balance");
		this.canDecrease = accountClass.getMethod("canDecreaseBalance", long.class);
		this.decrease = accountClass.getMethod("decreaseBalance", long.class);
		this.increase = accountClass.getMethod("increaseBalance", long.class);
		this.isSuccessful = transactionClass.getMethod("isSuccessful");
		this.formatValue = currencyClass.getMethod("formatValue", long.class, boolean.class);
	}

	static EconomyProvider tryCreate(MinecraftServer server) throws ReflectiveOperationException {
		if (!SfShops.platform().isModLoaded("common-economy-api")) {
			return null;
		}
		Class<?> common = Class.forName(API + "CommonEconomy");
		Object currency;
		String wanted = ShopsConfig.get().commonEconomyCurrency.trim();
		if (!wanted.isEmpty()) {
			Identifier id = Identifier.tryParse(wanted);
			currency = id == null ? null
					: common.getMethod("getCurrency", MinecraftServer.class, Identifier.class).invoke(null, server, id);
			if (currency == null) {
				SfShops.LOGGER.warn("Common Economy API: no existe la moneda '{}'", wanted);
				return null;
			}
		} else {
			Collection<?> all = (Collection<?>) common.getMethod("getCurrencies", MinecraftServer.class).invoke(null, server);
			if (all == null || all.isEmpty()) {
				return null; // la API esta, pero ningun mod de dinero ha registrado una moneda
			}
			currency = all.iterator().next();
		}
		return new CommonEconomyApiEconomy(currency);
	}

	@Override
	public String id() {
		return "common_economy_api";
	}

	private Object account(ServerPlayer player) throws ReflectiveOperationException {
		return getDefaultAccount.invoke(provider, player, currency);
	}

	@Override
	public long balance(ServerPlayer player) {
		try {
			Object account = account(player);
			return account == null ? -1 : (long) balance.invoke(account);
		} catch (ReflectiveOperationException e) {
			SfShops.LOGGER.error("Common Economy API: no se pudo leer el saldo", e);
			return -1;
		}
	}

	@Override
	public boolean withdraw(ServerPlayer player, long amount) {
		try {
			Object account = account(player);
			if (account == null || !(boolean) isSuccessful.invoke(canDecrease.invoke(account, amount))) {
				return false;
			}
			return (boolean) isSuccessful.invoke(decrease.invoke(account, amount));
		} catch (ReflectiveOperationException e) {
			SfShops.LOGGER.error("Common Economy API: no se pudo cobrar", e);
			return false;
		}
	}

	@Override
	public boolean deposit(ServerPlayer player, long amount) {
		try {
			Object account = account(player);
			return account != null && (boolean) isSuccessful.invoke(increase.invoke(account, amount));
		} catch (ReflectiveOperationException e) {
			SfShops.LOGGER.error("Common Economy API: no se pudo ingresar", e);
			return false;
		}
	}

	@Override
	public String format(long amount) {
		try {
			return (String) formatValue.invoke(currency, amount, true);
		} catch (ReflectiveOperationException e) {
			return String.format("%,d", amount);
		}
	}
}
