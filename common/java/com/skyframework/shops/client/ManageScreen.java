package com.skyframework.shops.client;

import com.skyframework.shops.SfShops;
import com.skyframework.shops.menu.ManageMenu;
import com.skyframework.shops.network.ShopNetwork;
import com.skyframework.shops.shop.Offer;
import com.skyframework.shops.shop.ShopBlockEntity;
import com.skyframework.shops.shop.ShopView;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * Panel del dueno. Columna izquierda: editor de la oferta seleccionada (navegacion, lo que se vende, tipo de precio,
 * dinero o trueque, estado) y debajo el inventario. Columna derecha: stock (6 x 9) y la caja de ingresos. En la tienda
 * de administrador la columna derecha solo explica que el stock es infinito.
 */
public class ManageScreen extends ShopScreenBase<ManageMenu> {
	private static final int W = 356;
	private static final int LEFT = 10;
	private static final int LEFT_W = 164;
	private static final int RIGHT = 182;
	private static final int RIGHT_W = 166;

	private ThemedButton moneyMode;
	private ThemedButton barterMode;
	private EditBox moneyBox;
	private ThemedButton moneyOk;
	private ThemedButton incomeButton;
	private int lastSelected = -1;

	public ManageScreen(ManageMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, W, 238);
	}

	@Override
	protected void init() {
		super.init();
		int x = leftPos;
		int y = topPos;
		addRenderableWidget(closeButton(x + W - 22, y + 6));
		addRenderableWidget(button(x + LEFT, y + 24, 16, "<", ThemedButton.Style.NORMAL, ManageMenu.BUTTON_PREV, "sf_shops.gui.prev"));
		addRenderableWidget(button(x + LEFT + 18, y + 24, 16, ">", ThemedButton.Style.NORMAL, ManageMenu.BUTTON_NEXT, "sf_shops.gui.next"));
		addRenderableWidget(button(x + LEFT + LEFT_W - 34, y + 24, 16, "+", ThemedButton.Style.GREEN, ManageMenu.BUTTON_ADD, "sf_shops.gui.add_offer"));
		addRenderableWidget(button(x + LEFT + LEFT_W - 16, y + 24, 16, "-", ThemedButton.Style.RED, ManageMenu.BUTTON_DELETE, "sf_shops.gui.delete_offer"));

		moneyMode = addRenderableWidget(ThemedButton.of(x + 60, y + 74, 56, 14, Component.translatable("sf_shops.gui.price_money"),
				ThemedButton.Style.NORMAL, b -> setPriceType(Offer.PriceType.MONEY)));
		barterMode = addRenderableWidget(ThemedButton.of(x + 118, y + 74, 56, 14, Component.translatable("sf_shops.gui.price_barter"),
				ThemedButton.Style.NORMAL, b -> setPriceType(Offer.PriceType.BARTER)));

		moneyBox = addRenderableWidget(new EditBox(font, x + 27, y + 96, 100, 9, Component.translatable("sf_shops.gui.price")));
		moneyBox.setBordered(false);
		moneyBox.setTextColor(ShopTheme.TEXT);
		moneyBox.setTextColorUneditable(ShopTheme.DISABLED_TEXT);
		moneyBox.setHint(Component.translatable("sf_shops.gui.price_hint").withColor(0x7D6E5C));
		// 26.x: EditBox ya no tiene setFilter. Solo cifras (tambien al pegar): se quita lo demas al cambiar el valor.
		moneyBox.setResponder(text -> {
			String digits = text.replaceAll("\\D", "");
			if (!digits.equals(text)) {
				moneyBox.setValue(digits);
			}
		});
		moneyBox.setMaxLength(15);
		moneyOk = addRenderableWidget(ThemedButton.of(x + 134, y + 92, 40, 16, Component.translatable("sf_shops.gui.set"),
				ThemedButton.Style.GREEN, b -> sendMoney()));

		if (!menu.isAdminShop()) {
			incomeButton = addRenderableWidget(ThemedButton.of(x + RIGHT, y + 160, RIGHT_W, 20, Component.empty(),
					ThemedButton.Style.GOLD, b -> click(ManageMenu.BUTTON_INCOME)));
		}
		lastSelected = -1;
		onViewUpdated();
	}

	private ThemedButton button(int x, int y, int size, String label, ThemedButton.Style style, int id, String tooltip) {
		return ThemedButton.of(x, y, size, size, Component.literal(label), style, b -> click(id))
				.withTooltip(Component.translatable(tooltip));
	}

	private void click(int id) {
		minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
	}

	private void setPriceType(Offer.PriceType type) {
		ShopView.Entry entry = selectedEntry();
		if (entry != null && entry.offer().priceType() != type) {
			click(ManageMenu.BUTTON_TOGGLE_PRICE);
		}
	}

	private void sendMoney() {
		String text = moneyBox.getValue();
		if (!text.isEmpty()) {
			SfShops.platform().sendToServer(new ShopNetwork.SetMoneyPayload(menu.containerId, Long.parseLong(text)));
		}
	}

	private ShopView.Entry selectedEntry() {
		List<ShopView.Entry> offers = menu.view().offers();
		int index = menu.selectedIndex();
		return index >= 0 && index < offers.size() ? offers.get(index) : null;
	}

	@Override
	public void onViewUpdated() {
		if (moneyMode == null) {
			return;
		}
		ShopView.Entry entry = selectedEntry();
		boolean hasOffer = entry != null;
		boolean money = hasOffer && entry.offer().priceType() == Offer.PriceType.MONEY;
		moneyMode.active = hasOffer && menu.view().moneyAvailable();
		barterMode.active = hasOffer;
		moneyMode.setStyle(money ? ThemedButton.Style.GREEN : ThemedButton.Style.NORMAL);
		barterMode.setStyle(hasOffer && !money ? ThemedButton.Style.GREEN : ThemedButton.Style.NORMAL);
		moneyBox.setEditable(money);
		moneyOk.active = money;
		if (!money) {
			moneyBox.setFocused(false);
			moneyBox.setValue("");
		} else if (menu.selectedIndex() != lastSelected || !moneyBox.isFocused()) {
			moneyBox.setValue(entry.offer().money() > 0 ? String.valueOf(entry.offer().money()) : "");
		}
		lastSelected = menu.selectedIndex();
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		if (menu.selectedIndex() != lastSelected) {
			onViewUpdated(); // el indice seleccionado llega por DataSlot, a veces despues de la vista
		}
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (moneyBox.isFocused()) {
			if (event.isConfirmation()) { // Enter
				sendMoney();
				return true;
			}
			if (!event.isEscape()) { // Esc cierra la pantalla como siempre
				return moneyBox.keyPressed(event) || true;
			}
		}
		return super.keyPressed(event);
	}

	@Override
	protected void extractPanel(GuiGraphicsExtractor g, float partialTick, int mouseX, int mouseY) {
		int x = leftPos;
		int y = topPos;
		ShopTheme.panel(g, x, y, imageWidth, imageHeight);
		ShopView.Entry entry = selectedEntry();
		boolean money = entry != null && entry.offer().priceType() == Offer.PriceType.MONEY;

		// Plantillas (borde discontinuo): lo que se vende y los 3 objetos de trueque (atenuados con precio en dinero).
		ShopTheme.templateSlot(g, x + ManageMenu.RESULT_X, y + ManageMenu.RESULT_Y, entry == null);
		for (int i = 0; i < Offer.MAX_BARTER; i++) {
			ShopTheme.templateSlot(g, x + ManageMenu.BARTER_X + i * ManageMenu.BARTER_STEP, y + ManageMenu.BARTER_Y, entry == null || money);
		}
		// Caja del precio en dinero.
		g.fill(x + 22, y + 92, x + 130, y + 108, ShopTheme.OUTLINE);
		g.fill(x + 24, y + 94, x + 128, y + 106, money ? ShopTheme.SLOT : 0xFF2A221A);
		drawSlots(g, ManageMenu.TEMPLATE_SLOTS);

		if (menu.isAdminShop()) {
			ShopTheme.card(g, x + RIGHT, y + 24, RIGHT_W, 128);
		} else {
			ShopTheme.card(g, x + RIGHT, y + 186, RIGHT_W, 46);
		}
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		ShopView view = menu.view();
		List<ShopView.Entry> offers = view.offers();

		// Cabecera: titulo y chip rojo con las ofertas sin stock.
		Component title = Component.translatable(view.admin() ? "sf_shops.gui.manage_title_admin" : "sf_shops.gui.manage_title");
		g.text(font, title, LEFT, 10, ShopTheme.ACCENT, false);
		long outOfStock = offers.stream().filter(e -> e.offer().isComplete() && e.outOfStock()).count();
		if (outOfStock > 0) {
			ShopTheme.chip(g, font, Component.translatable(outOfStock == 1 ? "sf_shops.gui.offers_out_of_stock_one" : "sf_shops.gui.offers_out_of_stock", outOfStock), LEFT + font.width(title) + 8, 7,
					ShopTheme.WARN_BG, ShopTheme.WARN_TEXT);
		}

		// Columna izquierda: editor.
		ShopView.Entry entry = selectedEntry();
		Component nav = entry == null
				? Component.translatable("sf_shops.gui.no_offers_manage")
				: Component.translatable("sf_shops.gui.offer_n", menu.selectedIndex() + 1, offers.size());
		int navX = LEFT + 36;
		int navW = LEFT_W - 36 - 36;
		if (entry != null && font.width(nav) > navW) {
			nav = Component.literal((menu.selectedIndex() + 1) + " / " + offers.size());
		}
		ShopTheme.centered(g, font, nav, navX, 28, navW, ShopTheme.TEXT);

		g.text(font, Component.translatable("sf_shops.gui.selling"), LEFT, 44, ShopTheme.TEXT_2, false);
		ItemStack result = entry != null ? entry.offer().result() : ItemStack.EMPTY;
		if (entry == null) {
			drawClipped(g, Component.translatable("sf_shops.gui.no_offers_hint"), 36, 59, LEFT + LEFT_W - 36, ShopTheme.TEXT_2);
		} else if (result.isEmpty()) {
			drawClipped(g, Component.translatable("sf_shops.gui.template_empty"), 36, 59, LEFT + LEFT_W - 36, ShopTheme.TEXT_2);
		} else {
			drawClipped(g, result.getHoverName(), 36, 55, LEFT + LEFT_W - 36, ShopTheme.TEXT);
			drawClipped(g, Component.translatable("sf_shops.gui.per_purchase", result.getCount()), 36, 65, LEFT + LEFT_W - 36, ShopTheme.TEXT_2);
		}

		g.text(font, Component.translatable("sf_shops.gui.price_label"), LEFT, 77, ShopTheme.TEXT_2, false);
		ShopTheme.coin(g, LEFT + 2, 96, 1);
		g.text(font, Component.translatable("sf_shops.gui.or_barter"), LEFT, 117, ShopTheme.TEXT_2, false);

		if (entry != null) {
			if (!entry.offer().isComplete()) {
				drawClipped(g, Component.translatable("sf_shops.gui.incomplete_hint"), LEFT, 139, LEFT_W, ShopTheme.TEXT_2);
			} else if (entry.available() < 0) {
				drawClipped(g, Component.translatable("sf_shops.gui.unlimited_purchases"), LEFT, 139, LEFT_W, ShopTheme.TEXT_2);
			} else if (entry.outOfStock()) {
				ShopTheme.warning(g, font, Component.translatable("sf_shops.gui.offer_out_of_stock_warn"), LEFT, 135, LEFT_W);
			} else {
				drawClipped(g, Component.translatable("sf_shops.gui.remaining_purchases", entry.available()), LEFT, 139, LEFT_W, ShopTheme.ACCENT);
			}
		}

		// Columna derecha.
		if (view.admin()) {
			g.text(font, Component.translatable("sf_shops.gui.admin_stock_title"), RIGHT + 8, 32, ShopTheme.ACCENT, false);
			drawWrapped(g, Component.translatable("sf_shops.gui.admin_stock_text"), RIGHT + 8, 46, RIGHT_W - 16, ShopTheme.TEXT_2);
		} else {
			g.text(font, Component.translatable("sf_shops.gui.stock_header", ShopBlockEntity.SLOTS), RIGHT, 24, ShopTheme.ACCENT, false);
			drawClipped(g, Component.translatable("sf_shops.gui.stock_help"), RIGHT, 34, RIGHT_W, ShopTheme.TEXT_2);
			// Boton dorado: texto a la izquierda y dinero acumulado a la derecha.
			int textY = 166 + (incomeButton != null && incomeButton.isHovered() && minecraft.mouseHandler.isLeftPressed() ? 0 : -1);
			// Las etiquetas se dibujan despues de los botones: en el mismo estrato el texto ya queda encima del boton.
			g.text(font, Component.translatable("sf_shops.gui.income"), RIGHT + 8, textY, ShopTheme.GOLD, false);
			if (view.moneyAvailable()) {
				int mw = ShopTheme.moneyWidth(font, view.incomeMoney());
				ShopTheme.money(g, font, view.incomeMoney(), RIGHT + RIGHT_W - 8 - mw, textY, ShopTheme.GOLD);
			}
			drawWrapped(g, Component.translatable("sf_shops.gui.tips"), RIGHT + 8, 192, RIGHT_W - 16, ShopTheme.TEXT_2);
		}
	}

	private void drawWrapped(GuiGraphicsExtractor g, Component text, int x, int y, int width, int color) {
		for (FormattedCharSequence line : font.split(text, width)) {
			g.text(font, line, x, y, color, false);
			y += 10;
		}
	}
}
