package com.skyframework.shops.economy;

import com.skyframework.shops.SfShops;
import com.skyframework.shops.config.ShopsConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreAccess;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

/**
 * Dinero guardado en un objetivo del marcador (scoreboard) de vanilla: la economia que usan muchos servidores y
 * datapacks, sin ningun mod. Solo se activa si {@code scoreboardObjective} tiene un nombre en la config; si el objetivo
 * no existe se crea (criterio dummy). Funciona igual en Fabric, NeoForge y Forge. El marcador guarda enteros de 32 bits:
 * un ingreso que pasaria de 2.147.483.647 se rechaza (la compra no se hace).
 */
final class ScoreboardEconomy implements EconomyProvider {
	private final MinecraftServer server;
	private final String objectiveName;

	private ScoreboardEconomy(MinecraftServer server, String objectiveName) {
		this.server = server;
		this.objectiveName = objectiveName;
	}

	static EconomyProvider tryCreate(MinecraftServer server) {
		String name = ShopsConfig.get().scoreboardObjective.trim();
		if (name.isEmpty()) {
			return null;
		}
		ScoreboardEconomy economy = new ScoreboardEconomy(server, name);
		economy.objective(); // lo crea ya si falta
		return economy;
	}

	private Objective objective() {
		Scoreboard scoreboard = server.getScoreboard();
		Objective objective = scoreboard.getObjective(objectiveName);
		if (objective == null) {
			objective = scoreboard.addObjective(objectiveName, ObjectiveCriteria.DUMMY, Component.literal(objectiveName),
					ObjectiveCriteria.RenderType.INTEGER, true, null);
			SfShops.LOGGER.info("Economia por marcador: creado el objetivo '{}'", objectiveName);
		}
		return objective;
	}

	private ScoreAccess score(ServerPlayer player) {
		return server.getScoreboard().getOrCreatePlayerScore(player, objective());
	}

	@Override
	public String id() {
		return "scoreboard";
	}

	@Override
	public long balance(ServerPlayer player) {
		return score(player).get();
	}

	@Override
	public boolean withdraw(ServerPlayer player, long amount) {
		ScoreAccess score = score(player);
		if (score.get() < amount) {
			return false;
		}
		score.set((int) (score.get() - amount));
		return true;
	}

	@Override
	public boolean deposit(ServerPlayer player, long amount) {
		ScoreAccess score = score(player);
		long next = score.get() + amount;
		if (next > Integer.MAX_VALUE) {
			return false;
		}
		score.set((int) next);
		return true;
	}

	@Override
	public String format(long amount) {
		return String.format("%,d %s", amount, objective().getDisplayName().getString());
	}
}
