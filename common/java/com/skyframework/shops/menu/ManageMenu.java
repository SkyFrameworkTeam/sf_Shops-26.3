package com.skyframework.shops.menu;

import com.skyframework.shops.config.ShopsConfig;
import com.skyframework.shops.economy.Economies;
import com.skyframework.shops.network.ShopNetwork;
import com.skyframework.shops.registry.ModContent;
import com.skyframework.shops.shop.Offer;
import com.skyframework.shops.shop.ShopBlockEntity;
import com.skyframework.shops.shop.ShopView;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Panel de gestion. Ranuras: 4 plantillas (lo que se vende + hasta 3 objetos de trueque), el stock real de la tienda
 * (solo tiendas de jugador) y el inventario del jugador. Las plantillas son "fantasma": poner un objeto encima copia
 * el objeto y su cantidad, sin consumirlo. Todos los cambios se aplican en el servidor.
 */
public class ManageMenu extends AbstractShopMenu {
	public static final int BUTTON_PREV = 0;
	public static final int BUTTON_NEXT = 1;
	public static final int BUTTON_ADD = 2;
	public static final int BUTTON_DELETE = 3;
	public static final int BUTTON_TOGGLE_PRICE = 4;
	public static final int BUTTON_INCOME = 5;

	public static final int TEMPLATE_SLOTS = 1 + Offer.MAX_BARTER;
	/** Posiciones de las ranuras (la pantalla usa las mismas). */
	public static final int RESULT_X = 12;
	public static final int RESULT_Y = 54;
	public static final int BARTER_X = 70;
	public static final int BARTER_STEP = 22;
	public static final int BARTER_Y = 113;
	public static final int STOCK_X = 184;
	public static final int STOCK_Y = 46;
	public static final int INVENTORY_X = 12;
	public static final int INVENTORY_Y = 156;

	private final boolean admin;
	private final Container templates = new SimpleContainer(TEMPLATE_SLOTS);
	private final DataSlot selected = DataSlot.standalone();
	private final int inventoryStart;

	/** Cliente. */
	public ManageMenu(int containerId, Inventory inventory, ShopOpenData data) {
		this(containerId, inventory, data.pos(), null, data.view(), new SimpleContainer(ShopBlockEntity.STOCK_SIZE), data.view().admin());
	}

	/** Servidor. */
	public ManageMenu(int containerId, Inventory inventory, ShopBlockEntity shop, ShopView view) {
		this(containerId, inventory, shop.getBlockPos(), shop, view, shop.stock(), shop.isAdmin());
	}

	private ManageMenu(int containerId, Inventory inventory, net.minecraft.core.BlockPos pos, ShopBlockEntity shop, ShopView view,
			Container stock, boolean admin) {
		super(ModContent.MANAGE_MENU.get(), containerId, pos, shop, view);
		this.admin = admin;
		addSlot(new TemplateSlot(templates, 0, RESULT_X, RESULT_Y));
		for (int i = 0; i < Offer.MAX_BARTER; i++) {
			addSlot(new TemplateSlot(templates, 1 + i, BARTER_X + i * BARTER_STEP, BARTER_Y));
		}
		if (!admin) {
			for (int row = 0; row < ShopBlockEntity.ROWS; row++) {
				for (int col = 0; col < 9; col++) {
					addSlot(new Slot(stock, col + row * 9, STOCK_X + col * 18, STOCK_Y + row * 18));
				}
			}
		}
		inventoryStart = slots.size();
		addPlayerInventory(inventory, INVENTORY_X, INVENTORY_Y);
		addDataSlot(selected);
		if (shop != null) {
			refreshTemplates();
		}
	}

	public boolean isAdminShop() {
		return admin;
	}

	public int selectedIndex() {
		return selected.get();
	}

	@Override
	public boolean isManager() {
		return true;
	}

	private Offer selectedOffer() {
		if (shop == null || shop.offers().isEmpty()) {
			return null;
		}
		int index = Math.max(0, Math.min(selected.get(), shop.offers().size() - 1));
		selected.set(index);
		return shop.offers().get(index);
	}

	/** Servidor: copia la oferta seleccionada a las plantillas. */
	private void refreshTemplates() {
		Offer offer = selectedOffer();
		templates.setItem(0, offer == null ? ItemStack.EMPTY : offer.result().copy());
		for (int i = 0; i < Offer.MAX_BARTER; i++) {
			templates.setItem(1 + i, offer == null ? ItemStack.EMPTY : offer.barter(i).copy());
		}
	}

	private void changed() {
		shop.markChanged();
		refreshTemplates();
		broadcastChanges();
		ShopNetwork.syncViewers(shop);
	}

	@Override
	public void clicked(int slotId, int button, ContainerInput clickType, Player player) {
		if (slotId >= 0 && slotId < TEMPLATE_SLOTS) {
			if (shop != null) {
				clickTemplate(slotId, button, clickType);
			}
			return;
		}
		super.clicked(slotId, button, clickType, player);
		if (shop != null) {
			ShopNetwork.syncViewers(shop); // el stock puede haber cambiado
		}
	}

