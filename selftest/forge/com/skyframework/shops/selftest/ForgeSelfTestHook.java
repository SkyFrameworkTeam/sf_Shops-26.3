package com.skyframework.shops.selftest;

import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Solo desarrollo (-Pselftest=true, -Dsfshops.selftest=true). Al arrancar fuerza la carga de los chunks de la prueba y la
 * lanza 40 ticks despues: en 26.x no hay chunks de spawn siempre cargados y, recien arrancado, un chunk sin jugadores
 * no tiene entidades activas (ni un objeto soltado por vanilla aparece).
 */
@Mod.EventBusSubscriber(modid = "sf_shops")
public final class ForgeSelfTestHook {
	private static int countdown = -1;

	private ForgeSelfTestHook() {
	}

	@SubscribeEvent
	public static void onStarted(ServerStartedEvent event) {
		if (ShopsSelfTest.enabled()) {
			ShopsSelfTest.prepare(event.getServer());
			countdown = 40;
		}
	}

	@SubscribeEvent
	public static void onTick(TickEvent.ServerTickEvent.Post event) {
		if (countdown > 0 && --countdown == 0) {
			ShopsSelfTest.run(event.server());
		}
	}
}
