package com.skyframework.shops.client;

import com.skyframework.shops.menu.AbstractShopMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Base de las pantallas: fondo del mundo oscurecido, panel del tema y una linea de mensajes debajo del panel. */
public abstract class ShopScreenBase<M extends AbstractShopMenu> extends AbstractContainerScreen<M> {
	private static final int MESSAGE_TICKS = 80;

	private Component message;
	private int messageTicks;

	protected ShopScreenBase(M menu, Inventory inventory, Component title, int imageWidth, int imageHeight) {
		super(menu, inventory, title, imageWidth, imageHeight);
	}

	/** La tienda ha cambiado (compra, edicion del dueno...). */
	public void onViewUpdated() {
	}

	public void showMessage(Component text) {
		message = text;
		messageTicks = MESSAGE_TICKS;
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		if (messageTicks > 0) {
			messageTicks--;
		}
	}

	/** Fondo propio (sin el desenfoque de vanilla): mundo oscurecido + el panel de cada pantalla. Va en su propio estrato. */
	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		graphics.fill(0, 0, width, height, ShopTheme.DIM);
		extractPanel(graphics, partialTick, mouseX, mouseY);
	}

	/** Panel y huecos de la pantalla, en coordenadas de pantalla (antes renderBg). */
	protected abstract void extractPanel(GuiGraphicsExtractor graphics, float partialTick, int mouseX, int mouseY);

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		// Desde 1.21.6 no hay profundidad: lo que va encima de todo se pone en un estrato nuevo.
		graphics.nextStratum();
		extractOverlay(graphics, mouseX, mouseY, partialTick);
		if (messageTicks > 0 && message != null) {
			int width = font.width(message);
			int x = leftPos + (imageWidth - width) / 2;
			// Debajo del panel; si no cabe, encima; y si tampoco, dentro del panel abajo.
			int y = topPos + imageHeight + 4;
			if (y + 12 > height) {
				y = topPos - 14;
				if (y < 4) {
					y = topPos + imageHeight - 22;
				}
			}
			graphics.nextStratum();
			graphics.fill(x - 6, y - 4, x + width + 6, y + 12, ShopTheme.OUTLINE);
			graphics.fill(x - 5, y - 3, x + width + 5, y + 11, ShopTheme.CARD);
			graphics.text(font, message, x, y, ShopTheme.TEXT, false);
		}
	}

	/** Con la ventana de compra abierta no se muestran los tooltips de las ranuras de debajo. */
	@Override
	protected void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		if (!overlayOpen()) {
			super.extractTooltip(graphics, mouseX, mouseY);
		}
	}

	/** Capa encima de todo (ventana de compra). */
	protected void extractOverlay(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
	}

	protected boolean overlayOpen() {
		return false;
	}

	/** Etiquetas propias: no se usan las de vanilla (titulo e "Inventario" en gris). */
	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
	}

	/** Texto recortado con "..." si no cabe. Coordenadas relativas al panel (dentro de extractLabels). */
	protected void drawClipped(GuiGraphicsExtractor graphics, Component text, int x, int y, int maxWidth, int color) {
		ShopTheme.clipped(graphics, font, text, x, y, maxWidth, color);
	}

	/** Dibuja el hueco de las ranuras del menu desde {@code from} (las anteriores las dibuja cada pantalla). */
	protected void drawSlots(GuiGraphicsExtractor graphics, int from) {
		for (int i = from; i < menu.slots.size(); i++) {
			Slot slot = menu.slots.get(i);
			ShopTheme.slot(graphics, leftPos + slot.x, topPos + slot.y);
		}
	}

	protected ThemedButton closeButton(int x, int y) {
		return ThemedButton.of(x, y, 14, 14, Component.literal("x"), ThemedButton.Style.NORMAL, b -> onClose())
				.withTooltip(Component.translatable("sf_shops.gui.close"));
	}
}
