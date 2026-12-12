package com.skyframework.shops.neoforge;

import com.skyframework.shops.client.ClientHooks;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Solo se ejecuta en el cliente (paquetes servidor -> cliente). NeoForge ya lo llama en el hilo del juego. */
final class NeoForgeClientBridge {
	private NeoForgeClientBridge() {
	}

	static void handle(CustomPacketPayload payload) {
		ClientHooks.handle(payload);
	}
}
