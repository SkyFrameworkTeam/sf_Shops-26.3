package com.skyframework.shops.fabric;

import com.skyframework.shops.client.IncomeScreen;
import com.skyframework.shops.client.ManageScreen;
import com.skyframework.shops.client.ShopScreen;
import com.skyframework.shops.registry.ModContent;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.gui.screens.MenuScreens;

public class SfShopsFabricClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		MenuScreens.register(ModContent.SHOP_MENU.get(), ShopScreen::new);
		MenuScreens.register(ModContent.MANAGE_MENU.get(), ManageScreen::new);
		MenuScreens.register(ModContent.INCOME_MENU.get(), IncomeScreen::new);
		FabricClientNet.registerReceivers();
	}
}
