package com.skyframework.shops.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.skyframework.shops.SfShops;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * config/sf_shops.json (mismo formato en Fabric y NeoForge). Se crea con valores por defecto y se reescribe al
 * cargar para que aparezcan las opciones nuevas. Recargable con /sf_shops reload.
 */
public final class ShopsConfig {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

	private static volatile ShopsConfig instance = new ShopsConfig();

	/** Ofertas maximas por tienda (1-27). */
	public int maxOffers = 9;
	/** Permitir precios en dinero. Sin un mod de economia instalado, el dinero queda desactivado de todas formas. */
	public boolean moneyEnabled = true;
	/**
	 * Mod de economia a usar: "auto" (el primero disponible), "cobbledollars", "common_economy_api",
	 * "numismatic", "saros_money", "vault", "scoreboard" o "none".
	 */
	public String economy = "auto";
	/** Solo para common_economy_api: id de la moneda (p. ej. "mimod:dinero"). Vacio = la primera disponible. */
	public String commonEconomyCurrency = "";
	/**
	 * Economia por marcador (scoreboard) de vanilla, sin mods: nombre del objetivo donde esta el dinero de cada jugador
	 * (p. ej. "dinero"; se crea si no existe). Vacio = desactivada.
	 */
	public String scoreboardObjective = "";
	/** Trueque: true = el objeto entregado debe ser identico al pedido (tipo + componentes); false = basta con el tipo. */
	public boolean barterMatchComponents = true;
	/** Avisar por chat al dueno (si esta conectado) cuando una oferta se queda sin stock. */
	public boolean notifyOwnerOutOfStock = true;
	/** Las tiendas de jugador resisten explosiones. Las de administrador siempre. */
	public boolean explosionProof = true;
	/** Ticks minimos entre dos compras del mismo jugador (proteccion contra clics rapidos). */
	public int purchaseCooldownTicks = 4;
	/** Compras maximas de una oferta de golpe en la ventana de compra (1-10000). */
	public int maxPurchaseQuantity = 64;

	public static ShopsConfig get() {
		return instance;
	}

	public static void load() {
		Path path = SfShops.platform().configDir().resolve(SfShops.MOD_ID + ".json");
		ShopsConfig loaded = null;
		if (Files.exists(path)) {
			try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
				loaded = GSON.fromJson(reader, ShopsConfig.class);
			} catch (IOException | JsonParseException e) {
				SfShops.LOGGER.error("No se pudo leer {}; se usan los valores por defecto", path, e);
			}
		}
		if (loaded == null) {
			loaded = new ShopsConfig();
		}
		loaded.maxOffers = Math.max(1, Math.min(27, loaded.maxOffers));
		loaded.purchaseCooldownTicks = Math.max(0, loaded.purchaseCooldownTicks);
		loaded.maxPurchaseQuantity = Math.max(1, Math.min(10000, loaded.maxPurchaseQuantity));
		if (loaded.economy == null || loaded.economy.isBlank()) {
			loaded.economy = "auto";
		}
		if (loaded.commonEconomyCurrency == null) {
			loaded.commonEconomyCurrency = "";
		}
		if (loaded.scoreboardObjective == null) {
			loaded.scoreboardObjective = "";
		}
		instance = loaded;
		try {
			Files.createDirectories(path.getParent());
			try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
				GSON.toJson(instance, writer);
			}
		} catch (IOException e) {
			SfShops.LOGGER.error("No se pudo escribir {}", path, e);
		}
	}
}
