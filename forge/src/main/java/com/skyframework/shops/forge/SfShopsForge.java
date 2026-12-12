package com.skyframework.shops.forge;

import com.skyframework.shops.SfShops;
import com.skyframework.shops.economy.Economies;
import com.skyframework.shops.shop.ShopTransactions;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.bus.BusGroup;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;

@Mod(SfShops.MOD_ID)
public class SfShopsForge {
	public SfShopsForge(FMLJavaModLoadingContext context) {
		BusGroup modBusGroup = context.getModBusGroup();
		ForgePlatform platform = new ForgePlatform();
		SfShops.init(platform);
		platform.attach(modBusGroup);
		ServerStoppedEvent.BUS.addListener(event -> {
			Economies.reset();
			ShopTransactions.clearCooldowns();
		});
		if (FMLEnvironment.dist == Dist.CLIENT) {
			SfShopsForgeClient.init(modBusGroup);
		}
	}
}
