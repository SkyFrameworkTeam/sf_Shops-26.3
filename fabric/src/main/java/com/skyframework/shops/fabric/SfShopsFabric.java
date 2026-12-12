package com.skyframework.shops.fabric;

import com.skyframework.shops.SfShops;
import com.skyframework.shops.economy.Economies;
import com.skyframework.shops.shop.ShopTransactions;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

public class SfShopsFabric implements ModInitializer {
	@Override
	public void onInitialize() {
		SfShops.init(new FabricPlatform());
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			Economies.reset();
			ShopTransactions.clearCooldowns();
		});
	}
}
