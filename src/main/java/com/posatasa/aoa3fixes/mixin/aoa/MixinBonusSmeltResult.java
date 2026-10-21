package com.posatasa.aoa3fixes.mixin.aoa;

import com.posatasa.aoa3fixes.util.ScalableAbilityAccess;
import com.posatasa.aoa3fixes.util.SmeltBonus;
import com.posatasa.aoa3fixes.util.SmeltEventAccess;
import com.posatasa.aoa3fixes.util.SmeltEventContext;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerEvent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fixes the Extraction skill's "Bonus Smelt Result" ability settling a multi-item stack only once.
 *
 * <h2>What AoA does</h2>
 *
 * <p>{@code BonusSmeltResult#handleItemSmelting} rolls its chance once and does
 * {@code stack.setCount(count + 1)}, whatever {@code count} is. Take 64 smelted ingots out of a
 * furnace in one click and you got at most one extra ingot instead of 64 rolls. AoA even has three
 * separate copies of that ability (unlocked at Extraction 16, 48 and 82), and each of them was
 * equally limited to one roll per take.</p>
 *
 * <h2>What this mixin does</h2>
 *
 * <p>For a stack of more than one item it cancels AoA's single roll and instead rolls the ability
 * once per item ({@link SmeltBonus#bonusItems}), growing the stack by the number of successes. The
 * stack object is the one the game then hands to the player, so the extra items are delivered
 * normally. Single-item takes are left to AoA's own code, so nothing changes there.</p>
 *
 * <p>{@code remap = false} because every member involved belongs to AoA or Forge-side types, not to
 * a remapped Minecraft member; {@code @Coerce} lets the handler declare the event as
 * {@code Object} because AoA's event class is not on this add-on's compile classpath.</p>
 */
@Pseudo
@Mixin(targets = "net.tslat.aoa3.player.ability.BonusSmeltResult", remap = false)
public abstract class MixinBonusSmeltResult {
	@Shadow(remap = false)
	@Final
	private int uniqueIdHash;

	@Inject(method = "handleItemSmelting", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
	private void aoa3fixes$rollOncePerItem(@Coerce Object event, CallbackInfo ci) {
		if (!(event instanceof SmeltEventAccess) || !(this instanceof ScalableAbilityAccess))
			return;

		ItemStack smelted = ((SmeltEventAccess) event).aoa3fixes$outputStack();
		// The size at the moment the event was posted: the other copies of this ability grow the
		// very same stack, so reading it here would count their bonus items as smelted ones.
		int count = SmeltEventContext.itemCount(smelted);

		if (count < 0)
			count = smelted.getCount();

		// Empty (nothing to settle) and single-item stacks keep AoA's own behaviour. Empty stacks
		// are normally filtered out before the event is posted, see MixinAoAEvents.
		if (count <= 1)
			return;

		// AoA never applies this ability to food (that is the smoker's job).
		if (smelted.getItem().getFoodProperties() != null)
			return;

		PlayerEntity player = ((PlayerEvent) event).getPlayer();
		float chance = ((ScalableAbilityAccess) this).aoa3fixes$scaledValue();
		int bonus = SmeltBonus.bonusItems(count, chance, this.uniqueIdHash, player.level.getGameTime());

		if (bonus > 0)
			smelted.grow(bonus);

		ci.cancel();
	}
}
