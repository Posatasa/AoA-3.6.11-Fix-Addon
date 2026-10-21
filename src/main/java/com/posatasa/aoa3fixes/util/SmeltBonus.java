package com.posatasa.aoa3fixes.util;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Random;

/**
 * Logic behind the Extraction skill's "Bonus Smelt Result" ability ({@code aoa3:bonus_smelt_result}).
 *
 * <p>AoA 3.6.11 rolls that ability exactly once per {@code ItemSmeltingEvent}, no matter how many
 * items the stack in the furnace's result slot holds. Taking 64 smelted ingots in one click
 * therefore produced at most one bonus item, instead of one chance per ingot. The mod fixes that in
 * two steps:</p>
 *
 * <ol>
 *   <li>{@link #bonusItems} rolls the ability once <em>per item</em> when a multi-item stack is
 *       picked up.</li>
 *   <li>{@link #alreadySettled} suppresses the duplicate event AoA fires for the leftover stack
 *       when the output slot is emptied with shift-click. That leftover is still sitting in the
 *       slot, so settling it would both roll for items that have not been taken and, worse, grow
 *       the stack that stays behind in the furnace - i.e. duplicate items.</li>
 * </ol>
 *
 * <p>Neither method touches game classes, so both can be exercised by a plain {@code main()}.</p>
 */
public final class SmeltBonus {
	/**
	 * Stacks that have already been handed to the ability during the current game tick.
	 *
	 * <p>Keyed by identity because the whole point is to recognise the <em>same</em> {@code
	 * ItemStack} instance showing up twice. Thread-local because the integrated server and the
	 * client both run container code, on separate threads. Entries are dropped as soon as the tick
	 * advances, so the map never grows beyond the handful of stacks taken during one tick.</p>
	 */
	private static final ThreadLocal<Map<Object, Long>> SETTLED_THIS_TICK =
			ThreadLocal.withInitial(IdentityHashMap::new);

	private SmeltBonus() {}

	/**
	 * Rolls {@code chance} once per item and returns how many extra items that produced.
	 *
	 * <p>The seed is derived exactly the way AoA derives its own, from the ability's unique id and
	 * the current game time, so that the outcome still cannot be re-rolled by saving and reloading.
	 * The difference is that the two extra {@code setSeed(random.nextLong())} steps AoA performs are
	 * done <em>once</em> here and the following floats are then drawn from the same sequence,
	 * instead of every roll being reset to the very same seed. That reset is what made a multi-item
	 * stack all-or-nothing: within one 16-tick window every roll sees an identical seed, so either
	 * every item of the stack got a bonus or none did.</p>
	 *
	 * @param itemCount     number of items in the taken stack
	 * @param chance        the ability's scaled chance, {@code 0..1}
	 * @param uniqueIdHash  {@code BonusSmeltResult#uniqueIdHash}
	 * @param gameTime      {@code world.getGameTime()} at the time of the take
	 * @return number of bonus items to add to the stack, {@code 0..itemCount}
	 */
	public static int bonusItems(int itemCount, float chance, int uniqueIdHash, long gameTime) {
		if (itemCount <= 0 || chance <= 0f)
			return 0;

		if (chance >= 1f)
			return itemCount;

		Random random = new Random((long) uniqueIdHash * gameTime >> 4);

		random.setSeed(random.nextLong());
		random.setSeed(random.nextLong());

		int bonus = 0;

		for (int i = 0; i < itemCount; i++) {
			if (random.nextFloat() < chance)
				bonus++;
		}

		return bonus;
	}

	/**
	 * Records that {@code stack} is being settled now.
	 *
	 * @return {@code true} if the very same stack was already settled during {@code gameTime}, i.e.
	 *         this is the duplicate event AoA fires for a shift-click's leftover stack.
	 */
	public static boolean alreadySettled(Object stack, long gameTime) {
		Map<Object, Long> settled = SETTLED_THIS_TICK.get();

		settled.values().removeIf(tick -> tick != gameTime);

		return settled.put(stack, gameTime) != null;
	}
}
