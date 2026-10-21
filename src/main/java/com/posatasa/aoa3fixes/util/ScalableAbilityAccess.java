package com.posatasa.aoa3fixes.util;

/**
 * Accessor for {@code ScalableModAbility#getScaledValue()}, which is {@code protected} in AoA.
 *
 * <p>Implemented by {@code com.posatasa.aoa3fixes.mixin.aoa.MixinScalableModAbility}, so any AoA
 * ability that extends {@code ScalableModAbility} can be asked for its level-scaled chance without
 * the add-on needing AoA on its compile classpath. Guard the cast with {@code instanceof}: if the
 * AoA version in use does not match, the mixin is skipped and the cast would throw.</p>
 */
public interface ScalableAbilityAccess {
	float aoa3fixes$scaledValue();
}
