package com.example.zaasvisual;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * HUD PvP w stylu referencji: ciemne panele z nagłówkiem, górny pasek z FPS i koordynatami,
 * kafelek gracza z HP, siatka ekwipunku, cooldown, aktywne efekty i podpowiedzi klawiszy.
 */
public final class ZaAsHud {
	// Paleta
	private static final int PANEL_BG = 0xD0101318;
	private static final int PANEL_BORDER = 0xFF2A3140;
	private static final int HEADER_BG = 0xFF161B24;
	private static final int ACCENT = 0xFFE24A4A;
	private static final int TEXT = 0xFFEDEDED;
	private static final int MUTED = 0xFF8C93A3;
	private static final int SLOT_BG = 0xFF232833;
	private static final int BAR_BG = 0xFF2A2F3A;
	private static final int HP_FILL = 0xFFE24A4A;
	private static final int CD_FILL = 0xFF4AA8E2;
	private static final int POTION_TEXT = 0xFFB56BFF;

	// Układ
	private static final int X = 8;
	private static final int Y = 8;
	private static final int HEADER_H = 14;
	private static final int LEFT_W = 176;
	private static final int RIGHT_X = X + LEFT_W + 8;
	private static final int RIGHT_W = 128;
	private static final int ROW_Y = Y + 22;

	private ZaAsHud() {
	}

	public static void register() {
		HudElementRegistry.attachElementBefore(
				VanillaHudElements.CHAT,
				Identifier.fromNamespaceAndPath("zaasvisual", "hud"),
				ZaAsHud::render
		);
	}

