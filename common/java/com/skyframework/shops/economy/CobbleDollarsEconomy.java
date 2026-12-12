package com.skyframework.shops.economy;

import com.skyframework.shops.SfShops;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.math.BigInteger;

/**
 * CobbleDollars (Fabric y NeoForge, 2.0.0+Beta-5.1, comprobado en ambos jars). No tiene API publica documentada; se usan
 * las funciones estaticas de Kotlin de {@code fr.harmex.cobbledollars.common.utils.extensions.PlayerExtensionKt}:
 * {@code getCobbleDollars(Player): BigInteger} y {@code setCobbleDollars(Player, BigInteger)}. El saldo vive en los
 * datos sincronizados del jugador, asi que cambiarlo en el servidor llega solo al cliente.
 */
final class CobbleDollarsEconomy implements EconomyProvider {
	private static final String CLASS = "fr.harmex.cobbledollars.common.utils.extensions.PlayerExtensionKt";

	private final MethodHandle get;
	private final MethodHandle set;

	private CobbleDollarsEconomy(MethodHandle get, MethodHandle set) {
		this.get = get;
		this.set = set;
	}

	static EconomyProvider tryCreate() throws ReflectiveOperationException {
		if (!SfShops.platform().isModLoaded("cobbledollars")) {
			return null;
		}
		Class<?> ext = Class.forName(CLASS);
		MethodHandles.Lookup lookup = MethodHandles.publicLookup();
		MethodHandle get = lookup.findStatic(ext, "getCobbleDollars", MethodType.methodType(BigInteger.class, Player.class));
		MethodHandle set = lookup.findStatic(ext, "setCobbleDollars", MethodType.methodType(void.class, Player.class, BigInteger.class));
		return new CobbleDollarsEconomy(get, set);
	}

	@Override
	public String id() {
		return "cobbledollars";
	}

	private BigInteger raw(ServerPlayer player) throws Throwable {
		BigInteger value = (BigInteger) get.invoke((Player) player);
		return value == null ? BigInteger.ZERO : value;
	}

	@Override
	public long balance(ServerPlayer player) {
		try {
			BigInteger value = raw(player);
			return value.bitLength() < 63 ? value.longValue() : Long.MAX_VALUE;
		} catch (Throwable t) {
			SfShops.LOGGER.error("CobbleDollars: no se pudo leer el saldo", t);
			return -1;
		}
	}

	@Override
	public boolean withdraw(ServerPlayer player, long amount) {
		try {
			BigInteger current = raw(player);
			BigInteger price = BigInteger.valueOf(amount);
			if (current.compareTo(price) < 0) {
				return false;
			}
			set.invoke((Player) player, current.subtract(price));
			return true;
		} catch (Throwable t) {
			SfShops.LOGGER.error("CobbleDollars: no se pudo cobrar", t);
			return false;
		}
	}

	@Override
	public boolean deposit(ServerPlayer player, long amount) {
		try {
			set.invoke((Player) player, raw(player).add(BigInteger.valueOf(amount)));
			return true;
		} catch (Throwable t) {
			SfShops.LOGGER.error("CobbleDollars: no se pudo ingresar", t);
			return false;
		}
	}

	@Override
	public String format(long amount) {
		return String.format("%,d CobbleDollars", amount);
	}
}
