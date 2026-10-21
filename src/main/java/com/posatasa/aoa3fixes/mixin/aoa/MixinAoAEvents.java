package com.posatasa.aoa3fixes.mixin.aoa;

import com.posatasa.aoa3fixes.util.SmeltBonus;
import com.posatasa.aoa3fixes.util.SmeltEventContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Stops AoA's {@code ItemSmeltingEvent} from being posted twice for one shift-click, and from being
 * posted at all for an empty stack.
 *
 * <h2>Why</h2>
 *
 * <p>AoA fires that event from two places: {@code FurnaceResultSlot#onTake} (normal click) and
 * {@code AbstractFurnaceContainer#quickMoveStack} (shift-click, before the items are moved). The
 * shift-click path also calls {@code onTake} afterwards, but with whatever is <em>left</em> in the
 * output slot - normally an empty stack, and in the "inventory has no room for all of it" case the
 * remainder that is still sitting in the furnace. AoA then rolls the bonus for that leftover as if
 * it had just been taken:</p>
 *
 * <ul>
 *   <li>with an empty stack it conjures a single extra item out of nothing (harmless, that stack
 *       is no longer referenced by the slot, but it is wasted work),</li>
 *   <li>with a leftover it grows a stack that is <em>still in the result slot</em>, i.e. it
 *       duplicates items every time the player shift-clicks with a partially full inventory. With
 *       the per-item fix that would have become up to one duplicated item per leftover item, so it
 *       has to be prevented.</li>
 * </ul>
 *
 * <p>Both calls hand over the very same {@code ItemStack} instance and happen within the same game
 * tick, while a genuine later take either uses a different instance (the item was removed, so the
 * slot holds a different or empty stack) or happens in a later tick. That is exactly what
 * {@link SmeltBonus#alreadySettled} keys on.</p>
 *
 * <p>{@code remap = false} because {@code AoAEvents} is AoA's; the parameter types are Minecraft
 * classes, whose names are stable in every mapping set, so no remapping is needed for them
 * either.</p>
 */
@Pseudo
@Mixin(targets = "net.tslat.aoa3.event.custom.AoAEvents", remap = false)
public abstract class MixinAoAEvents {
	@Inject(method = "firePlayerSmeltingEvent", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
	private static void aoa3fixes$skipDuplicateOrEmptyStack(PlayerEntity player, ItemStack stack, IInventory inventory,
			CallbackInfoReturnable<Boolean> cir) {
		if (stack.isEmpty() || SmeltBonus.alreadySettled(stack, player.level.getGameTime())) {
			cir.setReturnValue(false);
		}
		else {
			// Every listener of this event is handed the same ItemStack and the ability grows it in
			// place, so the size has to be remembered before the first of them runs.
			SmeltEventContext.begin(stack);
		}
	}

	@Inject(method = "firePlayerSmeltingEvent", at = @At("RETURN"), require = 0, remap = false)
	private static void aoa3fixes$endSettlement(PlayerEntity player, ItemStack stack, IInventory inventory,
			CallbackInfoReturnable<Boolean> cir) {
		SmeltEventContext.end();
	}
}
