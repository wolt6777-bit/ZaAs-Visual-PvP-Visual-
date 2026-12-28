package com.zaas.fasteq;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;

/** Wzór eq, zapisywany w config/fasteq_zas.json. Numery slotów jak w InventoryMenu. */
public final class EqLayout {
	/** 9-35 plecak, 36-44 hotbar, 45 druga ręka. */
	public static final int FIRST = 9;
	public static final int HOTBAR = 36;
	public static final int OFFHAND = 45;

	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("fasteq_zas.json");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private final Map<Integer, EqItem> slots = new TreeMap<>();

	public EqItem get(int slot) {
		return slots.get(slot);
	}

	public void set(int slot, EqItem item) {
		if (item == null) {
			slots.remove(slot);
		} else {
			slots.put(slot, item);
		}
	}

	public void clear() {
		slots.clear();
	}

	public boolean isEmpty() {
		return slots.isEmpty();
	}

	public static EqLayout load() {
		EqLayout layout = new EqLayout();
		if (!Files.exists(FILE)) {
			return layout;
		}
		try (Reader reader = Files.newBufferedReader(FILE)) {
			Map<Integer, EqItem> saved = GSON.fromJson(reader, new TypeToken<Map<Integer, EqItem>>() {
			}.getType());
			if (saved != null) {
				layout.slots.putAll(saved);
			}
		} catch (IOException | JsonParseException e) {
			System.err.println("[fasteq_Zas] Nie mogę wczytać wzoru: " + e.getMessage());
		}
		return layout;
	}

	public void save() {
		try (Writer writer = Files.newBufferedWriter(FILE)) {
			GSON.toJson(slots, writer);
		} catch (IOException e) {
			System.err.println("[fasteq_Zas] Nie mogę zapisać wzoru: " + e.getMessage());
		}
	}
}
