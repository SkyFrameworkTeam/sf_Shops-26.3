package com.skyframework.shops.economy;

import net.minecraft.server.level.ServerPlayer;

/**
 * Un mod o plugin de dinero. Las cantidades son enteros (la unidad minima de cada economia). Todos los metodos se
 * llaman en el hilo del servidor. Las implementaciones usan reflexion para que el mod de dinero sea opcional.
 */
public interface EconomyProvider {
	/** Id usado en la config ("cobbledollars", "common_economy_api", ...). */
	String id();

	/** Saldo actual, o -1 si no se puede leer. */
	long balance(ServerPlayer player);

	/** Resta {@code amount} si hay saldo suficiente. Devuelve false (sin cambiar nada) si no. */
	boolean withdraw(ServerPlayer player, long amount);

	/** Suma {@code amount}. Devuelve false si la economia lo rechaza. */
	boolean deposit(ServerPlayer player, long amount);

	/** Texto del importe para mostrar al jugador, p. ej. "1,250 CobbleDollars". */
	String format(long amount);
}
