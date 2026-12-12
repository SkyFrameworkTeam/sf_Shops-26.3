package com.skyframework.shops.fabric;

import com.skyframework.shops.client.ClientHooks;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Solo cliente. */
final class FabricClientNet {
	private FabricClientNet() {
	}

	static void send(CustomPacketPayload payload) {
		ClientPlayNetworking.send(payload);
	}

	static void registerReceivers() {
		for (CustomPacketPayload.Type<?> type : FabricPlatform.S2C_TYPES) {
			register(type);
		}
	}

	private static <T extends CustomPacketPayload> void register(CustomPacketPayload.Type<T> type) {
		ClientPlayNetworking.registerGlobalReceiver(type, (payload, context) -> context.client().execute(() -> ClientHooks.handle(payload)));
	}
}
