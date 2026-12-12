package com.skyframework.shops.client;

import com.skyframework.shops.SfShops;
import com.skyframework.shops.menu.ShopMenu;
import com.skyframework.shops.network.ShopNetwork;
import com.skyframework.shops.registry.ModContent;
import com.skyframework.shops.shop.Offer;
import com.skyframework.shops.shop.ShopView;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Escaparate: cabecera (icono, titulo, saldo, X) y lista de ofertas en filas (objeto, flecha, precio y boton
 * "Comprar"). Las ofertas sin stock se ven atenuadas con el boton gris "Sin stock". "Comprar" abre la ventana de compra
 * ({@link PurchaseDialog}), que es la que envia la compra al servidor.
 */
public class ShopScreen extends ShopScreenBase<ShopMenu> {
	private static final int W = 280;
	private static final int ROWS = 6;
	private static final int ROW_HEIGHT = 26;
	private static final int LIST_Y = 38;
	private static final int BUTTON_WIDTH = 64;
	private static final int FOOTER = 28;

	private final List<ThemedButton> buyButtons = new ArrayList<>();
	private ThemedButton closeButton;
	private PurchaseDialog dialog;
	private int scroll;
	private ItemStack hoveredStack = ItemStack.EMPTY;

	public ShopScreen(ShopMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, W, LIST_Y + ROWS * ROW_HEIGHT + FOOTER);
	}

	@Override
	protected void init() {
		super.init();
		closeButton = addRenderableWidget(closeButton(leftPos + W - 22, topPos + 8));
		rebuildButtons();
		if (dialog != null) {
			dialog.layout(width, height); // cambio de tamano de ventana con la compra abierta
		}
		updateVisibility();
	}

	@Override
	public void onViewUpdated() {
		List<ShopView.Entry> offers = menu.view().offers();
		scroll = Math.max(0, Math.min(scroll, Math.max(0, offers.size() - ROWS)));
		rebuildButtons();
		if (dialog != null) {
			dialog.refresh(menu.view());
		}
		updateVisibility();
	}

	/** Con la ventana de compra abierta, los botones del escaparate no se ven ni se pueden pulsar. */
	private void updateVisibility() {
		boolean visible = dialog == null;
		buyButtons.forEach(b -> b.visible = visible);
		if (closeButton != null) {
			closeButton.visible = visible;
		}
	}

	void closeDialog() {
		dialog = null;
		updateVisibility();
	}

	void confirmPurchase(int offerIndex, int quantity) {
		SfShops.platform().sendToServer(new ShopNetwork.BuyPayload(menu.containerId, offerIndex, quantity));
		closeDialog();
	}

	@Override
	protected boolean overlayOpen() {
		return dialog != null;
	}

	@Override
	protected void extractOverlay(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		if (dialog != null) {
			dialog.extract(g, mouseX, mouseY, partialTick);
		}
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (dialog != null) {
			return dialog.mouseClicked(event, doubleClick);
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (dialog != null && event.isEscape()) { // Esc: cierra solo la ventana de compra
			closeDialog();
			return true;
		}
		return super.keyPressed(event);
	}

	private int buttonX() {
		return W - 12 - BUTTON_WIDTH;
	}

	private void rebuildButtons() {
		buyButtons.forEach(this::removeWidget);
		buyButtons.clear();
		List<ShopView.Entry> offers = menu.view().offers();
		for (int row = 0; row < ROWS && scroll + row < offers.size(); row++) {
			ShopView.Entry entry = offers.get(scroll + row);
			ThemedButton button = ThemedButton.of(leftPos + buttonX(), topPos + LIST_Y + row * ROW_HEIGHT + 2, BUTTON_WIDTH, 20,
					Component.translatable("sf_shops.gui.buy"), ThemedButton.Style.GREEN, b -> onBuy(entry));
			button.active = !entry.outOfStock();
			button.setDisabledMessage(Component.translatable("sf_shops.gui.out_of_stock"));
			button.withTooltip(entry.available() < 0
					? Component.translatable("sf_shops.gui.unlimited_purchases")
					: Component.translatable("sf_shops.gui.remaining_purchases", entry.available()));
			buyButtons.add(addRenderableWidget(button));
		}
	}

	protected void onBuy(ShopView.Entry entry) {
		dialog = new PurchaseDialog(this, entry);
		dialog.layout(width, height);
		updateVisibility();
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (dialog != null) {
			return true;
		}
		int max = Math.max(0, menu.view().offers().size() - ROWS);
		int next = Math.max(0, Math.min(max, scroll - (int) Math.signum(scrollY)));
		if (next != scroll) {
			scroll = next;
			rebuildButtons();
		}
		return true;
	}

	@Override
	protected void extractPanel(GuiGraphicsExtractor g, float partialTick, int mouseX, int mouseY) {
		int x = leftPos;
		int y = topPos;
		ShopTheme.panel(g, x, y, imageWidth, imageHeight);
		ShopTheme.card(g, x + 8, y + 8, 24, 24);
		List<ShopView.Entry> offers = menu.view().offers();
		for (int row = 0; row < ROWS && scroll + row < offers.size(); row++) {
			ShopTheme.card(g, x + 8, y + LIST_Y + row * ROW_HEIGHT, W - 16, ROW_HEIGHT - 2);
		}
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		ShopView view = menu.view();
		List<ShopView.Entry> offers = view.offers();
		g.item(new ItemStack(view.admin() ? ModContent.ADMIN_SHOP_ITEM.get() : ModContent.PLAYER_SHOP_ITEM.get()), 12, 12);

		// Saldo (si hay economia) a la izquierda de la X.
		int titleRight = W - 28;
		if (view.balance() >= 0) {
			int chipW = ShopTheme.moneyWidth(font, view.balance()) + 10;
			int chipX = W - 28 - chipW;
			g.fill(chipX, 7, chipX + chipW, 21, ShopTheme.OUTLINE);
			g.fill(chipX + 1, 8, chipX + chipW - 1, 20, ShopTheme.CARD);
			ShopTheme.money(g, font, view.balance(), chipX + 5, 10, ShopTheme.GOLD);
			titleRight = chipX - 4;
		}
		Component header = view.admin()
				? Component.translatable("sf_shops.gui.header_admin")
				: Component.translatable("sf_shops.gui.header_player", view.ownerName());
		drawClipped(g, header, 38, 10, titleRight - 38, ShopTheme.ACCENT);
		Component subtitle = Component.translatable(view.admin() ? "sf_shops.gui.subtitle_admin" : "sf_shops.gui.subtitle_player", offers.size());
		drawClipped(g, subtitle, 38, 22, W - 28 - 38, ShopTheme.TEXT_2); // el chip del saldo acaba antes (y = 21)

		if (offers.isEmpty()) {
			ShopTheme.centered(g, font, Component.translatable("sf_shops.gui.no_offers"), 8, LIST_Y + 30, W - 16, ShopTheme.TEXT_2);
		}
		for (int row = 0; row < ROWS && scroll + row < offers.size(); row++) {
			ShopView.Entry entry = offers.get(scroll + row);
			Offer offer = entry.offer();
			int y = LIST_Y + row * ROW_HEIGHT;
			drawItem(g, offer.result(), 14, y + 4, mouseX, mouseY, true);
			g.text(font, "→", 34, y + 8, ShopTheme.TEXT_2, false);
			if (offer.priceType() == Offer.PriceType.MONEY) {
				ShopTheme.money(g, font, offer.money(), 46, y + 8, ShopTheme.GOLD);
			} else {
				drawBarter(g, offer.barterItems(), 1, 46, y + 4, mouseX, mouseY);
			}
			if (entry.outOfStock()) {
				// Fila al 70 %: velo del color del panel por encima de iconos y textos (no del boton): estrato nuevo.
				g.nextStratum();
				g.fill(10, y + 2, buttonX() - 2, y + ROW_HEIGHT - 4, 0x4D211A14);
			}
		}
		int legendWidth = W - 20;
		int footerY = LIST_Y + ROWS * ROW_HEIGHT + 2;
		if (offers.size() > ROWS) {
			String pages = (scroll + 1) + "-" + Math.min(offers.size(), scroll + ROWS) + "/" + offers.size();
			g.text(font, pages, W - 10 - font.width(pages), footerY, ShopTheme.TEXT_2, false);
			legendWidth -= font.width(pages) + 6;
		}
		// Leyenda en una o dos lineas segun el idioma.
		List<net.minecraft.util.FormattedCharSequence> lines = font.split(Component.translatable("sf_shops.gui.legend"), legendWidth);
		for (int i = 0; i < Math.min(2, lines.size()); i++) {
			g.text(font, lines.get(i), 10, footerY + i * 10, ShopTheme.TEXT_2, false);
		}
	}

	/** Objetos de trueque como icono + "x N" (N multiplicado), separados por "+". {@code iconY}: arriba del icono. */
	protected int drawBarter(GuiGraphicsExtractor g, List<ItemStack> items, int multiplier, int x, int iconY, int mouseX, int mouseY) {
		for (int i = 0; i < items.size(); i++) {
			ItemStack stack = items.get(i);
			if (i > 0) {
				g.text(font, "+", x, iconY + 4, ShopTheme.TEXT_2, false);
				x += font.width("+") + 4;
			}
			drawItem(g, stack, x, iconY, mouseX, mouseY, false);
			String count = "x" + (long) stack.getCount() * multiplier;
			g.text(font, count, x + 18, iconY + 4, ShopTheme.TEXT, false);
			x += 18 + font.width(count) + 4;
		}
		return x;
	}

	/** Como {@link #drawBarter} pero en coordenadas de pantalla y sin tooltip (ventana de compra). */
	void drawBarterAbsolute(GuiGraphicsExtractor g, List<ItemStack> items, int multiplier, int x, int iconY) {
		for (int i = 0; i < items.size(); i++) {
			ItemStack stack = items.get(i);
			if (i > 0) {
				g.text(font, "+", x, iconY + 4, ShopTheme.TEXT_2, false);
				x += font.width("+") + 4;
			}
			g.item(stack, x, iconY);
			String count = "x" + (long) stack.getCount() * multiplier;
			g.text(font, count, x + 18, iconY + 4, ShopTheme.TEXT, false);
			x += 18 + font.width(count) + 4;
		}
	}

	/** Objeto con tooltip al pasar el raton. Coordenadas relativas al panel. */
	protected void drawItem(GuiGraphicsExtractor g, ItemStack stack, int x, int y, int mouseX, int mouseY, boolean withCount) {
		g.item(stack, x, y);
		if (withCount) {
			g.itemDecorations(font, stack, x, y);
		}
		int absX = leftPos + x;
		int absY = topPos + y;
		if (mouseX >= absX && mouseX < absX + 16 && mouseY >= absY && mouseY < absY + 16) {
			hoveredStack = stack;
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		hoveredStack = ItemStack.EMPTY;
		super.extractRenderState(g, mouseX, mouseY, partialTick);
		if (!hoveredStack.isEmpty() && !overlayOpen()) {
			g.setTooltipForNextFrame(font, hoveredStack, mouseX, mouseY);
		}
	}
}
