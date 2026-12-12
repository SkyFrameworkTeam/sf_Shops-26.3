package com.skyframework.shops.economy;

import com.skyframework.shops.SfShops;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * Numismatic Overhaul, port de NeoForge 1.21.1 (mod id "numismaticoverhaul", paquete tallestred, comprobado en 2.0.1).
 * Usa el monedero del jugador: {@code tallestred.numismaticoverhaul.cap.CurrencyHolder.getValue(Player): long} y
 * {@code setValue(Player, long)} (este ultimo sincroniza con el cliente sin mensajes en el chat).
 */
final class NumismaticEconomy implements EconomyProvider {
	private static final String CLASS = "tallestred.numismaticoverhaul.cap.CurrencyHolder";

	private final MethodHandle get;
	private final MethodHandle set;

	private NumismaticEconomy(MethodHandle get, MethodHandle set) {
		this.get = get;
		this.set = set;
	}

	static EconomyProvider tryCreate() throws ReflectiveOperationException {
		if (!SfShops.platform().isModLoaded("numismaticoverhaul")) {
			return null;
		}
		Class<?> holder;
		try {
			holder = Class.forName(CLASS);
		} catch (ClassNotFoundException e) {
			return null; // otra version de Numismatic (p. ej. la original de Fabric) con otras clases
		}
		MethodHandles.Lookup lookup = MethodHandles.publicLookup();
		return new NumismaticEconomy(
				lookup.findStatic(holder, "getValue", MethodType.methodType(long.class, Player.class)),
				lookup.findStatic(holder, "setValue", MethodType.methodType(void.class, Player.class, long.class)));
	}

	@Override
	public String id() {
		return "numismatic";
	}

	@Override
	public long balance(ServerPlayer player) {
		try {
			return (long) get.invoke((Player) player);
		} catch (Throwable t) {
			SfShops.LOGGER.error("Numismatic: no se pudo leer el saldo", t);
			return -1;
		}
	}

	@Override
	public boolean withdraw(ServerPlayer player, long amount) {
		try {
			long current = (long) get.invoke((Player) player);
			if (current < amount) {
				return false;
			}
			set.invoke((Player) player, current - amount);
			return true;
		} catch (Throwable t) {
			SfShops.LOGGER.error("Numismatic: no se pudo cobrar", t);
			return false;
		}
	}

	@Override
	public boolean deposit(ServerPlayer player, long amount) {
		try {
			long current = (long) get.invoke((Player) player);
			set.invoke((Player) player, Math.addExact(current, amount));
			return true;
		} catch (Throwable t) {
			SfShops.LOGGER.error("Numismatic: no se pudo ingresar", t);
			return false;
		}
	}

	@Override
	public String format(long amount) {
		return String.format("%,d", amount);
	}
}
