package com.skyframework.shops.economy;

import com.skyframework.shops.SfShops;
import net.minecraft.server.level.ServerPlayer;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * Saro's Money Mod (mod id "saros__money_mod"; Forge, NeoForge y Fabric). Cuenta bancaria del jugador:
 * {@code de.sarocesch.sarosmoneymod.data.BalanceManager.getPlayerBalance(ServerPlayer): double} y
 * {@code updatePlayerBalance(ServerPlayer, double)}, que FIJA el saldo (comprobado en Forge 1.21.1 3.6.3 y Forge 26.3
 * 4.4.10: misma API). Su saldo admite decimales; las tiendas trabajan en unidades enteras (se ignoran los centimos al
 * comprobar el saldo, nunca se pierden: se resta/suma sobre el valor real).
 */
final class SarosMoneyEconomy implements EconomyProvider {
	static final String MOD_ID = "saros__money_mod";
	private static final String CLASS = "de.sarocesch.sarosmoneymod.data.BalanceManager";

	private final MethodHandle get;
	private final MethodHandle set;

	private SarosMoneyEconomy(MethodHandle get, MethodHandle set) {
		this.get = get;
		this.set = set;
	}

	static EconomyProvider tryCreate() throws ReflectiveOperationException {
		if (!SfShops.platform().isModLoaded(MOD_ID)) {
			return null;
		}
		Class<?> manager;
		try {
			manager = Class.forName(CLASS);
		} catch (ClassNotFoundException e) {
			return null; // otra version con otras clases
		}
		MethodHandles.Lookup lookup = MethodHandles.publicLookup();
		return new SarosMoneyEconomy(
				lookup.findStatic(manager, "getPlayerBalance", MethodType.methodType(double.class, ServerPlayer.class)),
				lookup.findStatic(manager, "updatePlayerBalance", MethodType.methodType(void.class, ServerPlayer.class, double.class)));
	}

	@Override
	public String id() {
		return "saros_money";
	}

	private double raw(ServerPlayer player) throws Throwable {
		return (double) get.invoke(player);
	}

	@Override
	public long balance(ServerPlayer player) {
		try {
			return (long) Math.floor(raw(player));
		} catch (Throwable t) {
			SfShops.LOGGER.error("Saro's Money: no se pudo leer el saldo", t);
			return -1;
		}
	}

	@Override
	public boolean withdraw(ServerPlayer player, long amount) {
		try {
			double current = raw(player);
			if (current < amount) {
				return false;
			}
			set.invoke(player, current - amount);
			return true;
		} catch (Throwable t) {
			SfShops.LOGGER.error("Saro's Money: no se pudo cobrar", t);
			return false;
		}
	}

	@Override
	public boolean deposit(ServerPlayer player, long amount) {
		try {
			set.invoke(player, raw(player) + amount);
			return true;
		} catch (Throwable t) {
			SfShops.LOGGER.error("Saro's Money: no se pudo ingresar", t);
			return false;
		}
	}

	@Override
	public String format(long amount) {
		return String.format("%,d €", amount);
	}
}
