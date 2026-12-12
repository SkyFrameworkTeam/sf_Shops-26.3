package com.skyframework.shops.neoforge;

import com.skyframework.shops.client.IncomeScreen;
import com.skyframework.shops.client.ManageScreen;
import com.skyframework.shops.client.ShopScreen;
import com.skyframework.shops.registry.ModContent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** Solo cliente. */
final class SfShopsNeoForgeClient {
	private SfShopsNeoForgeClient() {
	}

	static void init(IEventBus modBus) {
		modBus.addListener((RegisterMenuScreensEvent event) -> {
			event.register(ModContent.SHOP_MENU.get(), ShopScreen::new);
			event.register(ModContent.MANAGE_MENU.get(), ManageScreen::new);
			event.register(ModContent.INCOME_MENU.get(), IncomeScreen::new);
		});
	}
}
