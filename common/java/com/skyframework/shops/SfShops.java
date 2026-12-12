package com.skyframework.shops;

import com.skyframework.shops.command.ShopsCommand;
import com.skyframework.shops.config.ShopsConfig;
import com.skyframework.shops.network.ShopNetwork;
import com.skyframework.shops.platform.Platform;
import com.skyframework.shops.registry.ModContent;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Punto de entrada comun. Cada loader crea su {@link Platform} y llama a {@link #init(Platform)}. */
public final class SfShops {
	public static final String MOD_ID = "sf_shops";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	private static Platform platform;

	private SfShops() {
	}

	public static void init(Platform loaderPlatform) {
		platform = loaderPlatform;
		ShopsConfig.load();
		ModContent.init();
		ShopNetwork.init();
		platform.registerCommands(ShopsCommand::register);
	}

	public static Platform platform() {
		return platform;
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
