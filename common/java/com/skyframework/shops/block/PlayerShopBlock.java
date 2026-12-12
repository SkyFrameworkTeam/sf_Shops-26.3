package com.skyframework.shops.block;

import com.skyframework.shops.shop.ShopBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.permissions.Permissions;

/** Tienda de jugador: el dueno la gestiona con clic derecho y es el unico que la rompe (y los admins, para moderar). */
public class PlayerShopBlock extends ShopBlock {
	public PlayerShopBlock(Properties properties) {
		super(properties);
	}

	@Override
	public boolean canManage(Player player, ShopBlockEntity shop) {
		return shop.isOwner(player);
	}

	@Override
	public boolean canBreak(Player player, ShopBlockEntity shop) {
		return shop.isOwner(player) || player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
	}

	@Override
	protected boolean managesOnPlainClick(Player player, ShopBlockEntity shop) {
		return true;
	}
}
