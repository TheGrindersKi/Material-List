package io.github.thegrinderski.materiallist.compat.litematica;

import fi.dy.masa.litematica.config.Configs;
import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.litematica.materials.MaterialListEntry;
import fi.dy.masa.litematica.materials.MaterialListPlacement;
import fi.dy.masa.litematica.scheduler.TaskScheduler;
import fi.dy.masa.litematica.scheduler.tasks.TaskCountBlocksPlacement;
import fi.dy.masa.litematica.schematic.placement.SchematicPlacement;
import io.github.thegrinderski.materiallist.compat.SchematicSource;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

/**
 * Anbindung an Litematica: listet die geladenen Platzierungen und zaehlt eine Platzierung
 * mit einer eigenen Materialliste, damit Litematicas angezeigte Liste unberuehrt bleibt.
 */
public final class LitematicaSource implements SchematicSource {
	@Override
	public List<Placement> placements() {
		List<Placement> out = new ArrayList<>();
		for (SchematicPlacement p : DataManager.getSchematicPlacementManager().getAllSchematicsPlacements()) {
			BlockPos o = p.getOrigin();
			out.add(new Placement(keyOf(p), p.getName(), o.getX(), o.getY(), o.getZ(), p.isEnabled()));
		}
		return out;
	}

	@Override
	public boolean count(String key, Consumer<List<Entry>> onDone) {
		SchematicPlacement placement = find(key);
		if (placement == null) {
			return false;
		}
		MaterialListPlacement list = new MaterialListPlacement(placement);
		list.setCompletionListener(() -> Minecraft.getInstance().execute(() -> onDone.accept(convert(list.getMaterialsAll()))));
		// wie MaterialListPlacement.reCreateMaterialList(), nur ohne Litematicas Hinweisfenster
		boolean ignoreState = Configs.Generic.MATERIAL_LIST_IGNORE_STATE.getBooleanValue();
		TaskScheduler.getInstanceClient().scheduleTask(new TaskCountBlocksPlacement(placement, list, ignoreState), 20);
		return true;
	}

	private static SchematicPlacement find(String key) {
		for (SchematicPlacement p : DataManager.getSchematicPlacementManager().getAllSchematicsPlacements()) {
			if (keyOf(p).equals(key)) {
				return p;
			}
		}
		return null;
	}

	static String keyOf(SchematicPlacement p) {
		if (p.getHashId() != null) {
			return p.getHashId().toString();
		}
		BlockPos o = p.getOrigin();
		return p.getName() + "@" + o.getX() + "," + o.getY() + "," + o.getZ();
	}

	private static List<Entry> convert(List<MaterialListEntry> entries) {
		List<Entry> out = new ArrayList<>();
		for (MaterialListEntry e : entries) {
			ItemStack stack = e.getStack();
			if (stack == null || stack.isEmpty()) {
				continue;
			}
			String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
			out.add(new Entry(id, stack.getHoverName().getString(), e.getCountTotal(), e.getCountMissing()));
		}
		return out;
	}
}
