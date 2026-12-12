package com.skyframework.shops.client;

import com.skyframework.shops.menu.AbstractShopMenu;
import com.skyframework.shops.network.ShopNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Solo cliente. Las plataformas entregan aqui los paquetes servidor -> cliente, ya en el hilo del juego. */
public final class ClientHooks {
	private ClientHooks() {
	}

	public static void handle(CustomPacketPayload payload) {
		Minecraft minecraft = Minecraft.getInstance();
		if (minecraft.player == null) {
			return;
		}
		if (payload instanceof ShopNetwork.SyncPayload sync) {
			if (minecraft.player.containerMenu instanceof AbstractShopMenu menu && menu.containerId == sync.containerId()) {
				menu.setView(sync.view());
				if (minecraft.gui.screen() instanceof ShopScreenBase<?> screen) {
					screen.onViewUpdated();
				}
			}
		} else if (payload instanceof ShopNetwork.MessagePayload message) {
			if (minecraft.gui.screen() instanceof ShopScreenBase<?> screen) {
				screen.showMessage(message.message());
			} else {
				minecraft.player.sendSystemMessage(message.message());
			}
		}
	}
}
