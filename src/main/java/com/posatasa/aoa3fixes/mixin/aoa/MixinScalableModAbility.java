package com.posatasa.aoa3fixes.mixin.aoa;

import com.posatasa.aoa3fixes.util.ScalableAbilityAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Adds {@link ScalableAbilityAccess} to AoA's {@code ScalableModAbility}.
 *
 * <p>{@code getScaledValue()} is {@code protected}, so a mixin targeting an ability subclass in a
 * different package cannot call it. {@code @Invoker} generates a public bridge inside the class
 * itself, which is exactly what the interface declares, so any {@code ScalableModAbility} (and thus
 * {@code BonusSmeltResult}) implements the interface after this mixin is applied.</p>
 *
 * <p>{@code remap = false} because the target method belongs to AoA, not to Minecraft.</p>
 */
@Pseudo
@Mixin(targets = "net.tslat.aoa3.player.ability.ScalableModAbility", remap = false)
public abstract class MixinScalableModAbility implements ScalableAbilityAccess {
	@Invoker(value = "getScaledValue", remap = false)
	public abstract float aoa3fixes$scaledValue();
}
