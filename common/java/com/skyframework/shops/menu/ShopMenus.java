package com.skyframework.shops.menu;

import com.skyframework.shops.SfShops;
import com.skyframework.shops.shop.ShopBlockEntity;
import com.skyframework.shops.shop.ShopView;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;

/** Abre los menus de tienda (servidor). */
public final class ShopMenus {
	private ShopMenus() {
	}

	private static Component title(ShopBlockEntity shop) {
		return shop.isAdmin()
				? Component.translatable("sf_shops.title.admin_shop")
				: Component.translatable("sf_shops.title.player_shop", shop.ownerName());
	}

	public static void openShop(ServerPlayer player, ShopBlockEntity shop) {
		ShopView view = shop.view(player, false);
		SfShops.platform().openMenu(player,
				new SimpleMenuProvider((id, inventory, p) -> new ShopMenu(id, inventory, shop, view), title(shop)),
				new ShopOpenData(shop.getBlockPos(), view));
	}

	public static void openManage(ServerPlayer player, ShopBlockEntity shop) {
		ShopView view = shop.view(player, true);
		SfShops.platform().openMenu(player,
				new SimpleMenuProvider((id, inventory, p) -> new ManageMenu(id, inventory, shop, view), title(shop)),
				new ShopOpenData(shop.getBlockPos(), view));
	}

	public static void openIncome(ServerPlayer player, ShopBlockEntity shop) {
		ShopView view = shop.view(player, true);
		SfShops.platform().openMenu(player,
				new SimpleMenuProvider((id, inventory, p) -> new IncomeMenu(id, inventory, shop, view),
						Component.translatable("sf_shops.title.income")),
				new ShopOpenData(shop.getBlockPos(), view));
	}
}
