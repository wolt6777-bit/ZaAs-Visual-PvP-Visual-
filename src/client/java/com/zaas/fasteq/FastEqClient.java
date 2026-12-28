package com.zaas.fasteq;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public final class FastEqClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		EqLayout layout = EqLayout.load();
		EqSorter sorter = new EqSorter(layout);

		KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("fasteq_zas", "main"));
		KeyMapping openKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.fasteq_zas.open", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_O, category));
		KeyMapping sortKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
				"key.fasteq_zas.sort", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, category));

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (openKey.consumeClick()) {
				if (client.player != null && client.screen == null) {
					client.setScreen(new EqScreen(layout, openKey));
				}
			}
			while (sortKey.consumeClick()) {
				sorter.start(client);
			}
			sorter.tick(client);
		});
	}
}