	private static void render(GuiGraphics g, DeltaTracker tickCounter) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null || mc.options.hideGui) {
			return;
		}
		Font font = mc.font;

		drawTopBar(g, font, mc, player);

		// Lewa kolumna: ekwipunek, kafelek gracza
		int invH = HEADER_H + 4 + 4 * 18 + 4;
		drawPanel(g, font, X, ROW_Y, LEFT_W, invH, "Inventory");
		drawInventory(g, font, player, X + 6, ROW_Y + HEADER_H + 4);

		int cardY = ROW_Y + invH + 6;
		drawPlayerCard(g, font, player, X, cardY, LEFT_W, 46);

		// Prawa kolumna: cooldown, efekty, klawisze
		int rightY = ROW_Y;
		int cdH = 46;
		drawCooldown(g, font, player, tickCounter, RIGHT_X, rightY, RIGHT_W, cdH);

		rightY += cdH + 6;
		int potH = HEADER_H + 6 + 3 * 10 + 4;
		drawPotions(g, font, player, RIGHT_X, rightY, RIGHT_W, potH);

		rightY += potH + 6;
		int hkH = HEADER_H + 6 + 3 * 10 + 4;
		drawHotKeys(g, font, mc, RIGHT_X, rightY, RIGHT_W, hkH);
	}

	private static void drawTopBar(GuiGraphics g, Font font, Minecraft mc, LocalPlayer player) {
		String fps = mc.getFps() + " FPS";
		String coords = player.getBlockX() + ", " + player.getBlockY() + ", " + player.getBlockZ();
		int w = 12 + font.width("ZaAs Visual") + 10 + font.width(fps) + 10 + font.width(coords) + 6;
		drawPanelBase(g, X, Y, w, 18);
		g.fill(X, Y, X + 2, Y + 18, ACCENT);

		int tx = X + 8;
		int ty = Y + 5;
		g.drawString(font, "ZaAs Visual", tx, ty, ACCENT, false);
		tx += font.width("ZaAs Visual") + 10;
		g.drawString(font, "|", tx, ty, PANEL_BORDER, false);
		tx += 10;
		g.drawString(font, fps, tx, ty, TEXT, false);
		tx += font.width(fps) + 10;
		g.drawString(font, "|", tx, ty, PANEL_BORDER, false);
		tx += 10;
		g.drawString(font, coords, tx, ty, MUTED, false);
	}

	private static void drawInventory(GuiGraphics g, Font font, LocalPlayer player, int sx, int sy) {
		// Wiersze 0–2: główny ekwipunek (9–35), wiersz 3: pasek szybki (0–8)
		for (int row = 0; row < 4; row++) {
			for (int col = 0; col < 9; col++) {
				int slot = row < 3 ? 9 + row * 9 + col : col;
				int px = sx + col * 18;
				int py = sy + row * 18;
				g.fill(px, py, px + 16, py + 16, SLOT_BG);
				ItemStack stack = player.getInventory().getItem(slot);
				if (!stack.isEmpty()) {
					g.renderItem(stack, px, py);
					g.renderItemDecorations(font, stack, px, py);
				}
			}
		}
	}

	private static void drawPlayerCard(GuiGraphics g, Font font, LocalPlayer player, int x, int y, int w, int h) {
		drawPanelBase(g, x, y, w, h);
		PlayerFaceRenderer.draw(g, player.getSkin(), x + 7, y + 7, 32);

		int tx = x + 46;
		g.drawString(font, player.getName().getString(), tx, y + 8, TEXT, false);

		float hp = player.getHealth();
		float maxHp = player.getMaxHealth();
		g.drawString(font, "HP " + Math.round(hp) + " / " + Math.round(maxHp), tx, y + 19, MUTED, false);

		int barW = w - (tx - x) - 8;
		int filled = (int) (barW * Math.min(1.0F, hp / maxHp));
		g.fill(tx, y + 33, tx + barW, y + 39, BAR_BG);
		g.fill(tx, y + 33, tx + filled, y + 39, HP_FILL);
	}

	private static void drawCooldown(GuiGraphics g, Font font, LocalPlayer player, DeltaTracker tickCounter,
									 int x, int y, int w, int h) {
		drawPanel(g, font, x, y, w, h, "CoolDowns");
		ItemStack held = player.getMainHandItem();
		float partial = tickCounter.getGameTimeDeltaPartialTick(false);

		if (!held.isEmpty() && player.getCooldowns().isOnCooldown(held)) {
			float remaining = player.getCooldowns().getCooldownPercent(held, partial);
			float ready = 1.0F - remaining;
			String name = font.plainSubstrByWidth(held.getHoverName().getString(), w - 12);
			g.drawString(font, name, x + 6, y + HEADER_H + 6, TEXT, false);
			int barW = w - 12;
			int filled = (int) (barW * Math.max(0.0F, Math.min(1.0F, ready)));
			g.fill(x + 6, y + h - 10, x + 6 + barW, y + h - 6, BAR_BG);
			g.fill(x + 6, y + h - 10, x + 6 + filled, y + h - 6, CD_FILL);
		} else {
			g.drawString(font, "Ready", x + 6, y + HEADER_H + 6, MUTED, false);
		}
	}

	private static void drawPotions(GuiGraphics g, Font font, LocalPlayer player, int x, int y, int w, int h) {
		drawPanel(g, font, x, y, w, h, "Potions");
		List<String> lines = new ArrayList<>();
		for (MobEffectInstance effect : player.getActiveEffects()) {
			if (lines.size() == 3) {
				break;
			}
			String name = Component.translatable(effect.getEffect().value().getDescriptionId()).getString();
			int secs = effect.getDuration() / 20;
			lines.add(font.plainSubstrByWidth(name, w - 50) + "  " + secs + "s");
		}
		if (lines.isEmpty()) {
			g.drawString(font, "None", x + 6, y + HEADER_H + 6, MUTED, false);
			return;
		}
		for (int i = 0; i < lines.size(); i++) {
			g.drawString(font, lines.get(i), x + 6, y + HEADER_H + 6 + i * 10, POTION_TEXT, false);
		}
	}

	private static void drawHotKeys(GuiGraphics g, Font font, Minecraft mc, int x, int y, int w, int h) {
		drawPanel(g, font, x, y, w, h, "HotKeys");
		String[] labels = {
				"Drop: " + mc.options.keyDrop.getTranslatedKeyMessage().getString(),
				"Inventory: " + mc.options.keyInventory.getTranslatedKeyMessage().getString(),
				"Swap hands: " + mc.options.keySwapOffhand.getTranslatedKeyMessage().getString()
		};
		for (int i = 0; i < labels.length; i++) {
			g.drawString(font, font.plainSubstrByWidth(labels[i], w - 12), x + 6, y + HEADER_H + 6 + i * 10, MUTED, false);
		}
	}

	/** Panel z nagłówkiem i akcentem. */
	private static void drawPanel(GuiGraphics g, Font font, int x, int y, int w, int h, String title) {
		drawPanelBase(g, x, y, w, h);
		g.fill(x + 1, y + 1, x + w - 1, y + HEADER_H, HEADER_BG);
		g.fill(x, y, x + 2, y + HEADER_H, ACCENT);
		g.fill(x + 1, y + HEADER_H, x + w - 1, y + HEADER_H + 1, PANEL_BORDER);
		g.drawString(font, title, x + 6, y + 3, TEXT, false);
	}

	/** Samo tło i ramka, bez nagłówka. */
	private static void drawPanelBase(GuiGraphics g, int x, int y, int w, int h) {
		g.fill(x, y, x + w, y + h, PANEL_BORDER);
		g.fill(x + 1, y + 1, x + w - 1, y + h - 1, PANEL_BG);
	}
}
