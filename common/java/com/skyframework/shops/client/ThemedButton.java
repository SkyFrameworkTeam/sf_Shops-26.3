package com.skyframework.shops.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;

/**
 * Boton con relieve del tema: borde de 2 px, luz arriba y sombra abajo. Al pasar el raton se aclara; pulsado pierde el
 * relieve. Bloqueado ({@code active = false}) se ve gris.
 */
public class ThemedButton extends Button {
	// 26.x: Button es abstracto y AbstractButton#extractWidgetRenderState es final: se dibuja en extractContents.
	public enum Style {
		NORMAL(0xFF3B2F22, 0xFF6A5238, 0xFF231A11, ShopTheme.OUTLINE, ShopTheme.TEXT),
		GREEN(0xFF2F8F57, 0xFF5FD68A, 0xFF1D5B38, ShopTheme.OUTLINE, ShopTheme.TEXT),
		RED(0xFF8F2F2B, 0xFFD65F5A, 0xFF5A1B18, ShopTheme.OUTLINE, ShopTheme.TEXT),
		GOLD(0xFF3A2F10, 0xFF5C4A1A, 0xFF241C08, ShopTheme.GOLD, ShopTheme.GOLD);

		final int face;
		final int light;
		final int shadow;
		final int border;
		final int text;

		Style(int face, int light, int shadow, int border, int text) {
			this.face = face;
			this.light = light;
			this.shadow = shadow;
			this.border = border;
			this.text = text;
		}
	}

	private Style style;
	/** Texto que se muestra bloqueado (p. ej. "Sin stock"); null = el mismo. */
	private Component disabledMessage;

	public ThemedButton(int x, int y, int width, int height, Component message, Style style, OnPress onPress) {
		super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
		this.style = style;
	}

	public static ThemedButton of(int x, int y, int width, int height, Component message, Style style, OnPress onPress) {
		return new ThemedButton(x, y, width, height, message, style, onPress);
	}

	public ThemedButton withTooltip(Component tooltip) {
		setTooltip(Tooltip.create(tooltip));
		return this;
	}

	public void setStyle(Style style) {
		this.style = style;
	}

	public void setDisabledMessage(Component message) {
		this.disabledMessage = message;
	}

	@Override
	protected void extractContents(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		int x = getX();
		int y = getY();
		int w = getWidth();
		int h = getHeight();
		boolean small = h < 18;
		int lightH = small ? 1 : 2;
		int shadowH = small ? 2 : 3;
		Font font = Minecraft.getInstance().font;

		if (!active) {
			g.fill(x, y, x + w, y + h, ShopTheme.OUTLINE);
			g.fill(x + 2, y + 2, x + w - 2, y + h - 2, 0xFF3B3329);
			Component text = disabledMessage != null ? disabledMessage : getMessage();
			ShopTheme.centered(g, font, text, x + 3, y + (h - 8) / 2, w - 6, ShopTheme.DISABLED_TEXT);
			return;
		}

		boolean hovered = isHoveredOrFocused();
		boolean pressed = isHovered() && Minecraft.getInstance().mouseHandler.isLeftPressed();
		int face = hovered ? ShopTheme.lighten(style.face, 0.12F) : style.face;
		g.fill(x, y, x + w, y + h, style.border);
		g.fill(x + 2, y + 2, x + w - 2, y + h - 2, face);
		int textY = y + (h - 8) / 2;
		if (pressed) {
			textY += 1;
		} else {
			g.fill(x + 2, y + 2, x + w - 2, y + 2 + lightH, hovered ? ShopTheme.lighten(style.light, 0.12F) : style.light);
			g.fill(x + 2, y + h - 2 - shadowH, x + w - 2, y + h - 2, style.shadow);
			textY -= 1;
		}
		ShopTheme.centered(g, font, getMessage(), x + 3, textY, w - 6, style.text);
	}
}
