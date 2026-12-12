package com.skyframework.shops.menu;

import com.skyframework.shops.shop.ShopBlockEntity;
import com.skyframework.shops.shop.ShopView;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;

/**
 * Base de los menus de tienda. En el servidor tiene la tienda real; en el cliente solo la ultima {@link ShopView}
 * recibida. Se cierra solo si la tienda desaparece o el jugador se aleja.
 */
public abstract class AbstractShopMenu extends AbstractContainerMenu {
	protected final BlockPos pos;
	/** Solo en el servidor. */
	protected final ShopBlockEntity shop;
	/** Solo en el cliente: lo que se pinta. */
	private ShopView view;

	protected AbstractShopMenu(MenuType<?> type, int containerId, BlockPos pos, ShopBlockEntity shop, ShopView view) {
		super(type, containerId);
		this.pos = pos;
		this.shop = shop;
		this.view = view;
	}

	public BlockPos pos() {
		return pos;
	}

	public ShopBlockEntity shop() {
		return shop;
	}

	public ShopView view() {
		return view;
	}

	public void setView(ShopView view) {
		this.view = view;
	}

	/** El menu de gestion ve tambien las ofertas incompletas. */
	public abstract boolean isManager();

	@Override
	public boolean stillValid(Player player) {
		if (shop == null) {
			return true; // cliente: decide el servidor
		}
		return !shop.isRemoved() && player.level().getBlockEntity(pos) == shop
				&& player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
	}

	protected void addPlayerInventory(Inventory inventory, int x, int y) {
		for (int row = 0; row < 3; row++) {
			for (int col = 0; col < 9; col++) {
				addSlot(new Slot(inventory, col + row * 9 + 9, x + col * 18, y + row * 18));
			}
		}
		for (int col = 0; col < 9; col++) {
			addSlot(new Slot(inventory, col, x + col * 18, y + 58));
		}
	}
}
