package com.skyframework.shops.economy;

import com.skyframework.shops.SfShops;
import com.skyframework.shops.config.ShopsConfig;
import net.minecraft.server.MinecraftServer;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * Elige el proveedor de dinero segun la config ("auto" = el primero disponible en este orden). Se resuelve la primera
 * vez que hace falta con el servidor ya arrancado (Vault y Common Economy API necesitan el servidor).
 */
public final class Economies {
	private static final List<Candidate> CANDIDATES = List.of(
			new Candidate("cobbledollars", server -> CobbleDollarsEconomy.tryCreate()),
			new Candidate("common_economy_api", CommonEconomyApiEconomy::tryCreate),
			new Candidate("numismatic", server -> NumismaticEconomy.tryCreate()),
			new Candidate("saros_money", server -> SarosMoneyEconomy.tryCreate()),
			new Candidate("vault", server -> VaultEconomy.tryCreate()),
			// Ultimo: solo si se ha puesto un objetivo en la config (no hay "mod" que detectar).
			new Candidate("scoreboard", ScoreboardEconomy::tryCreate));

	private static EconomyProvider active;
	private static boolean resolved;

	@FunctionalInterface
	private interface Factory {
		EconomyProvider create(MinecraftServer server) throws Exception;
	}

	private record Candidate(String id, Factory factory) {
	}

	private Economies() {
	}

	/** El proveedor activo, o null si el dinero esta desactivado o no hay ninguno. */
	public static synchronized EconomyProvider get(MinecraftServer server) {
		if (!ShopsConfig.get().moneyEnabled) {
			return null;
		}
		if (!resolved && server != null) {
			resolved = true;
			active = resolve(server);
		}
		return active;
	}

	/** Tras /sf_shops reload o al parar el servidor. */
	public static synchronized void reset() {
		resolved = false;
		active = null;
	}

	private static EconomyProvider resolve(MinecraftServer server) {
		String wanted = ShopsConfig.get().economy.trim().toLowerCase();
		if (wanted.equals("none")) {
			SfShops.LOGGER.info("Economia desactivada en la config: solo trueque");
			return null;
		}
		List<String> tried = new ArrayList<>();
		for (Candidate candidate : CANDIDATES) {
			if (!wanted.equals("auto") && !wanted.equals(candidate.id())) {
				continue;
			}
			tried.add(candidate.id());
			try {
				EconomyProvider provider = candidate.factory().create(server);
				if (provider != null) {
					SfShops.LOGGER.info("Economia activa: {}", provider.id());
					return provider;
				}
			} catch (Throwable t) {
				SfShops.LOGGER.warn("No se pudo usar la economia {}: {}", candidate.id(), t.toString());
			}
		}
		SfShops.LOGGER.info("Ningun mod de economia disponible (probados: {}): las tiendas solo usaran trueque", tried);
		return null;
	}
}
