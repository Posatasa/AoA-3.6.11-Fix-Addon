package com.posatasa.aoa3fixes.util;

import net.minecraft.item.ItemStack;

/**
 * Duck interface added to AoA's {@code ItemSmeltingEvent} by
 * {@code com.posatasa.aoa3fixes.mixin.aoa.MixinItemSmeltingEvent}.
 *
 * <p>The event type lives in AoA, which this add-on deliberately does not compile against (it ships
 * none of AoA's code). Mixin handlers can therefore only see the event as {@code Object}; this
 * interface is how they reach its stack. The name is prefixed so it cannot collide with anything
 * AoA or another mod adds to the class.</p>
 */
public interface SmeltEventAccess {
	ItemStack aoa3fixes$outputStack();
}
