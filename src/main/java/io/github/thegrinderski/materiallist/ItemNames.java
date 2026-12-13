package io.github.thegrinderski.materiallist;

import io.github.thegrinderski.materiallist.core.NameIndex;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Kennt alle Item-Namen auf Deutsch, Englisch und in der eingestellten Spielsprache
 * und liefert zu einer Item-ID den passenden ItemStack fuer die Anzeige.
 */
public final class ItemNames {
	private static NameIndex index;
	private static final Map<String, ItemStack> STACKS = new HashMap<>();

	private ItemNames() {
	}

	/** Baut den Namensindex beim ersten Aufruf auf. */
	public static NameIndex index() {
		if (index == null) {
			index = build();
		}
		return index;
	}

	/** Nach einem Wechsel der Spielsprache neu aufbauen. */
	public static void invalidate() {
		index = null;
	}

	private static NameIndex build() {
		NameIndex idx = new NameIndex();
		Minecraft mc = Minecraft.getInstance();
		ClientLanguage de = loadLanguage(mc, "de_de");
		ClientLanguage en = loadLanguage(mc, "en_us");
		for (Item item : BuiltInRegistries.ITEM) {
			if (item == Items.AIR) {
				continue;
			}
			Identifier key = BuiltInRegistries.ITEM.getKey(item);
			if (key == null) {
				continue;
			}
			String id = key.toString();
			String descriptionId = item.getDescriptionId();
			// Name in der aktuellen Spielsprache (beruecksichtigt auch Ressourcenpakete)
			idx.put(new ItemStack(item).getHoverName().getString(), id);
			if (de != null) {
				idx.put(de.getOrDefault(descriptionId, null), id);
			}
			if (en != null) {
				idx.put(en.getOrDefault(descriptionId, null), id);
			}
			idx.put(id, id);
			idx.put(key.getPath(), id);
		}
		MaterialListClient.LOGGER.info("Namensindex mit {} Eintraegen aufgebaut", idx.size());
		return idx;
	}

	private static ClientLanguage loadLanguage(Minecraft mc, String code) {
		try {
			return ClientLanguage.loadFrom(mc.getResourceManager(), List.of(code), false);
		} catch (Exception e) {
			MaterialListClient.LOGGER.warn("Sprache {} nicht verfuegbar: {}", code, e.toString());
			return null;
		}
	}

	/** ItemStack zur Anzeige, Barriere bei unbekannter ID. */
	public static ItemStack stack(String itemId) {
		if (itemId == null) {
			return new ItemStack(Items.BARRIER);
		}
		return STACKS.computeIfAbsent(itemId, id -> {
			Identifier key = Identifier.tryParse(id);
			Item item = key == null ? null : BuiltInRegistries.ITEM.getValue(key);
			return new ItemStack(item == null || item == Items.AIR ? Items.BARRIER : item);
		});
	}

	public static int maxStackSize(String itemId) {
		Integer size = stack(itemId).get(DataComponents.MAX_STACK_SIZE);
		return size == null || size < 1 ? 64 : size;
	}

	/** Anzeigename in der aktuellen Spielsprache, sonst der Name aus der Datei. */
	public static String displayName(String itemId, String fallback) {
		if (itemId == null) {
			return fallback;
		}
		return stack(itemId).getHoverName().getString();
	}

	public static String idOf(ItemStack stack) {
		Identifier key = BuiltInRegistries.ITEM.getKey(stack.getItem());
		return key == null ? null : key.toString();
	}
}
