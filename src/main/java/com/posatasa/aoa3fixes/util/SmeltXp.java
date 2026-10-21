package com.posatasa.aoa3fixes.util;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerEvent;

/**
 * Per-item delivery of Forge's {@link PlayerEvent.ItemSmeltedEvent}, which AoA's Extraction skill
 * listens to in order to award skill experience.
 *
 * <p>Vanilla fires that event once per take for the whole stack that left the furnace. AoA grants
 * experience for the event as a whole and ignores the stack size, so taking a stack of 64 smelted
 * ingots awarded exactly as much experience as taking a single ingot. Firing one event per item
 * restores the intended "every product grants experience once" behaviour without having to touch
 * AoA's skill code.</p>
 */
public final class SmeltXp {
	private SmeltXp() {}

	/** Fires {@code count} single-item smelted events, so each product settles once. */
	public static void firePerItem(PlayerEntity player, ItemStack stack, int count) {
		for (int i = 0; i < count; i++) {
			ItemStack single = stack.copy();

			single.setCount(1);
			MinecraftForge.EVENT_BUS.post(new PlayerEvent.ItemSmeltedEvent(player, single));
		}
	}
}
