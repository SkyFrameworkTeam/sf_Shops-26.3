package com.skyframework.shops.client;

import com.skyframework.shops.shop.ItemLists;
import com.skyframework.shops.shop.Offer;
import com.skyframework.shops.shop.ShopView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Ventana de compra (tambien es la confirmacion): cantidad de compras con - / + / Max, lo que recibes, lo que pagas y
 * como te queda el saldo o los objetos. Nada se cobra hasta "Confirmar compra". Los limites que calcula aqui son solo
 * para pintar: el servidor vuelve a validarlo todo.
 */
final class PurchaseDialog {
	static final int W = 250;
	static final int H = 206;

	enum Limit { CAP, STOCK, INCOME, MONEY, ITEMS, INVENTORY }

	private final ShopScreen screen;
	private final Font font;
	private ShopView.Entry entry;
	private int quantity = 1;
	private int max;
	private Limit limit = Limit.CAP;
	private int x;
	private int y;

	private final List<ThemedButton> buttons = new ArrayList<>();
	private ThemedButton minus;
	private ThemedButton plus;
	private ThemedButton maxButton;
	private ThemedButton confirm;

	PurchaseDialog(ShopScreen screen, ShopView.Entry entry) {
		this.screen = screen;
		this.font = Minecraft.getInstance().font;
		this.entry = entry;
	}

	int offerIndex() {
		return entry.index();
	}

	void layout(int screenWidth, int screenHeight) {
		x = (screenWidth - W) / 2;
		y = (screenHeight - H) / 2;
		buttons.clear();
		buttons.add(ThemedButton.of(x + W - 22, y + 7, 14, 14, Component.literal("x"), ThemedButton.Style.NORMAL, b -> screen.closeDialog()));
		minus = add(ThemedButton.of(x + 10, y + 72, 20, 20, Component.literal("-"), ThemedButton.Style.RED, b -> change(-step())));
		plus = add(ThemedButton.of(x + 102, y + 72, 20, 20, Component.literal("+"), ThemedButton.Style.GREEN, b -> change(step())));
		maxButton = add(ThemedButton.of(x + 126, y + 72, W - 136, 20, Component.translatable("sf_shops.gui.max"), ThemedButton.Style.NORMAL,
				b -> setQuantity(max)));
		add(ThemedButton.of(x + 8, y + H - 26, 64, 18, Component.translatable("sf_shops.gui.cancel"), ThemedButton.Style.NORMAL,
				b -> screen.closeDialog()));
		confirm = add(ThemedButton.of(x + 76, y + H - 26, W - 84, 18, Component.translatable("sf_shops.gui.confirm"), ThemedButton.Style.GREEN,
				b -> screen.confirmPurchase(entry.index(), quantity)));
		recalculate();
	}

	private ThemedButton add(ThemedButton button) {
		buttons.add(button);
		return button;
	}

	private static int step() {
		return Minecraft.getInstance().hasShiftDown() ? 10 : 1;
	}

	private void change(int delta) {
		setQuantity(quantity + delta);
	}

	private void setQuantity(int value) {
		quantity = Math.max(1, Math.min(Math.max(1, max), value));
		updateButtons();
	}

	/** Nueva vista del servidor (otra compra, cambio de stock o de saldo): recalcula; si la oferta ya no esta, cierra. */
	void refresh(ShopView view) {
		for (ShopView.Entry e : view.offers()) {
			if (e.index() == entry.index() && e.offer().priceType() == entry.offer().priceType()
					&& ItemStack.isSameItemSameComponents(e.offer().result(), entry.offer().result())) {
				entry = e;
				recalculate();
				return;
			}
		}
		screen.closeDialog();
	}

	/** Maximo = el menor de: stock, caja de ingresos, saldo, objetos de trueque, sitio en el inventario y el tope. */
	void recalculate() {
		ShopView view = screen.getMenu().view();
		Offer offer = entry.offer();
		int cap = Math.max(1, view.maxQuantity());
		limit = Limit.CAP;
		if (entry.available() >= 0 && entry.available() < cap) {
			cap = entry.available();
			limit = Limit.STOCK;
		}
		if (entry.maxByIncome() >= 0 && entry.maxByIncome() < cap) {
			cap = entry.maxByIncome();
			limit = Limit.INCOME;
		}
		if (offer.priceType() == Offer.PriceType.MONEY && view.balance() >= 0 && offer.money() > 0
				&& view.balance() / offer.money() < cap) {
			cap = (int) (view.balance() / offer.money());
			limit = Limit.MONEY;
		}
		// Trueque e inventario: se simula compra a compra sobre una copia del inventario.
		List<ItemStack> inventory = ItemLists.copy(Minecraft.getInstance().player.getInventory().getNonEquipmentItems());
		int n = 0;
		while (n < cap) {
			boolean paid = true;
			if (offer.priceType() == Offer.PriceType.BARTER) {
				for (ItemStack required : offer.barterItems()) {
					if (ItemLists.take(inventory, ItemLists.acceptsAsPayment(required, view.matchComponents()), required.getCount()) == null) {
						paid = false;
						break;
					}
				}
			}
			if (!paid) {
				limit = Limit.ITEMS;
				break;
			}
			if (!ItemLists.insertAll(inventory, List.of(offer.result()))) {
				limit = Limit.INVENTORY;
				break;
			}
			n++;
		}
		max = n;
		quantity = Math.max(1, Math.min(Math.max(1, max), quantity));
		updateButtons();
	}

