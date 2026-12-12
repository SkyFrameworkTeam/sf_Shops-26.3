package com.skyframework.shops.forge;

import com.skyframework.shops.client.ClientHooks;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Solo se ejecuta en el cliente (paquetes servidor -> cliente). el canal de Forge (addMain) ya lo llama en el hilo del juego. */
final class ForgeClientBridge {
	private ForgeClientBridge() {
	}

	static void handle(CustomPacketPayload payload) {
		ClientHooks.handle(payload);
	}
}
