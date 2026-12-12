package com.skyframework.shops.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;

/**
 * Tema "GUI de Minecraft plana y calida": paleta y primitivas de dibujo compartidas por todas las pantallas. Todo se
 * dibuja con rectangulos (sin texturas) y la fuente por defecto.
 */
public final class ShopTheme {
	private ShopTheme() {
	}

	public static final int DIM = 0xB3000000;
	public static final int OUTLINE = 0xFF0D0A07;
	public static final int PANEL = 0xFF211A14;
	public static final int PANEL_BORDER = 0xFF5A4630;
	public static final int CARD = 0xFF2E241B;
	public static final int CARD_LIGHT = 0xFF3F3123;
	public static final int SLOT = 0xFF1A140E;
	public static final int SLOT_SHADOW = 0xFF0A0805;
	public static final int DASH = 0xFF8A7458;
	public static final int TEXT = 0xFFF6EFE4;
	public static final int TEXT_2 = 0xFFC2B49F;
	public static final int ACCENT = 0xFF3DDC84;
	public static final int GOLD = 0xFFF2C14E;
	public static final int GOLD_DARK = 0xFF7A5D12;
	public static final int WARN_TEXT = 0xFFFFB3AE;
	public static final int WARN_BG = 0xFF3A1716;
	public static final int DISABLED_TEXT = 0xFFB3A590;

	/** Panel principal: borde exterior de 4 px y borde interior de 2 px (por defecto marron; acento en dialogos). */
	public static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h, int innerBorder) {
		g.fill(x, y, x + w, y + h, OUTLINE);
		g.fill(x + 4, y + 4, x + w - 4, y + h - 4, innerBorder);
		g.fill(x + 6, y + 6, x + w - 6, y + h - 6, PANEL);
	}

	public static void panel(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		panel(g, x, y, w, h, PANEL_BORDER);
	}

	/** Tarjeta / fila: borde de 2 px y brillo interior arriba y a la izquierda. */
	public static void card(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		g.fill(x, y, x + w, y + h, OUTLINE);
		g.fill(x + 2, y + 2, x + w - 2, y + h - 2, CARD);
		g.fill(x + 2, y + 2, x + w - 2, y + 3, CARD_LIGHT);
		g.fill(x + 2, y + 2, x + 3, y + h - 2, CARD_LIGHT);
	}

	/** Hueco de 20x20 para un objeto en (itemX, itemY). Los huecos contiguos (cada 18 px) comparten borde. */
	public static void slot(GuiGraphicsExtractor g, int itemX, int itemY) {
		int x = itemX - 2;
		int y = itemY - 2;
		g.fill(x, y, x + 20, y + 20, OUTLINE);
		g.fill(x + 2, y + 2, x + 18, y + 18, SLOT);
		g.fill(x + 2, y + 2, x + 18, y + 4, SLOT_SHADOW);
	}

	/** Hueco plantilla: borde discontinuo (no es un hueco de verdad, no gasta el objeto). */
	public static void templateSlot(GuiGraphicsExtractor g, int itemX, int itemY, boolean dimmed) {
		int x = itemX - 2;
		int y = itemY - 2;
		g.fill(x, y, x + 20, y + 20, SLOT);
		int dash = dimmed ? 0xFF4A3D2E : DASH;
		for (int i = 0; i < 20; i += 4) {
			int len = Math.min(2, 20 - i);
			g.fill(x + i, y, x + i + len, y + 1, dash);
			g.fill(x + i, y + 19, x + i + len, y + 20, dash);
			g.fill(x, y + i, x + 1, y + i + len, dash);
			g.fill(x + 19, y + i, x + 20, y + i + len, dash);
		}
	}

	private static final String[] COIN = {
			"..XXXX..",
			".XGGGGX.",
			"XGLLGGGX",
			"XGLGGGGX",
			"XGGGGGDX",
			"XGGGGGDX",
			".XGGDDX.",
			"..XXXX..",
	};

	/** Moneda dorada de 8x8 (scale 1) o 16x16 (scale 2). */
	public static void coin(GuiGraphicsExtractor g, int x, int y, int scale) {
		for (int row = 0; row < 8; row++) {
			for (int col = 0; col < 8; col++) {
				int color = switch (COIN[row].charAt(col)) {
					case 'X' -> GOLD_DARK;
					case 'G' -> GOLD;
					case 'L' -> 0xFFFFE08A;
					case 'D' -> 0xFFC9962A;
					default -> 0;
				};
				if (color != 0) {
					g.fill(x + col * scale, y + row * scale, x + (col + 1) * scale, y + (row + 1) * scale, color);
				}
			}
		}
	}

	/** Moneda + importe. Devuelve el ancho dibujado. */
	public static int money(GuiGraphicsExtractor g, Font font, long amount, int x, int y, int color) {
		coin(g, x, y, 1);
		String text = formatMoney(amount);
		g.text(font, text, x + 11, y, color, false);
		return 11 + font.width(text);
	}

	public static int moneyWidth(Font font, long amount) {
		return 11 + font.width(formatMoney(amount));
	}

	public static String formatMoney(long amount) {
		return String.format("%,d", amount);
	}

	/** Etiqueta con fondo (saldo, avisos). Devuelve el ancho. */
	public static int chip(GuiGraphicsExtractor g, Font font, Component text, int x, int y, int bg, int textColor) {
		int w = font.width(text) + 10;
		g.fill(x, y, x + w, y + 14, OUTLINE);
		g.fill(x + 1, y + 1, x + w - 1, y + 13, bg);
		g.text(font, text, x + 5, y + 3, textColor, false);
		return w;
	}

	/** Aviso en rojo a lo ancho. */
	public static void warning(GuiGraphicsExtractor g, Font font, Component text, int x, int y, int w) {
		g.fill(x, y, x + w, y + 14, OUTLINE);
		g.fill(x + 1, y + 1, x + w - 1, y + 13, WARN_BG);
		clipped(g, font, text, x + 5, y + 3, w - 10, WARN_TEXT);
	}

	/** Texto recortado con "..." si no cabe. */
	public static void clipped(GuiGraphicsExtractor g, Font font, Component text, int x, int y, int maxWidth, int color) {
		if (font.width(text) <= maxWidth) {
			g.text(font, text, x, y, color, false);
			return;
		}
		FormattedText cut = font.substrByWidth(text, Math.max(0, maxWidth - font.width("...")));
		g.text(font, Language.getInstance().getVisualOrder(FormattedText.composite(cut, FormattedText.of("..."))), x, y, color, false);
	}

	/** Texto centrado en [x, x + w). */
	public static void centered(GuiGraphicsExtractor g, Font font, Component text, int x, int y, int w, int color) {
		int tw = Math.min(font.width(text), w);
		clipped(g, font, text, x + (w - tw) / 2, y, w, color);
	}

	/** Mezcla un color hacia el blanco (hover). */
	public static int lighten(int color, float amount) {
		int a = color >>> 24;
		int r = (color >> 16) & 0xFF;
		int gr = (color >> 8) & 0xFF;
		int b = color & 0xFF;
		r += (int) ((255 - r) * amount);
		gr += (int) ((255 - gr) * amount);
		b += (int) ((255 - b) * amount);
		return (a << 24) | (r << 16) | (gr << 8) | b;
	}
}
