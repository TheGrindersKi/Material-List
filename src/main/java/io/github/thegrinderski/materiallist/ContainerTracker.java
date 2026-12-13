package io.github.thegrinderski.materiallist;

import io.github.thegrinderski.materiallist.core.ChestRef;
import io.github.thegrinderski.materiallist.core.MaterialProject;
import io.github.thegrinderski.materiallist.core.ProjectStore;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;

/**
 * Merkt sich, welcher Container gerade offen ist, und zaehlt den Inhalt verknuepfter Sammelkisten.
 */
public final class ContainerTracker {
	/** Ein Container in der Welt: Dimension, Position und ggf. zweite Haelfte einer Doppelkiste. */
	public record Target(String dimension, BlockPos pos, BlockPos partner) {
		public int[] canonical() {
			int[] a = {pos.getX(), pos.getY(), pos.getZ()};
			int[] b = partner == null ? null : new int[] {partner.getX(), partner.getY(), partner.getZ()};
			return ChestRef.canonical(a, b);
		}

		public int[] other() {
			if (partner == null) {
				return null;
			}
			int[] c = canonical();
			return c[0] == pos.getX() && c[1] == pos.getY() && c[2] == pos.getZ()
					? new int[] {partner.getX(), partner.getY(), partner.getZ()}
					: new int[] {pos.getX(), pos.getY(), pos.getZ()};
		}

		public String label() {
			return pos.getX() + " " + pos.getY() + " " + pos.getZ() + (partner != null ? " (Doppelkiste)" : "");
		}
	}

	private static Target pending;
	private static long pendingTime;
	private static Target open;
	private static AbstractContainerMenu openMenu;
	private static int ticksOpen;
	private static boolean sawContent;

	private ContainerTracker() {
	}

	/** Prueft, ob an der Position ein unterstuetzter Container steht, und liefert ihn. */
	public static Target targetAt(Level level, BlockPos pos) {
		BlockEntity be = level.getBlockEntity(pos);
		if (!(be instanceof ChestBlockEntity || be instanceof BarrelBlockEntity || be instanceof ShulkerBoxBlockEntity)) {
			return null;
		}
		BlockPos partner = null;
		BlockState state = level.getBlockState(pos);
		if (state.getBlock() instanceof ChestBlock && state.hasProperty(ChestBlock.TYPE)
				&& state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
			partner = pos.relative(ChestBlock.getConnectedDirection(state));
		}
		return new Target(dimensionOf(level), pos.immutable(), partner);
	}

	public static String dimensionOf(Level level) {
		return level.dimension().identifier().toString();
	}

	/** Spieler hat einen Block rechts angeklickt (nur Client). */
	public static void onUseBlock(Level level, BlockPos pos) {
		Target t = targetAt(level, pos);
		if (t != null) {
			pending = t;
			pendingTime = System.currentTimeMillis();
		}
	}

	/** Ein Container-Fenster wurde geoeffnet. Liefert den zugehoerigen Container oder {@code null}. */
	public static Target onContainerOpened(AbstractContainerMenu menu) {
		if (open != null && menu == openMenu) {
			return open; // gleiches Fenster neu aufgebaut (z. B. Fenstergroesse geaendert)
		}
		open = null;
		openMenu = null;
		if (!(menu instanceof ChestMenu || menu instanceof ShulkerBoxMenu)) {
			return null;
		}
		if (pending == null || System.currentTimeMillis() - pendingTime > 3000) {
			return null;
		}
		open = pending;
		openMenu = menu;
		pending = null;
		ticksOpen = 0;
		sawContent = false;
		return open;
	}

	public static Target openTarget() {
		return open;
	}

	public static void onContainerTick() {
		if (open == null) {
			return;
		}
		ticksOpen++;
		if (ticksOpen % 5 == 0) {
			recount();
		}
	}

	public static void onContainerClosed() {
		if (open != null) {
			recount();
		}
		open = null;
		openMenu = null;
	}

