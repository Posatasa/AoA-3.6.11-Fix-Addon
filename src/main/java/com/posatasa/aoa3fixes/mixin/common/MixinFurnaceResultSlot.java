package com.posatasa.aoa3fixes.mixin.common;

import com.posatasa.aoa3fixes.util.SmeltXp;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.container.FurnaceResultSlot;
import net.minecraft.inventory.container.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.hooks.BasicEventHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Makes taking a stack out of a furnace/blast furnace settle Forge's
 * {@link net.minecraftforge.event.entity.player.PlayerEvent.ItemSmeltedEvent} once per item, so
 * AoA's Extraction skill awards experience for every product instead of once per click.
 *
 * <h2>The problem</h2>
 *
 * <p>Vanilla fires that event once per take, carrying whatever stack {@code checkTakeAchievements}
 * was handed: the taken stack on a normal click, but the (usually empty) <em>leftover</em> stack on
 * a shift-click. AoA's {@code ExtractionSkill} then ignores the stack size entirely, so a stack of
 * 64 smelted ingots granted the experience of a single ingot.</p>
 *
 * <h2>How the item count is recovered</h2>
 *
 * <p>Vanilla already tracks it in {@code FurnaceResultSlot#removeCount}, but that field is reset
 * right before the event is fired, and shadowing it would need a refmap entry that the annotation
 * processor does not emit for a field on a remapped class. Instead the three places that hand
 * items out of the slot are hooked:</p>
 *
 * <ul>
 *   <li>{@code remove(int)} covers a normal click, a right-click half-stack, dropping the output
 *       and double-click pickup; its return value is exactly what left the slot, and it is read
 *       before AoA's bonus roll can grow that stack.</li>
 *   <li>{@code onQuickCraft(stack, count)} is the shift-click path; {@code count} is what was moved
 *       out of the slot.</li>
 *   <li>{@code onTake(player, stack)} is the fallback for the number-key swap, which empties the
 *       slot without calling {@code remove}. If the stack handed over is still the slot's contents,
 *       it is the leftover of a shift-click that {@code onQuickCraft} has already reported, so the
 *       recorded count is left alone.</li>
 * </ul>
 *
 * <p>While AoA is not installed this mixin does exactly what vanilla did, so the add-on stays inert
 * in a game without AoA.</p>
 */
@Mixin(FurnaceResultSlot.class)
public abstract class MixinFurnaceResultSlot {
	@Unique
	private int aoa3fixes$itemsTaken;

	@Inject(method = "remove(I)Lnet/minecraft/item/ItemStack;", at = @At("RETURN"), require = 1)
	private void aoa3fixes$captureRemoved(int amount, CallbackInfoReturnable<ItemStack> cir) {
		ItemStack removed = cir.getReturnValue();

		if (removed != null && !removed.isEmpty())
			this.aoa3fixes$itemsTaken = removed.getCount();
	}

	@Inject(method = "onQuickCraft(Lnet/minecraft/item/ItemStack;I)V", at = @At("HEAD"), require = 1)
	private void aoa3fixes$captureQuickCraft(ItemStack stack, int count, CallbackInfo ci) {
		this.aoa3fixes$itemsTaken = count;
	}

	@Inject(
			method = "onTake(Lnet/minecraft/entity/player/PlayerEntity;Lnet/minecraft/item/ItemStack;)Lnet/minecraft/item/ItemStack;",
			at = @At("HEAD"),
			require = 1
	)
	private void aoa3fixes$captureTake(PlayerEntity player, ItemStack stack, CallbackInfoReturnable<ItemStack> cir) {
		if (this.aoa3fixes$itemsTaken <= 0 && stack != ((Slot) (Object) this).getItem())
			this.aoa3fixes$itemsTaken = stack.getCount();
	}

	@Redirect(
			method = "checkTakeAchievements(Lnet/minecraft/item/ItemStack;)V",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraftforge/fml/hooks/BasicEventHooks;firePlayerSmeltedEvent(Lnet/minecraft/entity/player/PlayerEntity;Lnet/minecraft/item/ItemStack;)V"
			),
			require = 1
	)
	private void aoa3fixes$fireSmeltedEventPerItem(PlayerEntity player, ItemStack stack) {
		int taken = this.aoa3fixes$itemsTaken;

		this.aoa3fixes$itemsTaken = 0;

		if (!ModList.get().isLoaded("aoa3") || taken == 1) {
			BasicEventHooks.firePlayerSmeltedEvent(player, stack);
		}
		else if (taken > 1) {
			SmeltXp.firePerItem(player, stack, taken);
		}

		// taken <= 0: nothing actually left the slot (the shift-click leftover), so there is no
		// smelted item to report.
	}
}
