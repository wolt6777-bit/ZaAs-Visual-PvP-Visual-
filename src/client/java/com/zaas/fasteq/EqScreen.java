package com.zaas.fasteq;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Edytor wzoru: puste eq na górze, paleta przedmiotów na dole. */
public final class EqScreen extends Screen {
	private static final int CELL = 18;
	private static final int COLS = 12;
	private static final int ROWS = 4;

	private static final int PANEL_BG = 0xE0101318;
	private static final int SLOT_BG = 0xFF232833;
	private static final int HOVER = 0xFF3A4256;
	private static final int ACCENT = 0xFFE24A4A;
	private static final int TEXT = 0xFFEDEDED;
	private static final int MUTED = 0xFF8C93A3;

	private final EqLayout layout;
	private final KeyMapping openKey;
	private final List<EqItem> palette = new ArrayList<>();

	/** Przedmiot "trzymany" myszką. */
	private EqItem cursor;
	/** true = przenoszony ze slotu wzoru, więc stawiamy go tylko raz. */
	private boolean moving;
	private int scroll;
	private int gridX;
	private int top;
	private int paletteX;
	private int paletteY;

	public EqScreen(EqLayout layout, KeyMapping openKey) {
		super(Component.literal("fasteq_Zas"));
		this.layout = layout;
		this.openKey = openKey;
	}

