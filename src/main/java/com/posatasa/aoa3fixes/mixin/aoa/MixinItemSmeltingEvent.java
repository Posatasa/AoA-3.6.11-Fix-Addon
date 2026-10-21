package com.posatasa.aoa3fixes.mixin.aoa;

import com.posatasa.aoa3fixes.util.SmeltEventAccess;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;

/**
 * Exposes {@code ItemSmeltingEvent#getOutputStack()} through {@link SmeltEventAccess} so that the
 * ability mixin, which can only hold the event as {@code Object}, can read the stack it carries.
 *
 * <p>The event class is AoA's, hence {@code remap = false} and {@link Pseudo}. The config this
 * mixin is listed in is {@code required: false}, so a mismatched AoA version degrades to "fix not
 * applied" instead of a crash.</p>
 */
@Pseudo
@Mixin(targets = "net.tslat.aoa3.event.custom.events.ItemSmeltingEvent", remap = false)
public abstract class MixinItemSmeltingEvent implements SmeltEventAccess {
	@Shadow(remap = false)
	public abstract ItemStack getOutputStack();

	@Override
	public ItemStack aoa3fixes$outputStack() {
		return this.getOutputStack();
	}
}
