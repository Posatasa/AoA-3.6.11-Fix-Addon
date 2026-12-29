package com.posatasa.aoa3fixes.mixin.aoa;

import net.minecraft.entity.ai.goal.Goal;
import net.minecraft.entity.ai.goal.GoalSelector;
import net.minecraft.entity.ai.goal.SwimGoal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Removes the vanilla "swim to the surface" goal from the Coral Guardian (Corallus).
 *
 * <h2>The problem</h2>
 *
 * <p>{@code CorallusEntity} extends {@code AoAMeleeMob} and does not override
 * {@code func_184651_r()} (SRG name of {@code MobEntity#registerGoals}). The base class registers
 * the vanilla {@code SwimGoal} at priority 1, above the melee attack goal at priority 2. For a
 * mob that walks on land that is exactly what you want - {@code SwimGoal} makes it swim up out of
 * deep water. Corallus, however, is an underwater boss: while fighting beneath the water surface
 * {@code SwimGoal#canUse()} is true (it is deeper than the jump threshold) and its {@code tick()}
 * makes the boss jump 80% of the time, so it keeps leaving the fight to try to surface instead of
 * attacking.</p>
 *
 * <p>The dedicated underwater base class {@code AoAWaterMeleeMob} does not register {@code
 * SwimGoal} at all (it uses {@code RandomSwimmingGoal} instead), which confirms the goal is just
 * an inheritance leftover on Corallus.</p>
 *
 * <h2>The fix</h2>
 *
 * <p>Redirect the {@code GoalSelector.addGoal(int, Goal)} calls inside
 * {@code AoAMeleeMob#func_184651_r()} and drop the {@code SwimGoal} registration when the entity
 * being initialised is a {@code CorallusEntity}. Every other goal - and every other melee mob -
 * is registered unchanged.</p>
 *
 * <p>{@code remap = false} with the SRG names: the target class is AoA's and the redirected
 * method is matched by its runtime name; the handler itself calls {@code addGoal}, which the
 * build's reobf step rewrites to SRG as usual.</p>
 */
@Pseudo
@Mixin(targets = "net.tslat.aoa3.content.entity.base.AoAMeleeMob", remap = false)
public abstract class MixinAoAMeleeMob {
	private static final String CORALLUS_ENTITY = "net.tslat.aoa3.content.entity.boss.CorallusEntity";

	@Redirect(
			method = "func_184651_r()V",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/entity/ai/goal/GoalSelector;func_75776_a(ILnet/minecraft/entity/ai/goal/Goal;)V"
			),
			require = 0,
			remap = false
	)
	private void aoa3fixes$dropSurfaceGoalForCorallus(GoalSelector selector, int priority, Goal goal) {
		if (goal instanceof SwimGoal && CORALLUS_ENTITY.equals(this.getClass().getName()))
			return;

		selector.addGoal(priority, goal);
	}
}
