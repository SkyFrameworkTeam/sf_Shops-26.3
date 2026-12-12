package com.skyframework.shops.neoforge;

import com.skyframework.shops.SfShops;
import com.skyframework.shops.economy.Economies;
import com.skyframework.shops.shop.ShopTransactions;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;

@Mod(SfShops.MOD_ID)
public class SfShopsNeoForge {
	public SfShopsNeoForge(IEventBus modBus) {
		NeoForgePlatform platform = new NeoForgePlatform();
		SfShops.init(platform);
		platform.attach(modBus);
		NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
			Economies.reset();
			ShopTransactions.clearCooldowns();
		});
		if (FMLEnvironment.getDist() == Dist.CLIENT) {
			SfShopsNeoForgeClient.init(modBus);
		}
	}
}