	private void updateButtons() {
		if (confirm == null) {
			return;
		}
		minus.active = quantity > 1;
		plus.active = quantity < max;
		maxButton.active = max > 1 && quantity < max;
		confirm.active = max >= 1 && quantity <= max;
	}

	boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		for (ThemedButton b : buttons) {
			if (b.mouseClicked(event, doubleClick)) {
				return true;
			}
		}
		return true; // la ventana tapa el escaparate: los clics no llegan debajo
	}

	/** Se dibuja ya en un estrato nuevo (ShopScreenBase#extractRenderState), por encima de todo el escaparate. */
	void extract(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		ShopView view = screen.getMenu().view();
		Offer offer = entry.offer();
		g.fill(0, 0, screen.width, screen.height, 0x99000000);
		ShopTheme.panel(g, x, y, W, H, ShopTheme.ACCENT);

		g.text(font, Component.translatable("sf_shops.gui.buy_title"), x + 10, y + 10, ShopTheme.ACCENT, false);

		// Tarjeta de la oferta.
		ShopTheme.card(g, x + 8, y + 24, W - 16, 32);
		ItemStack result = offer.result();
		g.item(result, x + 14, y + 32);
		Component name = Component.empty().append(result.getHoverName()).append(" x" + result.getCount());
		ShopTheme.clipped(g, font, name, x + 36, y + 30, W - 52, ShopTheme.TEXT);
		Component sub = entry.available() < 0
				? Component.translatable("sf_shops.gui.per_purchase_unlimited")
				: Component.translatable(entry.available() == 1 ? "sf_shops.gui.per_purchase_left_one" : "sf_shops.gui.per_purchase_left",
						entry.available());
		ShopTheme.clipped(g, font, sub, x + 36, y + 42, W - 52, ShopTheme.TEXT_2);

		// Cantidad.
		g.text(font, Component.translatable("sf_shops.gui.quantity"), x + 10, y + 61, ShopTheme.TEXT_2, false);
		g.fill(x + 34, y + 72, x + 98, y + 92, ShopTheme.OUTLINE);
		g.fill(x + 36, y + 74, x + 96, y + 90, ShopTheme.SLOT);
		String number = String.valueOf(quantity);
		g.pose().pushMatrix();
		g.pose().translate(x + 66 - font.width(number) * 0.75F, y + 77);
		g.pose().scale(1.5F, 1.5F);
		g.text(font, number, 0, 0, ShopTheme.TEXT, false);
		g.pose().popMatrix();

		// Resumen.
		ShopTheme.card(g, x + 8, y + 98, W - 16, 62);
		int lx = x + 14;
		int vx = x + 64;
		long totalItems = (long) result.getCount() * quantity;
		g.text(font, Component.translatable("sf_shops.gui.you_get"), lx, y + 108, ShopTheme.TEXT_2, false);
		g.item(result, vx, y + 104);
		Component got = Component.literal(totalItems + " ").append(result.getHoverName())
				.append(" (" + quantity + " x " + result.getCount() + ")");
		ShopTheme.clipped(g, font, got, vx + 18, y + 108, x + W - 14 - vx - 18, ShopTheme.TEXT);

		g.text(font, Component.translatable("sf_shops.gui.you_pay"), lx, y + 126, ShopTheme.TEXT_2, false);
		g.text(font, Component.translatable(offer.priceType() == Offer.PriceType.MONEY ? "sf_shops.gui.balance" : "sf_shops.gui.you_have"),
				lx, y + 144, ShopTheme.TEXT_2, false);
		if (offer.priceType() == Offer.PriceType.MONEY) {
			long total = offer.money() * quantity;
			ShopTheme.money(g, font, total, vx, y + 126, ShopTheme.GOLD);
			if (view.balance() >= 0) {
				long after = view.balance() - total;
				int w = ShopTheme.money(g, font, view.balance(), vx, y + 144, ShopTheme.GOLD);
				g.text(font, "→", vx + w + 4, y + 144, ShopTheme.TEXT_2, false);
				ShopTheme.money(g, font, after, vx + w + 16, y + 144, after < 0 ? ShopTheme.WARN_TEXT : ShopTheme.GOLD);
			}
		} else {
			screen.drawBarterAbsolute(g, offer.barterItems(), quantity, vx, y + 122);
			// Lo que tienes de cada objeto pedido y lo que te quedaria.
			List<ItemStack> inventory = Minecraft.getInstance().player.getInventory().getNonEquipmentItems();
			int bx = vx;
			for (ItemStack required : offer.barterItems()) {
				int have = ItemLists.count(inventory, ItemLists.acceptsAsPayment(required, view.matchComponents()));
				long left = have - (long) required.getCount() * quantity;
				g.item(required, bx, y + 140);
				String text = have + "→" + left;
				g.text(font, text, bx + 17, y + 144, left < 0 ? ShopTheme.WARN_TEXT : ShopTheme.TEXT, false);
				bx += 17 + font.width(text) + 6;
			}
		}

		if (max < 1) {
			ShopTheme.warning(g, font, Component.translatable("sf_shops.gui.limit." + limit.name().toLowerCase(java.util.Locale.ROOT)), x + 8, y + 163, W - 16);
		} else if (quantity == max && max > 1) {
			ShopTheme.clipped(g, font, Component.translatable("sf_shops.gui.max_by." + limit.name().toLowerCase(java.util.Locale.ROOT)), x + 10, y + 166, W - 20, ShopTheme.TEXT_2);
		}

		for (ThemedButton b : buttons) {
			b.extractRenderState(g, mouseX, mouseY, partialTick);
		}
	}
}
