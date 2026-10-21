package com.posatasa.aoa3fixes.util;

import net.minecraft.item.ItemStack;

/**
 * Snapshot of how many items the smelting event was fired for, so that every listener sees the
 * same number.
 *
 * <p>AoA gives every unlocked copy of the "Bonus Smelt Result" ability its own listener on the
 * same {@code ItemSmeltingEvent}, and every listener is handed the <em>same</em>
 * {@code ItemStack}. The ability grows that stack in place, so a listener that reads
 * {@code stack.getCount()} sees the count a previous listener already increased. With the three
 * copies unlocked at Extraction 16/48/82 that turns into a runaway: 1 item becomes at most
 * 1 + 1 + 2 + 3 = 7 items instead of the intended 4, and a whole stack multiplies even further.</p>
 *
 * <p>The count is therefore captured once, in {@code AoAEvents#firePlayerSmeltingEvent} before the
 * event is posted, and every ability handler reads it back from here instead of from the stack.</p>
 *
 * <p>Thread-local because the integrated server and the client both run container code on their own
 * threads. {@link #itemCount} also checks the stack identity, so a context that was not cleaned up
 * (for example because a listener threw) can never be applied to an unrelated stack.</p>
 */
public final class SmeltEventContext {
	private static final ThreadLocal<SmeltEventContext> CURRENT = new ThreadLocal<>();

	private final ItemStack stack;
	private final int itemCount;

	private SmeltEventContext(ItemStack stack, int itemCount) {
		this.stack = stack;
		this.itemCount = itemCount;
	}

	/** Records the stack and its current size before any listener can modify it. */
	public static void begin(ItemStack stack) {
		CURRENT.set(new SmeltEventContext(stack, stack.getCount()));
	}

	/** Drops the snapshot once the event has been handled. */
	public static void end() {
		CURRENT.remove();
	}

	/**
	 * @return the size the stack had when the event was posted, or {@code -1} if this stack is not
	 *         the one the current event was fired for.
	 */
	public static int itemCount(ItemStack stack) {
		SmeltEventContext context = CURRENT.get();

		return context != null && context.stack == stack ? context.itemCount : -1;
	}
}
