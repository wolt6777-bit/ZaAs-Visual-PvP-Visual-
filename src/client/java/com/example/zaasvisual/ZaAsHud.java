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
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Kompaktowy HUD PvP: ciemne panele z nagłówkiem, pasek górny z FPS i koordynatami,
 * pasek szybki, kafelek gracza z HP, ekwipunek, cooldown, aktywne efekty i klawisze.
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

	// Układ (kompaktowy)
	private static final int X = 6;
	private static final int Y = 6;
	private static final int TOP_H = 14;
	private static final int HEADER_H = 11;
	private static final int LINE_H = 9;
	private static final int LEFT_W = 9 * 18 + 8;
	private static final int RIGHT_X = X + LEFT_W + 6;
	private static final int RIGHT_W = 96;
	private static final int ROW_Y = Y + TOP_H + 4;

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

		// Lewa kolumna: pasek szybki, kafelek gracza
		int hotbarH = HEADER_H + 3 + 18 + 3;
		drawPanel(g, font, X, ROW_Y, LEFT_W, hotbarH, "Hotbar");
		drawHotbar(g, font, player, X + 4, ROW_Y + HEADER_H + 3);

		int cardY = ROW_Y + hotbarH + 4;
		drawPlayerCard(g, font, player, X, cardY, LEFT_W, 32);

		int eqY = cardY + 32 + 4;
		int eqH = HEADER_H + 3 + 3 * 18 + 4 + 16 + LINE_H + 2;
		drawPanel(g, font, X, eqY, LEFT_W, eqH, "ZaAs_eq");
		drawEq(g, font, player, X + 4, eqY + HEADER_H + 3);

		// Prawa kolumna: cooldown, efekty, klawisze
		int y = ROW_Y;
		int cdH = 30;
		drawCooldown(g, font, player, tickCounter, RIGHT_X, y, RIGHT_W, cdH);

		y += cdH + 4;
		int potH = HEADER_H + 4 + 2 * LINE_H + 3;
		drawPotions(g, font, player, RIGHT_X, y, RIGHT_W, potH);

		y += potH + 4;
		int hkH = HEADER_H + 4 + 3 * LINE_H + 3;
		drawHotKeys(g, font, mc, RIGHT_X, y, RIGHT_W, hkH);
	}

	private static void drawTopBar(GuiGraphics g, Font font, Minecraft mc, LocalPlayer player) {
		String name = "ZaAs Visual";
		String fps = mc.getFps() + " FPS";
		String coords = player.getBlockX() + ", " + player.getBlockY() + ", " + player.getBlockZ();
		int w = 8 + font.width(name) + 8 + font.width(fps) + 8 + font.width(coords) + 8;

		drawPanelBase(g, X, Y, w, TOP_H);
		g.fill(X, Y, X + 2, Y + TOP_H, ACCENT);

		int tx = X + 6;
		int ty = Y + 3;
		g.drawString(font, name, tx, ty, ACCENT, false);
		tx += font.width(name) + 4;
		g.drawString(font, "|", tx, ty, PANEL_BORDER, false);
		tx += 6;
		g.drawString(font, fps, tx, ty, TEXT, false);
		tx += font.width(fps) + 6;
		g.drawString(font, "|", tx, ty, PANEL_BORDER, false);
		tx += 6;
		g.drawString(font, coords, tx, ty, MUTED, false);
	}

	private static void drawHotbar(GuiGraphics g, Font font, LocalPlayer player, int sx, int sy) {
		for (int slot = 0; slot < 9; slot++) {
			int px = sx + slot * 18;
			g.fill(px, sy, px + 16, sy + 16, SLOT_BG);
			ItemStack stack = player.getInventory().getItem(slot);
			if (!stack.isEmpty()) {
				g.renderItem(stack, px, sy);
				g.renderItemDecorations(font, stack, px, sy);
			}
		}
	}

	/** Ekwipunek (3x9) oraz zbroja i druga ręka z wytrzymałością w procentach. */
	private static void drawEq(GuiGraphics g, Font font, LocalPlayer player, int sx, int sy) {
		for (int i = 0; i < 27; i++) {
			// sloty 0-8 to hotbar, więc ekwipunek zaczyna się od 9
			drawSlot(g, font, player.getInventory().getItem(9 + i), sx + (i % 9) * 18, sy + (i / 9) * 18);
		}

		EquipmentSlot[] slots = {
				EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.OFFHAND
		};
		int rowY = sy + 3 * 18 + 4;
		int cellW = 32;
		for (int i = 0; i < slots.length; i++) {
			ItemStack stack = player.getItemBySlot(slots[i]);
			int cx = sx + i * cellW;
			drawSlot(g, font, stack, cx + 8, rowY);
			if (!stack.isEmpty() && stack.isDamageableItem()) {
				int percent = 100 * (stack.getMaxDamage() - stack.getDamageValue()) / stack.getMaxDamage();
				String text = percent + "%";
				int color = percent <= 20 ? ACCENT : TEXT;
				g.drawString(font, text, cx + (cellW - font.width(text)) / 2, rowY + 17, color, false);
			}
		}
	}

	private static void drawSlot(GuiGraphics g, Font font, ItemStack stack, int x, int y) {
		g.fill(x, y, x + 16, y + 16, SLOT_BG);
		if (!stack.isEmpty()) {
			g.renderItem(stack, x, y);
			g.renderItemDecorations(font, stack, x, y);
		}
	}

	private static void drawPlayerCard(GuiGraphics g, Font font, LocalPlayer player, int x, int y, int w, int h) {
		drawPanelBase(g, x, y, w, h);
		PlayerFaceRenderer.draw(g, player.getSkin(), x + 5, y + 5, 22);

		int tx = x + 31;
		g.drawString(font, player.getName().getString(), tx, y + 5, TEXT, false);

		float hp = player.getHealth();
		float maxHp = player.getMaxHealth();
		g.drawString(font, "HP " + Math.round(hp), tx, y + 15, MUTED, false);

		int barW = w - (tx - x) - 6;
		int filled = (int) (barW * Math.min(1.0F, hp / maxHp));
		g.fill(tx, y + h - 6, tx + barW, y + h - 3, BAR_BG);
		g.fill(tx, y + h - 6, tx + filled, y + h - 3, HP_FILL);
	}

	private static void drawCooldown(GuiGraphics g, Font font, LocalPlayer player, DeltaTracker tickCounter,
									 int x, int y, int w, int h) {
		drawPanel(g, font, x, y, w, h, "CoolDowns");
		ItemStack held = player.getMainHandItem();
		float partial = tickCounter.getGameTimeDeltaPartialTick(false);

		int ty = y + HEADER_H + 4;
		if (!held.isEmpty() && player.getCooldowns().isOnCooldown(held)) {
			float remaining = player.getCooldowns().getCooldownPercent(held, partial);
			float ready = Math.max(0.0F, Math.min(1.0F, 1.0F - remaining));
			g.drawString(font, font.plainSubstrByWidth(held.getHoverName().getString(), w - 10), x + 5, ty, TEXT, false);
			int barW = w - 10;
			int filled = (int) (barW * ready);
			g.fill(x + 5, y + h - 6, x + 5 + barW, y + h - 3, BAR_BG);
			g.fill(x + 5, y + h - 6, x + 5 + filled, y + h - 3, CD_FILL);
		} else {
			g.drawString(font, "Ready", x + 5, ty, MUTED, false);
		}
	}

	private static void drawPotions(GuiGraphics g, Font font, LocalPlayer player, int x, int y, int w, int h) {
		drawPanel(g, font, x, y, w, h, "Potions");
		List<String> lines = new ArrayList<>();
		for (MobEffectInstance effect : player.getActiveEffects()) {
			if (lines.size() == 2) {
				break;
			}
			String name = Component.translatable(effect.getEffect().value().getDescriptionId()).getString();
			int secs = effect.getDuration() / 20;
			lines.add(font.plainSubstrByWidth(name, w - 34) + " " + secs + "s");
		}
		int ty = y + HEADER_H + 4;
		if (lines.isEmpty()) {
			g.drawString(font, "None", x + 5, ty, MUTED, false);
			return;
		}
		for (int i = 0; i < lines.size(); i++) {
			g.drawString(font, lines.get(i), x + 5, ty + i * LINE_H, POTION_TEXT, false);
		}
	}

	private static void drawHotKeys(GuiGraphics g, Font font, Minecraft mc, int x, int y, int w, int h) {
		drawPanel(g, font, x, y, w, h, "HotKeys");
		String[] labels = {
				"Drop " + mc.options.keyDrop.getTranslatedKeyMessage().getString(),
				"Inv " + mc.options.keyInventory.getTranslatedKeyMessage().getString(),
				"Swap " + mc.options.keySwapOffhand.getTranslatedKeyMessage().getString()
		};
		int ty = y + HEADER_H + 4;
		for (int i = 0; i < labels.length; i++) {
			g.drawString(font, font.plainSubstrByWidth(labels[i], w - 10), x + 5, ty + i * LINE_H, MUTED, false);
		}
	}

	/** Panel z cienkim nagłówkiem i akcentem. */
	private static void drawPanel(GuiGraphics g, Font font, int x, int y, int w, int h, String title) {
		drawPanelBase(g, x, y, w, h);
		g.fill(x + 1, y + 1, x + w - 1, y + HEADER_H, HEADER_BG);
		g.fill(x, y, x + 2, y + HEADER_H, ACCENT);
		g.fill(x + 1, y + HEADER_H, x + w - 1, y + HEADER_H + 1, PANEL_BORDER);
		g.drawString(font, title, x + 5, y + 2, TEXT, false);
	}

	/** Samo tło i ramka, bez nagłówka. */
	private static void drawPanelBase(GuiGraphics g, int x, int y, int w, int h) {
		g.fill(x, y, x + w, y + h, PANEL_BORDER);
		g.fill(x + 1, y + 1, x + w - 1, y + h - 1, PANEL_BG);
	}
}