	/** Liste, zu der der offene Container gehoert. */
	public static MaterialProject ownerOfOpen() {
		if (open == null) {
			return null;
		}
		return ModState.store().ownerOf(open.dimension(), open.pos().getX(), open.pos().getY(), open.pos().getZ());
	}

	/** Zaehlt den Inhalt des offenen Containers und speichert ihn, wenn er eine Sammelkiste ist. */
	public static void recount() {
		if (open == null || openMenu == null) {
			return;
		}
		MaterialProject owner = ownerOfOpen();
		if (owner == null) {
			return;
		}
		ChestRef chest = owner.findChest(open.dimension(), open.pos().getX(), open.pos().getY(), open.pos().getZ());
		if (chest == null) {
			return;
		}
		Map<String, Long> counts = countContainer(openMenu);
		if (!counts.isEmpty()) {
			sawContent = true;
		}
		// Kurz nach dem Oeffnen kann der Inhalt noch fehlen: nicht mit "leer" ueberschreiben
		if (counts.isEmpty() && !sawContent && ticksOpen < 20) {
			return;
		}
		if (!counts.equals(chest.contents)) {
			chest.contents = counts;
			ModState.markDirty();
		}
		chest.updatedAt = System.currentTimeMillis();
	}

	/** Zaehlt alle Items im Container-Teil des Menues, inklusive Inhalt von Shulkerboxen. */
	public static Map<String, Long> countContainer(AbstractContainerMenu menu) {
		Map<String, Long> counts = new LinkedHashMap<>();
		for (Slot slot : menu.slots) {
			if (slot.container instanceof Inventory) {
				continue;
			}
			addStack(counts, slot.getItem());
		}
		return counts;
	}

	private static void addStack(Map<String, Long> counts, ItemStack stack) {
		if (stack == null || stack.isEmpty()) {
			return;
		}
		String id = ItemNames.idOf(stack);
		if (id != null) {
			counts.merge(id, (long) stack.getCount(), Long::sum);
		}
		ItemContainerContents inner = stack.get(DataComponents.CONTAINER);
		if (inner != null) {
			inner.nonEmptyItemCopyStream().forEach(s -> addStack(counts, s));
		}
	}

	/**
	 * Verknuepft den Container mit der Liste oder loest die Verknuepfung.
	 * Eine Kiste gehoert immer zu hoechstens einer Liste.
	 */
	public static Component toggleLink(Target t, MaterialProject project) {
		ProjectStore store = ModState.store();
		MaterialProject owner = store.ownerOf(t.dimension(), t.pos().getX(), t.pos().getY(), t.pos().getZ());
		if (owner != null) {
			store.unlink(t.dimension(), t.pos().getX(), t.pos().getY(), t.pos().getZ());
			ModState.markDirty();
			return Component.translatable("materiallist.msg.unlinked", owner.name);
		}
		if (project == null) {
			return Component.translatable("materiallist.msg.no_list");
		}
		int[] c = t.canonical();
		project.chests.add(new ChestRef(t.dimension(), c[0], c[1], c[2], t.other()));
		ModState.markDirty();
		if (open != null && open.equals(t)) {
			sawContent = false;
			ticksOpen = 20;
			recount();
		}
		return Component.translatable("materiallist.msg.linked", project.name);
	}

	/** Taste "Sammelkiste zuordnen": verknuepft den Container unter dem Fadenkreuz mit der aktiven Liste. */
	public static void toggleLookedAt(Minecraft mc) {
		if (mc.level == null || mc.player == null) {
			return;
		}
		if (!(mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit)
				|| hit.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK) {
			mc.player.sendOverlayMessage(Component.translatable("materiallist.msg.look_at_chest"));
			return;
		}
		Target t = targetAt(mc.level, hit.getBlockPos());
		if (t == null) {
			mc.player.sendOverlayMessage(Component.translatable("materiallist.msg.not_container"));
			return;
		}
		mc.player.sendOverlayMessage(toggleLink(t, ModState.store().active()));
	}
}
