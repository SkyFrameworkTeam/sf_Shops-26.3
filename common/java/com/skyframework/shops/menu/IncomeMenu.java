package com.skyframework.shops.menu;

import com.skyframework.shops.economy.EconomyProvider;
import com.skyframework.shops.economy.Economies;
import com.skyframework.shops.network.ShopNetwork;
import com.skyframework.shops.registry.ModContent;
import com.skyframework.shops.shop.ShopBlockEntity;
import com.skyframework.shops.shop.ShopView;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Caja de ingresos (solo el dueno): los objetos cobrados por trueque (solo se pueden sacar) y el dinero acumulado,
 * que se pasa a la cuenta del dueno con el boton "Retirar".
 */
public class IncomeMenu extends AbstractShopMenu {
	public static final int BUTTON_WITHDRAW_MONEY = 0;
	public static final int BUTTON_BACK = 1;
	public static final int INCOME_X = 184;
	public static final int INCOME_Y = 46;
	public static final int INVENTORY_X = 12;
	public static final int INVENTORY_Y = 156;

	/** Cliente. */
	public IncomeMenu(int containerId, Inventory inventory, ShopOpenData data) {
		this(containerId, inventory, data.pos(), null, data.view(), new SimpleContainer(ShopBlockEntity.INCOME_SIZE));
	}

	/** Servidor. */
	public IncomeMenu(int containerId, Inventory inventory, ShopBlockEntity shop, ShopView view) {
		this(containerId, inventory, shop.getBlockPos(), shop, view, shop.incomeItems());
	}

	private IncomeMenu(int containerId, Inventory inventory, net.minecraft.core.BlockPos pos, ShopBlockEntity shop, ShopView view, Container income) {
		super(ModContent.INCOME_MENU.get(), containerId, pos, shop, view);
		for (int row = 0; row < ShopBlockEntity.ROWS; row++) {
			for (int col = 0; col < 9; col++) {
				addSlot(new Slot(income, col + row * 9, INCOME_X + col * 18, INCOME_Y + row * 18) {
					@Override
					public boolean mayPlace(ItemStack stack) {
						return false;
					}
				});
			}
		}
		addPlayerInventory(inventory, INVENTORY_X, INVENTORY_Y);
	}

	@Override
	public boolean isManager() {
		return true;
	}

	@Override
	public boolean stillValid(Player player) {
		return super.stillValid(player) && (shop == null || shop.isOwner(player));
	}

	@Override
	public boolean clickMenuButton(Player player, int id) {
		if (id == BUTTON_BACK && shop != null && player instanceof ServerPlayer serverPlayer && shop.isOwner(player)) {
			ShopMenus.openManage(serverPlayer, shop);
			return true;
		}
		if (id != BUTTON_WITHDRAW_MONEY || shop == null || !(player instanceof ServerPlayer serverPlayer) || !shop.isOwner(player)) {
			return true;
		}
		long amount = shop.incomeMoney();
		EconomyProvider economy = Economies.get(serverPlayer.level().getServer());
		if (amount <= 0) {
			ShopNetwork.sendMessage(serverPlayer, Component.translatable("sf_shops.msg.no_money_income").withStyle(ChatFormatting.YELLOW));
		} else if (economy == null) {
			ShopNetwork.sendMessage(serverPlayer, Component.translatable("sf_shops.msg.money_unavailable").withStyle(ChatFormatting.RED));
		} else if (economy.deposit(serverPlayer, amount)) {
			shop.setIncomeMoney(0);
			ShopNetwork.sendMessage(serverPlayer, Component.translatable("sf_shops.msg.withdrawn", economy.format(amount)).withStyle(ChatFormatting.GREEN));
			ShopNetwork.syncViewers(shop);
		} else {
			ShopNetwork.sendMessage(serverPlayer, Component.translatable("sf_shops.msg.withdraw_failed").withStyle(ChatFormatting.RED));
		}
		return true;
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		Slot slot = slots.get(index);
		if (!slot.hasItem() || index >= ShopBlockEntity.INCOME_SIZE) {
			return ItemStack.EMPTY; // del inventario a la caja no se puede
		}
		ItemStack stack = slot.getItem();
		ItemStack original = stack.copy();
		if (!moveItemStackTo(stack, ShopBlockEntity.INCOME_SIZE, slots.size(), true)) {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}
		return original;
	}
}
