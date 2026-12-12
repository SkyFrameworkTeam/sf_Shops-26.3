package com.skyframework.shops.economy;

import com.skyframework.shops.SfShops;
import net.minecraft.server.level.ServerPlayer;

import java.lang.reflect.Method;
import java.util.Collection;
import java.util.UUID;

/**
 * Vault (plugins de economia de Bukkit/Spigot/Paper), solo en servidores hibridos que cargan mods y plugins a la vez
 * (Arclight, Mohist, Youer...). Vault vive en el classloader de plugins, asi que la clase
 * {@code net.milkbowl.vault.economy.Economy} se obtiene a traves de {@code Bukkit.getServicesManager()} en vez de
 * Class.forName. Metodos estandar de la API de Vault: getBalance/withdrawPlayer/depositPlayer(OfflinePlayer, double),
 * EconomyResponse#transactionSuccess() y format(double). NO se puede probar fuera de un servidor hibrido.
 */
final class VaultEconomy implements EconomyProvider {
	private static final String ECONOMY = "net.milkbowl.vault.economy.Economy";

	private final Object economy;
	private final Method getOfflinePlayer;
	private final Method getBalance;
	private final Method withdrawPlayer;
	private final Method depositPlayer;
	private final Method transactionSuccess;
	private final Method format;

	private VaultEconomy(Object economy, Class<?> economyClass, Class<?> bukkit, Class<?> offlinePlayer) throws ReflectiveOperationException {
		this.economy = economy;
		this.getOfflinePlayer = bukkit.getMethod("getOfflinePlayer", UUID.class);
		this.getBalance = economyClass.getMethod("getBalance", offlinePlayer);
		this.withdrawPlayer = economyClass.getMethod("withdrawPlayer", offlinePlayer, double.class);
		this.depositPlayer = economyClass.getMethod("depositPlayer", offlinePlayer, double.class);
		this.transactionSuccess = withdrawPlayer.getReturnType().getMethod("transactionSuccess");
		this.format = economyClass.getMethod("format", double.class);
	}

	static EconomyProvider tryCreate() throws ReflectiveOperationException {
		Class<?> bukkit;
		try {
			bukkit = Class.forName("org.bukkit.Bukkit");
		} catch (ClassNotFoundException e) {
			return null; // no es un servidor hibrido
		}
		Object services = bukkit.getMethod("getServicesManager").invoke(null);
		Collection<?> known = (Collection<?>) services.getClass().getMethod("getKnownServices").invoke(services);
		for (Object service : known) {
			if (service instanceof Class<?> economyClass && economyClass.getName().equals(ECONOMY)) {
				Object registration = services.getClass().getMethod("getRegistration", Class.class).invoke(services, economyClass);
				if (registration == null) {
					return null;
				}
				Object economy = registration.getClass().getMethod("getProvider").invoke(registration);
				Class<?> offlinePlayer = Class.forName("org.bukkit.OfflinePlayer", false, bukkit.getClassLoader());
				return economy == null ? null : new VaultEconomy(economy, economyClass, bukkit, offlinePlayer);
			}
		}
		return null;
	}

	@Override
	public String id() {
		return "vault";
	}

	private Object offline(ServerPlayer player) throws ReflectiveOperationException {
		return getOfflinePlayer.invoke(null, player.getUUID());
	}

	@Override
	public long balance(ServerPlayer player) {
		try {
			return (long) Math.floor((double) getBalance.invoke(economy, offline(player)));
		} catch (ReflectiveOperationException e) {
			SfShops.LOGGER.error("Vault: no se pudo leer el saldo", e);
			return -1;
		}
	}

	@Override
	public boolean withdraw(ServerPlayer player, long amount) {
		try {
			Object who = offline(player);
			if ((double) getBalance.invoke(economy, who) < amount) {
				return false;
			}
			return (boolean) transactionSuccess.invoke(withdrawPlayer.invoke(economy, who, (double) amount));
		} catch (ReflectiveOperationException e) {
			SfShops.LOGGER.error("Vault: no se pudo cobrar", e);
			return false;
		}
	}

	@Override
	public boolean deposit(ServerPlayer player, long amount) {
		try {
			return (boolean) transactionSuccess.invoke(depositPlayer.invoke(economy, offline(player), (double) amount));
		} catch (ReflectiveOperationException e) {
			SfShops.LOGGER.error("Vault: no se pudo ingresar", e);
			return false;
		}
	}

	@Override
	public String format(long amount) {
		try {
			return (String) format.invoke(economy, (double) amount);
		} catch (ReflectiveOperationException e) {
			return String.format("%,d", amount);
		}
	}
}
