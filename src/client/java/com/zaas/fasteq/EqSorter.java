package com.zaas.fasteq;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;

/** Układa prawdziwe eq według wzoru, jedno kliknięcie co kilka ticków. */
public final class EqSorter {
	/** Numer "przycisku" przy zamianie z drugą ręką. */
	private static final int OFFHAND_BUTTON = 40;

	/** Odstęp między kliknięciami: 3 ticki = 0,15 s. Większa liczba = wolniej. */
	private static final int DELAY_TICKS = 3;

	private int wait;
	private final EqLayout layout;
	private final Deque<Integer> targets = new ArrayDeque<>();
	private final Deque<Click> clicks = new ArrayDeque<>();
	private final Set<Integer> done = new HashSet<>();

	private record Click(int slot, int button) {
	}

	public EqSorter(EqLayout layout) {
		this.layout = layout;
	}

	public void start(Minecraft client) {
		LocalPlayer player = client.player;
		if (player == null || !targets.isEmpty() || !clicks.isEmpty()) {
			return;
		}
		if (layout.isEmpty()) {
			player.displayClientMessage(Component.literal("fasteq_Zas: wzór jest pusty"), true);
			return;
		}
		done.clear();
		wait = 0;
		// najpierw hotbar i druga ręka, potem plecak
		for (int slot = EqLayout.HOTBAR; slot <= EqLayout.OFFHAND; slot++) {
			addTarget(slot);
		}
		for (int slot = EqLayout.FIRST; slot < EqLayout.HOTBAR; slot++) {
			addTarget(slot);
		}
	}

	private void addTarget(int slot) {
		if (layout.get(slot) != null) {
			targets.add(slot);
		}
	}

	public void tick(Minecraft client) {
		if (targets.isEmpty() && clicks.isEmpty()) {
			return;
		}
		LocalPlayer player = client.player;
		// przerwij, gdy gracz zginął albo otworzył skrzynię itp.
		if (player == null || client.gameMode == null || !player.isAlive() || player.containerMenu != player.inventoryMenu) {
			targets.clear();
			clicks.clear();
			return;
		}
		if (wait > 0) {
			wait--;
			return;
		}
		while (clicks.isEmpty() && !targets.isEmpty()) {
			plan(player.inventoryMenu, targets.poll());
		}
		Click click = clicks.poll();
		if (click != null) {
			wait = DELAY_TICKS - 1;
			client.gameMode.handleInventoryMouseClick(
					player.inventoryMenu.containerId, click.slot(), click.button(), ClickType.SWAP, player);
		}
	}

	private void plan(InventoryMenu menu, int target) {
		EqItem wanted = layout.get(target);
		if (wanted == null) {
			return;
		}
		if (!wanted.matches(menu.getSlot(target).getItem())) {
			int source = findSource(menu, target, wanted);
			if (source == -1) {
				return;
			}
			queueSwap(source, target);
		}
		done.add(target);
	}

	private int findSource(InventoryMenu menu, int target, EqItem wanted) {
		int best = -1;
		int bestScore = 0;
		for (int slot = EqLayout.FIRST; slot <= EqLayout.OFFHAND; slot++) {
			ItemStack stack = menu.getSlot(slot).getItem();
			if (slot == target || done.contains(slot) || !wanted.matches(stack)) {
				continue;
			}
			// najpierw stacki leżące nie na swoim miejscu, potem największe
			int score = stack.getCount() + (wanted.equals(layout.get(slot)) ? 0 : 1000);
			if (score > bestScore) {
				best = slot;
				bestScore = score;
			}
		}
		return best;
	}

	private void queueSwap(int source, int target) {
		if (target >= EqLayout.HOTBAR) {
			clicks.add(new Click(source, buttonFor(target)));
		} else if (source >= EqLayout.HOTBAR) {
			clicks.add(new Click(target, buttonFor(source)));
		} else {
			// dwa sloty plecaka: zamiana przez pierwszy slot hotbara, który potem wraca
			clicks.add(new Click(source, 0));
			clicks.add(new Click(target, 0));
			clicks.add(new Click(source, 0));
		}
	}

	private static int buttonFor(int slot) {
		return slot == EqLayout.OFFHAND ? OFFHAND_BUTTON : slot - EqLayout.HOTBAR;
	}
}