	@Override
	protected void init() {
		gridX = width / 2 - 9 * CELL / 2;
		top = Math.max(4, height / 2 - 109);
		paletteX = width / 2 - COLS * CELL / 2;
		paletteY = top + 106;
		buildPalette();

		int y = paletteY + ROWS * CELL + 6;
		addRenderableWidget(Button.builder(Component.literal("Skopiuj moje eq"), b -> copyInventory())
				.bounds(width / 2 - 156, y, 100, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Wyczyść"), b -> layout.clear())
				.bounds(width / 2 - 50, y, 100, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Gotowe"), b -> onClose())
				.bounds(width / 2 + 56, y, 100, 20).build());
	}

	/** Najpierw to, co masz w eq (np. serwerowe mikstury), potem typowe rzeczy PvP. */
	private void buildPalette() {
		Set<EqItem> items = new LinkedHashSet<>();
		if (minecraft.player != null) {
			InventoryMenu menu = minecraft.player.inventoryMenu;
			for (int slot = EqLayout.FIRST; slot <= EqLayout.OFFHAND; slot++) {
				ItemStack stack = menu.getSlot(slot).getItem();
				if (!stack.isEmpty()) {
					items.add(EqItem.of(stack));
				}
			}
		}

		add(items, Items.ENDER_PEARL, Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE,
				Items.EXPERIENCE_BOTTLE, Items.TOTEM_OF_UNDYING);
		items.add(EqItem.of(PotionContents.createItemStack(Items.SPLASH_POTION, Potions.STRONG_HEALING)));
		items.add(EqItem.of(PotionContents.createItemStack(Items.SPLASH_POTION, Potions.STRONG_SWIFTNESS)));
		items.add(EqItem.of(PotionContents.createItemStack(Items.SPLASH_POTION, Potions.STRONG_STRENGTH)));
		items.add(EqItem.of(PotionContents.createItemStack(Items.SPLASH_POTION, Potions.STRONG_REGENERATION)));
		items.add(EqItem.of(PotionContents.createItemStack(Items.SPLASH_POTION, Potions.LONG_FIRE_RESISTANCE)));
		items.add(EqItem.of(PotionContents.createItemStack(Items.POTION, Potions.STRONG_SWIFTNESS)));
		items.add(EqItem.of(PotionContents.createItemStack(Items.POTION, Potions.STRONG_STRENGTH)));
		items.add(EqItem.of(PotionContents.createItemStack(Items.POTION, Potions.LONG_FIRE_RESISTANCE)));
		add(items, Items.NETHERITE_SWORD, Items.NETHERITE_AXE, Items.NETHERITE_PICKAXE, Items.DIAMOND_SWORD,
				Items.DIAMOND_AXE, Items.MACE, Items.BOW, Items.CROSSBOW, Items.ARROW, Items.SHIELD,
				Items.WIND_CHARGE, Items.ELYTRA, Items.FIREWORK_ROCKET, Items.COBWEB, Items.WATER_BUCKET,
				Items.LAVA_BUCKET, Items.OBSIDIAN, Items.END_CRYSTAL, Items.RESPAWN_ANCHOR, Items.GLOWSTONE,
				Items.GOLDEN_CARROT, Items.COOKED_BEEF);

		palette.clear();
		palette.addAll(items);
		scroll = Math.min(scroll, maxScroll());
	}

	private static void add(Set<EqItem> items, Item... types) {
		for (Item type : types) {
			items.add(EqItem.of(new ItemStack(type)));
		}
	}

	private void copyInventory() {
		if (minecraft.player == null) {
			return;
		}
		layout.clear();
		InventoryMenu menu = minecraft.player.inventoryMenu;
		for (int slot = EqLayout.FIRST; slot <= EqLayout.OFFHAND; slot++) {
			ItemStack stack = menu.getSlot(slot).getItem();
			if (!stack.isEmpty()) {
				layout.set(slot, EqItem.of(stack));
			}
		}
	}

	private int slotX(int slot) {
		return slot == EqLayout.OFFHAND ? gridX - CELL - 4 : gridX + ((slot - EqLayout.FIRST) % 9) * CELL;
	}

	private int slotY(int slot) {
		if (slot == EqLayout.OFFHAND) {
			return slotY(EqLayout.HOTBAR);
		}
		int row = (slot - EqLayout.FIRST) / 9;
		return top + 14 + row * CELL + (row == 3 ? 4 : 0);
	}

	private static boolean inside(double mx, double my, int x, int y) {
		return mx >= x && mx < x + CELL && my >= y && my < y + CELL;
	}

	private int slotAt(double mx, double my) {
		for (int slot = EqLayout.FIRST; slot <= EqLayout.OFFHAND; slot++) {
			if (inside(mx, my, slotX(slot), slotY(slot))) {
				return slot;
			}
		}
		return -1;
	}

	private int paletteAt(double mx, double my) {
		for (int i = 0; i < COLS * ROWS; i++) {
			if (inside(mx, my, paletteX + (i % COLS) * CELL, paletteY + (i / COLS) * CELL)) {
				int index = scroll * COLS + i;
				return index < palette.size() ? index : -1;
			}
		}
		return -1;
	}

	private int maxScroll() {
		return Math.max(0, (palette.size() + COLS - 1) / COLS - ROWS);
	}

	@Override
	public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
		g.fill(paletteX - 6, top - 4, paletteX + COLS * CELL + 6, paletteY + ROWS * CELL + 2, PANEL_BG);
		g.drawCenteredString(font, "fasteq_Zas: ułóż swój wzór", width / 2, top, TEXT);

		EqItem hovered = null;
		for (int slot = EqLayout.FIRST; slot <= EqLayout.OFFHAND; slot++) {
			EqItem item = layout.get(slot);
			if (drawCell(g, slotX(slot), slotY(slot), item, mouseX, mouseY)) {
				hovered = item;
			}
		}

		g.drawString(font, "Przedmioty (kliknij, żeby wybrać)", paletteX, paletteY - 10, MUTED, false);
		for (int i = 0; i < COLS * ROWS; i++) {
			int index = scroll * COLS + i;
			EqItem item = index < palette.size() ? palette.get(index) : null;
			int x = paletteX + (i % COLS) * CELL;
			int y = paletteY + (i / COLS) * CELL;
			if (item != null && !moving && item.equals(cursor)) {
				g.fill(x, y, x + CELL, y + CELL, ACCENT);
			}
			if (drawCell(g, x, y, item, mouseX, mouseY)) {
				hovered = item;
			}
		}

		super.render(g, mouseX, mouseY, partial);
		g.drawCenteredString(font, "LPM: postaw  PPM: usuń  Rolka: więcej", width / 2,
				paletteY + ROWS * CELL + 30, MUTED);

		if (cursor != null) {
			g.nextStratum();
			g.renderItem(cursor.toStack(), mouseX - 8, mouseY - 8);
		} else if (hovered != null) {
			g.setTooltipForNextFrame(font, hovered.toStack(), mouseX, mouseY);
		}
	}

	/** Rysuje slot i zwraca true, gdy mysz na nim stoi. */
	private boolean drawCell(GuiGraphics g, int x, int y, EqItem item, int mouseX, int mouseY) {
		boolean hover = inside(mouseX, mouseY, x, y);
		g.fill(x + 1, y + 1, x + CELL - 1, y + CELL - 1, hover ? HOVER : SLOT_BG);
		if (item != null) {
			g.renderItem(item.toStack(), x + 1, y + 1);
		}
		return hover;
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		boolean right = event.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT;
		int slot = slotAt(event.x(), event.y());
		if (slot != -1) {
			if (right) {
				layout.set(slot, null);
			} else if (cursor != null) {
				EqItem previous = layout.get(slot);
				layout.set(slot, cursor);
				if (moving) {
					// przy przenoszeniu zajęty slot oddaje swój przedmiot do ręki
					cursor = previous;
					moving = previous != null;
				}
			} else {
				cursor = layout.get(slot);
				moving = cursor != null;
				layout.set(slot, null);
			}
			return true;
		}
		int index = paletteAt(event.x(), event.y());
		if (index != -1 && !right) {
			EqItem picked = palette.get(index);
			cursor = !moving && picked.equals(cursor) ? null : picked;
			moving = false;
			return true;
		}
		if (right) {
			cursor = null;
			moving = false;
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	/** Przeciąganie maluje wybranym przedmiotem, wygodne np. do potek. */
	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
		int slot = slotAt(event.x(), event.y());
		if (slot != -1 && cursor != null && !moving && event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
			layout.set(slot, cursor);
			return true;
		}
		return super.mouseDragged(event, dx, dy);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) Math.signum(scrollY)));
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (openKey.matches(event) || minecraft.options.keyInventory.matches(event)) {
			onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void removed() {
		// przedmiot trzymany przy zamykaniu po prostu znika ze wzoru
		layout.save();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
