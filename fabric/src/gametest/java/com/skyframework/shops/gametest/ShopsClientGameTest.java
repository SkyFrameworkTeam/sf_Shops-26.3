package com.skyframework.shops.gametest;

import com.skyframework.shops.client.IncomeScreen;
import com.skyframework.shops.client.ManageScreen;
import com.skyframework.shops.client.ShopScreen;
import com.skyframework.shops.menu.ShopMenu;
import com.skyframework.shops.menu.ShopMenus;
import com.skyframework.shops.registry.ModContent;
import com.skyframework.shops.shop.Offer;
import com.skyframework.shops.shop.ShopBlockEntity;
import com.skyframework.shops.shop.ShopView;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.UUID;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Opens every Shops screen in a real client (26.x rewrote GUI rendering: strata instead of z, extract* methods, input
 * events) and takes a screenshot of each one (run/screenshots). Also makes one real purchase through the network.
 */
public final class ShopsClientGameTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try {
			run(context);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	private void run(ClientGameTestContext context) throws ReflectiveOperationException {
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			context.waitTicks(40);
			BlockPos[] positions = singleplayer.getServer().computeOnServer(server -> setup(server));
			context.waitTicks(20); // let the server sync the items given in setup to the client inventory

			// 1. Customer view of a player shop (owner is someone else).
			singleplayer.getServer().runOnServer(server -> ShopMenus.openShop(player(server), shop(server, positions[0])));
			context.waitForScreen(ShopScreen.class);
			context.waitTicks(10);
			context.takeScreenshot("sf_shops_01_shop");

			// 2. Purchase dialog for the first offer, with 2 purchases selected.
			context.runOnClient(client -> {
				ShopScreen screen = (ShopScreen) client.gui.screen();
				ShopView.Entry entry = ((ShopMenu) screen.getMenu()).view().offers().get(0);
				Method onBuy = ShopScreen.class.getDeclaredMethod("onBuy", ShopView.Entry.class);
				onBuy.setAccessible(true);
				onBuy.invoke(screen, entry);
			});
			context.waitTicks(5);
			context.takeScreenshot("sf_shops_02_purchase");

			// 3. Confirm through the real packet: the server validates and delivers.
			context.runOnClient(client -> {
				ShopScreen screen = (ShopScreen) client.gui.screen();
				Method confirm = ShopScreen.class.getDeclaredMethod("confirmPurchase", int.class, int.class);
				confirm.setAccessible(true);
				confirm.invoke(screen, 0, 2);
			});
			singleplayer.getServer().waitFor(server -> player(server).getInventory().countItem(Items.BREAD) == 8, 100);
			context.waitTicks(5);
			context.takeScreenshot("sf_shops_03_after_purchase");
			int emeralds = singleplayer.getServer().computeOnServer(server -> player(server).getInventory().countItem(Items.EMERALD));
			if (emeralds != 8) {
				throw new AssertionError("expected 8 emeralds left after buying twice, got " + emeralds);
			}

			// 4. Owner panel, 5. income box (now holds the 2 emeralds paid).
			singleplayer.getServer().runOnServer(server -> {
				ShopBlockEntity shop = shop(server, positions[0]);
				shop.setOwner(player(server));
				ShopMenus.openManage(player(server), shop);
			});
			context.waitForScreen(ManageScreen.class);
			context.waitTicks(10);
			context.takeScreenshot("sf_shops_04_manage");

			singleplayer.getServer().runOnServer(server -> ShopMenus.openIncome(player(server), shop(server, positions[0])));
			context.waitForScreen(IncomeScreen.class);
			context.waitTicks(10);
			context.takeScreenshot("sf_shops_05_income");

			// 6. Admin shop, customer view.
			singleplayer.getServer().runOnServer(server -> ShopMenus.openShop(player(server), shop(server, positions[1])));
			context.waitFor(client -> client.gui.screen() instanceof ShopScreen screen
					&& ((ShopMenu) screen.getMenu()).view().admin());
			context.waitTicks(10);
			context.takeScreenshot("sf_shops_06_admin");

			context.runOnClient(client -> client.player.closeContainer());
			context.waitTicks(5);
		}
	}

	private static BlockPos[] setup(MinecraftServer server) throws ReflectiveOperationException {
		ServerPlayer player = player(server);
		ServerLevel level = player.level();
		BlockPos playerShop = player.blockPosition().offset(2, 0, 0);
		BlockPos adminShop = player.blockPosition().offset(-2, 0, 0);
		level.setBlockAndUpdate(playerShop, ModContent.PLAYER_SHOP.get().defaultBlockState());
		level.setBlockAndUpdate(adminShop, ModContent.ADMIN_SHOP.get().defaultBlockState());

		ShopBlockEntity shop = shop(server, playerShop);
		// Someone else owns it, so the test player sees the customer screen.
		Field owner = ShopBlockEntity.class.getDeclaredField("owner");
		owner.setAccessible(true);
		owner.set(shop, UUID.randomUUID());
		Field ownerName = ShopBlockEntity.class.getDeclaredField("ownerName");
		ownerName.setAccessible(true);
		ownerName.set(shop, "Steve");
		shop.offers().add(offer(new ItemStack(Items.BREAD, 4), new ItemStack(Items.EMERALD, 1)));
		Offer sword = offer(new ItemStack(Items.DIAMOND_SWORD), new ItemStack(Items.EMERALD, 5));
		sword.setBarter(1, new ItemStack(Items.GOLD_INGOT, 2));
		sword.setBarter(2, new ItemStack(Items.IRON_INGOT, 3));
		shop.offers().add(sword);
		shop.offers().add(offer(new ItemStack(Items.CAKE), new ItemStack(Items.EMERALD, 2))); // no stock: greyed out
		shop.stock().setItem(0, new ItemStack(Items.BREAD, 32));
		shop.stock().setItem(1, new ItemStack(Items.DIAMOND_SWORD));

		ShopBlockEntity admin = shop(server, adminShop);
		admin.offers().add(offer(new ItemStack(Items.DIAMOND, 1), new ItemStack(Items.DIRT, 16)));
		admin.offers().add(offer(new ItemStack(Items.ENDER_PEARL, 4), new ItemStack(Items.EMERALD, 3)));

		player.getInventory().add(new ItemStack(Items.EMERALD, 10));
		player.getInventory().add(new ItemStack(Items.GOLD_INGOT, 2));
		return new BlockPos[] {playerShop, adminShop};
	}

	private static Offer offer(ItemStack result, ItemStack price) {
		Offer offer = new Offer();
		offer.setResult(result);
		offer.setPriceType(Offer.PriceType.BARTER);
		offer.setBarter(0, price);
		return offer;
	}

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().get(0);
	}

	private static ShopBlockEntity shop(MinecraftServer server, BlockPos pos) {
		return (ShopBlockEntity) player(server).level().getBlockEntity(pos);
	}
}
