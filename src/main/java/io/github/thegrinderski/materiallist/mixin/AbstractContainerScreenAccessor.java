package io.github.thegrinderski.materiallist.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Zugriff auf Position und Groesse eines Container-Fensters, um das Seitenpanel daneben zu zeichnen. */
@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {
	@Accessor("leftPos")
	int materiallist$getLeftPos();

	@Accessor("topPos")
	int materiallist$getTopPos();

	@Accessor("imageWidth")
	int materiallist$getImageWidth();

	@Accessor("imageHeight")
	int materiallist$getImageHeight();
}
