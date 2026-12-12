package com.skyframework.shops.block;

import com.skyframework.shops.shop.ShopBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.permissions.Permissions;

/**
 * Tienda de administrador (stock infinito). Todo el mundo compra con clic derecho; los admins (nivel de permiso 2) la
 * gestionan con mayusculas + clic derecho y son los unicos que pueden romperla. Siempre resiste explosiones.
 */
public class AdminShopBlock extends ShopBlock {
	public AdminShopBlock(Properties properties) {
		super(properties);
	}

	@Override
	public boolean canManage(Player player, ShopBlockEntity shop) {
		return player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
	}

	@Override
	public boolean canBreak(Player player, ShopBlockEntity shop) {
		return player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
	}

	@Override
	protected boolean managesOnPlainClick(Player player, ShopBlockEntity shop) {
		return false;
	}

	@Override
	public float getExplosionResistance() {
		return 3_600_000.0F;
	}
}