	private void clickTemplate(int slotId, int button, ContainerInput clickType) {
		Offer offer = selectedOffer();
		if (offer == null) {
			return;
		}
		ItemStack current = templates.getItem(slotId);
		ItemStack carried = getCarried();
		ItemStack next = current;
		if (clickType == ContainerInput.QUICK_MOVE) {
			next = ItemStack.EMPTY;
		} else if (clickType == ContainerInput.PICKUP) {
			if (!carried.isEmpty()) {
				if (button == 0) {
					next = carried.copy();
				} else if (ItemStack.isSameItemSameComponents(current, carried)) {
					next = current.copyWithCount(Math.min(current.getCount() + 1, current.getMaxStackSize()));
				} else {
					next = carried.copyWithCount(1);
				}
			} else if (button == 0) {
				next = ItemStack.EMPTY;
			} else if (!current.isEmpty()) {
				next = current.copyWithCount(current.getCount() - 1);
			}
		} else {
			return;
		}
		if (slotId == 0) {
			offer.setResult(next);
		} else {
			offer.setBarter(slotId - 1, next);
		}
		changed();
	}

	@Override
	public boolean clickMenuButton(Player player, int id) {
		if (shop == null || !(player instanceof ServerPlayer serverPlayer)) {
			return true;
		}
		switch (id) {
			case BUTTON_PREV -> selected.set(Math.max(0, selected.get() - 1));
			case BUTTON_NEXT -> selected.set(Math.min(Math.max(0, shop.offers().size() - 1), selected.get() + 1));
			case BUTTON_ADD -> {
				if (shop.offers().size() >= ShopsConfig.get().maxOffers) {
					ShopNetwork.sendMessage(serverPlayer, Component.translatable("sf_shops.msg.max_offers", ShopsConfig.get().maxOffers).withStyle(ChatFormatting.RED));
					return true;
				}
				Offer offer = new Offer();
				if (Economies.get(serverPlayer.level().getServer()) != null) {
					offer.setPriceType(Offer.PriceType.MONEY);
				}
				shop.offers().add(offer);
				selected.set(shop.offers().size() - 1);
			}
			case BUTTON_DELETE -> {
				if (!shop.offers().isEmpty()) {
					shop.offers().remove(Math.min(selected.get(), shop.offers().size() - 1));
					selected.set(Math.max(0, selected.get() - 1));
				}
			}
			case BUTTON_TOGGLE_PRICE -> {
				Offer offer = selectedOffer();
				if (offer != null) {
					if (offer.priceType() == Offer.PriceType.BARTER && Economies.get(serverPlayer.level().getServer()) == null) {
						ShopNetwork.sendMessage(serverPlayer, Component.translatable("sf_shops.msg.money_unavailable").withStyle(ChatFormatting.RED));
						return true;
					}
					offer.setPriceType(offer.priceType() == Offer.PriceType.MONEY ? Offer.PriceType.BARTER : Offer.PriceType.MONEY);
				}
			}
			case BUTTON_INCOME -> {
				if (!admin && shop.isOwner(serverPlayer)) {
					ShopMenus.openIncome(serverPlayer, shop);
				}
				return true;
			}
			default -> {
				return false;
			}
		}
		changed();
		return true;
	}

	/** Servidor: precio en dinero de la oferta seleccionada (desde ShopActionPayload). */
	public void setMoney(ServerPlayer player, long amount) {
		Offer offer = selectedOffer();
		if (offer == null || amount < 0) {
			return;
		}
		if (Economies.get(player.level().getServer()) == null) {
			ShopNetwork.sendMessage(player, Component.translatable("sf_shops.msg.money_unavailable").withStyle(ChatFormatting.RED));
			return;
		}
		offer.setMoney(amount);
		offer.setPriceType(Offer.PriceType.MONEY);
		changed();
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		Slot slot = slots.get(index);
		if (!slot.hasItem() || index < TEMPLATE_SLOTS) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack original = stack.copy();
		if (index >= inventoryStart) {
			if (admin) {
				// En la tienda de administrador, mayusculas+clic en un objeto lo pone como "lo que se vende".
				Offer offer = selectedOffer();
				if (offer != null) {
					offer.setResult(stack.copy());
					changed();
				}
				return ItemStack.EMPTY;
			}
			if (!moveItemStackTo(stack, TEMPLATE_SLOTS, inventoryStart, false)) {
				return ItemStack.EMPTY;
			}
		} else if (!moveItemStackTo(stack, inventoryStart, slots.size(), true)) {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}
		return original;
	}

	/** Ranura de plantilla: no se puede meter ni sacar nada de verdad (los clics los gestiona {@link #clicked}). */
	private static final class TemplateSlot extends Slot {
		TemplateSlot(Container container, int index, int x, int y) {
			super(container, index, x, y);
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return false;
		}

		@Override
		public boolean mayPickup(Player player) {
			return false;
		}
	}
}
