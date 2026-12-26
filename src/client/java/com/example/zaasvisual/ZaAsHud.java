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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;

import java.util.Collection;

/**
 * HUD z referencji: górny pasek (FPS, koordynaty), kafelek gracza z HP,
 * oraz panele Inventory, CoolDowns, Potions i HotKeys.
 */
public final class ZaAsHud {
	private static final int PANEL_BG = 0xE61A1D24;
	private static final int PANEL_BORDER = 0xFF2A2E38;
	private static final int TEXT = 0xFFE6E6E6;
	private static final int MUTED = 0xFF9AA0AC;
	private static final int HP_BG = 0xFF2A2E38;
	private static final int HP_FILL = 0xFFE23B3B;

	private ZaAsHud() {
	}

	public static void register() {
		HudElementRegistry.attachElementBefore(
				VanillaHudElements.CHAT,
				ResourceLocation.fromNamespaceAndPath("zaasvisual", "hud"),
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
		int x = 8;
		int y = 8;

		// Górny pasek
		String topText = mc.getFps() + " FPS  |  "
				+ player.getBlockX() + ", " + player.getBlockY() + ", " + player.getBlockZ();
		panel(g, x, y, font.width(topText) + 12, 16, null, font);
		g.drawString(font, topText, x + 6, y + 4, TEXT, false);

		// Lewa kolumna: Inventory + kafelek gracza
		int top = y + 22;
		int leftW = 150;
		panel(g, x, top, leftW, 60, "Inventory", font);

		int cardY = top + 68;
		panel(g, x, cardY, leftW, 44, null, font);
		PlayerFaceRenderer.draw(g, player.getSkin(), x + 6, cardY + 6, 32);
		g.drawString(font, player.getName().getString(), x + 44, cardY + 7, TEXT, false);

		float hp = player.getHealth();
		float maxHp = player.getMaxHealth();
		g.drawString(font, "HP: " + Math.round(hp), x + 44, cardY + 18, MUTED, false);

		int barW = leftW - 52;
		int filled = (int) (barW * Math.min(1.0F, hp / maxHp));
		g.fill(x + 44, cardY + 31, x + 44 + barW, cardY + 37, HP_BG);
		g.fill(x + 44, cardY + 31, x + 44 + filled, cardY + 37, HP_FILL);

		// Prawa kolumna: CoolDowns, Potions, HotKeys
		int rx = x + leftW + 8;
		int rw = 96;

		// CoolDowns: procent cooldownu przedmiotu w ręce
		panel(g, rx, top, rw, 22, "CoolDowns", font);
		ItemStack held = player.getMainHandItem();
		float partial = tickCounter.getGameTimeDeltaPartialTick(false);
		if (!held.isEmpty() && player.getCooldowns().isOnCooldown(held)) {
			float percent = player.getCooldowns().getCooldownPercent(held, partial);
			String cd = Math.round((1.0F - percent) * 100) + "%";
			g.drawString(font, cd, rx + rw - font.width(cd) - 6, top + 6, TEXT, false);
		}

		// Potions: pierwszy aktywny efekt i czas (+N, jeśli jest więcej)
		panel(g, rx, top + 26, rw, 22, "Potions", font);
		Collection<MobEffectInstance> effects = player.getActiveEffects();
		if (!effects.isEmpty()) {
			MobEffectInstance first = effects.iterator().next();
			String name = Component.translatable(first.getEffect().value().getDescriptionId()).getString();
			int secs = first.getDuration() / 20;
			String pot = name + " " + secs + "s" + (effects.size() > 1 ? " +" + (effects.size() - 1) : "");
			g.drawString(font, pot, rx + 6, top + 32, MUTED, false);
		}

		panel(g, rx, top + 52, rw, 22, "HotKeys", font);
	}

	private static void panel(GuiGraphics g, int x, int y, int w, int h, String title, Font font) {
		g.fill(x, y, x + w, y + h, PANEL_BORDER);
		g.fill(x + 1, y + 1, x + w - 1, y + h - 1, PANEL_BG);
		if (title != null) {
			g.drawString(font, title, x + 6, y + 6, TEXT, false);
		}
	}
}
