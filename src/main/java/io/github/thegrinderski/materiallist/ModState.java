package io.github.thegrinderski.materiallist;

import io.github.thegrinderski.materiallist.core.ClientSettings;
import io.github.thegrinderski.materiallist.core.ProjectStore;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;

/**
 * Haelt die Listen des aktuellen Servers und speichert sie in
 * {@code config/materiallist/<server>.json}.
 */
public final class ModState {
	private static ProjectStore store = new ProjectStore();
	private static String serverKey;
	private static boolean dirty;
	private static long lastSave;

	private ModState() {
	}

	private static ClientSettings settings;

	/** Einstellungen fuer alle Server, aus {@code config/materiallist/settings.json}. */
	public static ClientSettings settings() {
		if (settings == null) {
			try {
				settings = ClientSettings.load(configDir().resolve("settings.json"));
			} catch (IOException e) {
				MaterialListClient.LOGGER.error("Konnte Einstellungen nicht laden, nutze Standardwerte", e);
				settings = new ClientSettings();
			}
		}
		return settings;
	}

	public static void saveSettings() {
		try {
			settings().save(configDir().resolve("settings.json"));
		} catch (IOException e) {
			MaterialListClient.LOGGER.error("Konnte Einstellungen nicht speichern", e);
		}
	}

	public static ProjectStore store() {
		ensureLoaded();
		return store;
	}

	public static void markDirty() {
		dirty = true;
	}

	/** Wird beim Betreten eines Servers oder einer Welt aufgerufen. */
	public static void onJoin() {
		String key = currentServerKey();
		if (!key.equals(serverKey)) {
			saveNow();
			load(key);
		}
	}

	public static void onDisconnect() {
		saveNow();
	}

	/** Speichert spaetestens alle 3 Sekunden, wenn sich etwas geaendert hat. */
	public static void tick() {
		if (dirty && System.currentTimeMillis() - lastSave > 3000) {
			saveNow();
		}
	}

	public static void saveNow() {
		if (!dirty || serverKey == null) {
			return;
		}
		try {
			store.save(file(serverKey));
			dirty = false;
			lastSave = System.currentTimeMillis();
		} catch (IOException e) {
			MaterialListClient.LOGGER.error("Konnte Materiallisten nicht speichern", e);
		}
	}

	public static Path configDir() {
		return FabricLoader.getInstance().getConfigDir().resolve(MaterialListClient.MOD_ID);
	}

	private static void ensureLoaded() {
		if (serverKey == null) {
			load(currentServerKey());
		}
	}

	private static void load(String key) {
		serverKey = key;
		try {
			store = ProjectStore.load(file(key));
		} catch (IOException e) {
			MaterialListClient.LOGGER.error("Konnte Materiallisten nicht laden, starte mit leerer Liste", e);
			store = new ProjectStore();
		}
		dirty = false;
	}

	private static Path file(String key) {
		return configDir().resolve("servers").resolve(key + ".json");
	}

	static String currentServerKey() {
		Minecraft mc = Minecraft.getInstance();
		ServerData server = mc.getCurrentServer();
		if (server != null && server.ip != null && !server.ip.isBlank()) {
			return sanitize(server.ip);
		}
		return "singleplayer";
	}

	static String sanitize(String s) {
		String cleaned = s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9._-]+", "_");
		return cleaned.isBlank() ? "server" : cleaned;
	}
}
