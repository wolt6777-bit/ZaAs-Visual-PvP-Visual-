package com.example.zaasvisual;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.RandomSource;

public class ZaAsVisualClient implements ClientModInitializer {
	// Czerwony kolor z referencji (ARGB bez alfa)
	private static final int SKY_RED = 0xFF1A1A;
	private static final int SPAWNS_PER_TICK = 8;
	private static final float SPARK_SCALE = 2.2F;

	@Override
	public void onInitializeClient() {
		ZaAsHud.register();

		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.level == null || client.player == null) {
				return;
			}

			RandomSource random = client.level.random;
			DustParticleOptions dust = new DustParticleOptions(SKY_RED, SPARK_SCALE);

			// Czerwone drobinki unoszące się nad graczem, bliżej i gęściej, żeby były widoczne
			for (int i = 0; i < SPAWNS_PER_TICK; i++) {
				double x = client.player.getX() + (random.nextDouble() - 0.5) * 60.0;
				double z = client.player.getZ() + (random.nextDouble() - 0.5) * 60.0;
				double y = client.player.getY() + 10.0 + random.nextDouble() * 30.0;
				client.level.addParticle(dust, x, y, z, 0.0, 0.01, 0.0);
			}
		});
	}
}
