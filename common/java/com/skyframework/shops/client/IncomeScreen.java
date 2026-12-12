package com.skyframework.shops.client;

import com.skyframework.shops.menu.IncomeMenu;
import com.skyframework.shops.shop.ShopBlockEntity;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;

/**
 * Caja de ingresos. Izquierda: dinero acumulado con "Retirar" y el inventario. Derecha: los objetos recibidos por
 * trueque (6 x 9, solo se pueden sacar). "Volver" regresa al panel del dueno.
 */
public class IncomeScreen extends ShopScreenBase<IncomeMenu> {
	private static final int W = 356;
	private static final int LEFT = 10;
	private static final int LEFT_W = 164;
	private static final int RIGHT = 182;
	private static final int RIGHT_W = 166;

	private ThemedButton withdraw;

	public IncomeScreen(IncomeMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, W, 238);
	}

	@Override
	protected void init() {
		super.init();
		addRenderableWidget(ThemedButton.of(leftPos + W - 62, topPos + 6, 52, 14, Component.translatable("sf_shops.gui.back"),
				ThemedButton.Style.NORMAL, b -> click(IncomeMenu.BUTTON_BACK)));
		withdraw = addRenderableWidget(ThemedButton.of(leftPos + LEFT, topPos + 80, LEFT_W, 18, Component.translatable("sf_shops.gui.withdraw"),
				ThemedButton.Style.GREEN, b -> click(IncomeMenu.BUTTON_WITHDRAW_MONEY)));
		onViewUpdated();
	}

	private void click(int id) {
		minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
	}

	@Override
	public void onViewUpdated() {
		if (withdraw != null) {
			withdraw.visible = menu.view().moneyAvailable();
			withdraw.active = menu.view().incomeMoney() > 0;
		}
	}

	@Override
	protected void extractPanel(GuiGraphicsExtractor g, float partialTick, int mouseX, int mouseY) {
		ShopTheme.panel(g, leftPos, topPos, imageWidth, imageHeight);
		ShopTheme.card(g, leftPos + LEFT, topPos + 34, LEFT_W, 40);
		drawSlots(g, 0);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor g, int mouseX, int mouseY) {
		g.text(font, Component.translatable("sf_shops.gui.income_title"), LEFT, 10, ShopTheme.ACCENT, false);

		g.text(font, Component.translatable("sf_shops.gui.money_accumulated"), LEFT, 24, ShopTheme.TEXT_2, false);
		if (menu.view().moneyAvailable()) {
			ShopTheme.coin(g, LEFT + 8, 46, 2);
			String amount = ShopTheme.formatMoney(menu.view().incomeMoney());
			g.pose().pushMatrix();
			g.pose().translate(LEFT + 30, 47);
			float scale = Math.min(2.0F, (LEFT_W - 38) / (float) Math.max(1, font.width(amount)));
			g.pose().scale(scale, scale);
			g.text(font, amount, 0, 0, ShopTheme.GOLD, false);
			g.pose().popMatrix();
			int y = 104;
			for (String key : new String[] {"sf_shops.gui.withdraw_help", "sf_shops.gui.items_help"}) {
				for (FormattedCharSequence line : font.split(Component.translatable(key), LEFT_W)) {
					g.text(font, line, LEFT, y, ShopTheme.TEXT_2, false);
					y += 10;
				}
				y += 3;
			}
		} else {
			int y = 44;
			for (FormattedCharSequence line : font.split(Component.translatable("sf_shops.gui.money_disabled"), LEFT_W - 16)) {
				g.text(font, line, LEFT + 8, y, ShopTheme.TEXT_2, false);
				y += 10;
			}
		}

		g.text(font, Component.translatable("sf_shops.gui.items_received"), RIGHT, 24, ShopTheme.ACCENT, false);
		int used = 0;
		for (int i = 0; i < ShopBlockEntity.INCOME_SIZE; i++) {
			if (menu.slots.get(i).hasItem()) {
				used++;
			}
		}
		g.text(font, Component.translatable("sf_shops.gui.slots_used", used, ShopBlockEntity.INCOME_SIZE), RIGHT, 34, ShopTheme.TEXT_2, false);
		int y = 162;
		for (FormattedCharSequence line : font.split(Component.translatable("sf_shops.gui.income_shift"), RIGHT_W)) {
			g.text(font, line, RIGHT, y, ShopTheme.TEXT_2, false);
			y += 10;
		}
	}
}
