package com.posatasa.aoa3fixes.mixin.aoa;

import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.GoalSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Restores the Visualent (Observer) boss's melee-attack AI.
 *
 * <h2>The problem</h2>
 *
 * <p>In 3.6.11 {@code VisualentEntity#func_184651_r()} (SRG name of
 * {@code MobEntity#registerGoals}) still registers, in this order: {@code RandomFlyingGoal} at
 * priority 1, {@code FlyingLookRandomlyGoal} at priority 2 and {@code FlyingMeleeAttackGoal} at
 * priority 3 - the same order 3.5.4 used. What changed in 3.6.11 is that
 * {@code FlyingMeleeAttackGoal} now claims the {@code MOVE + LOOK} control flags in its
 * constructor (the 3.5.4 version claimed none), while {@code FlyingLookRandomlyGoal} claims
 * {@code LOOK} and its {@code canUse()} always returns {@code true}.</p>
 *
 * <p>{@link GoalSelector} refuses to start a goal whose control flags are held by a
 * higher-priority (lower number) goal. So the always-runnable {@code FlyingLookRandomlyGoal} at
 * priority 2 permanently holds {@code LOOK}, and {@code FlyingMeleeAttackGoal} at priority 3 can
 * never start: the boss only looks at the player and never attacks. Every other flying melee mob
 * uses the base class {@code AoAFlyingMeleeMob#func_184651_r()}, where the attack goal is
 * registered at priority 2 and the look goal at priority 3, which is why only Visualent is
 * affected.</p>
 *
 * <h2>The fix</h2>
 *
 * <p>Redirect the {@code GoalSelector.addGoal(int, Goal)} calls inside
 * {@code VisualentEntity#func_184651_r()} and swap the two priorities back to the order the base
 * class uses: {@code FlyingMeleeAttackGoal} gets 2 and {@code FlyingLookRandomlyGoal} gets 3.
 * All other goals (including the target selector's) are added unchanged. Goal classes are
 * recognised by name because AoA is not on this add-on's compile classpath.</p>
 *
 * <p>{@code remap = false} with the SRG member names because both the target class
 * ({@code VisualentEntity}) and the redirected Minecraft method are matched as they exist at
 * runtime.</p>
 */
@Pseudo
@Mixin(targets = "net.tslat.aoa3.content.entity.boss.VisualentEntity", remap = false)
public abstract class MixinVisualentEntity {
	private static final String MELEE_ATTACK_GOAL = "net.tslat.aoa3.content.entity.ai.mob.FlyingMeleeAttackGoal";
	private static final String LOOK_RANDOMLY_GOAL = "net.tslat.aoa3.content.entity.ai.mob.FlyingLookRandomlyGoal";

	@Redirect(
			method = "func_184651_r()V",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/entity/ai/goal/GoalSelector;func_75776_a(ILnet/minecraft/entity/ai/goal/Goal;)V"
			),
			require = 0,
			remap = false
	)
	private static void aoa3fixes$restoreGoalPriorities(GoalSelector selector, int priority, Goal goal) {
		if (goal != null) {
			String name = goal.getClass().getName();

			if (MELEE_ATTACK_GOAL.equals(name)) {
				priority = 2;
			}
			else if (LOOK_RANDOMLY_GOAL.equals(name)) {
				priority = 3;
			}
		}

		selector.addGoal(priority, goal);
	}
}
