package com.posatasa.aoa3fixes.mixin.aoa;

import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.MobEntity;
import net.minecraft.entity.ai.attributes.Attributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.vector.Vector3d;
import net.minecraft.world.Difficulty;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Makes the Coral Guardian (Corallus) actually pursue a submerged target.
 *
 * <h2>What the logs showed</h2>
 *
 * <p>After the inherited {@code SwimGoal} had been removed, a Survival-mode test in the
 * fully-flooded L'Borean dimension showed the boss did acquire a target:
 * {@code target=ServerPlayerEntity}, {@code aggressive=true}, {@code navDone=false} and
 * {@code navCanFloat=true}, for tens of seconds. It also reached melee distance repeatedly, but
 * the distances cycled from below one block to eight-plus blocks. So this is not a targeting
 * failure. Corallus is a land-mob class using a 2D ground navigator and a movement controller
 * that jumps to change altitude. In open water its own water acceleration and momentum make it
 * overshoot the player, so it only lands hits while passing through (or when the player runs
 * into it) instead of settling into melee range.</p>
 *
 * <h2>What this mixin does</h2>
 *
 * <p>At the end of Corallus's tick, while both the boss and its target are in water and it can
 * see the target, replace the horizontal/vertical velocity with a modest direct 3D pursuit
 * velocity. This bypasses the ground-controller jump/overshoot for that boss only. Horizontal
 * speed is capped and tapers to zero near the target; vertical velocity is proportional to the
 * target's feet height. The attack goal, animation and damage logic are untouched - this only
 * closes the distance. Corallus's periodic leap is preserved by doing nothing while its
 * {@code shootStageTimer} is running (the leap and projectile barrage start together).</p>
 *
 * <p>The direct pursuit is server-side; the vanilla movement collision handling still applies
 * because this only sets the entity's velocity. It does nothing on land or when the target is
 * out of water, leaving the original AI and the periodic leap in charge there.</p>
 */
@Pseudo
@Mixin(targets = "net.tslat.aoa3.content.entity.boss.CorallusEntity", remap = false)
public abstract class MixinCorallusEntity {
	private static final double MAX_HORIZONTAL_SPEED = 0.20D;
	private static final double NEAR_DISTANCE = 0.8D;
	private static final double SLOWDOWN_DISTANCE = 2.8D;
	private static final double MAX_VERTICAL_SPEED = 0.18D;
	private static final double VERTICAL_GAIN = 0.15D;

	@Shadow
	private int shootStageTimer;

	@Inject(
			method = "func_70071_h_()V",
			at = @At("TAIL"),
			require = 0,
			remap = false
	)
	private void aoa3fixes$pursueSubmergedTarget(CallbackInfo ci) {
		MobEntity self = (MobEntity) (Object) this;

		if (self.level.isClientSide)
			return;

		// The leap and projectile barrage are deliberately left to the original AI.
		if (this.shootStageTimer > 0)
			return;

		if (self.level.getDifficulty() == Difficulty.PEACEFUL)
			return;

		if (!self.isInWater())
			return;

		LivingEntity target = self.getTarget();

		if (target == null || !target.isAlive() || !target.isInWaterOrBubble())
			return;

		if (target instanceof PlayerEntity) {
			PlayerEntity player = (PlayerEntity) target;

			if (player.isCreative() || player.isSpectator())
				return;
		}

		if (!self.getSensing().canSee(target))
			return;

		// If a wall is in the way, let the original navigator try to steer around it for a tick
		// instead of pinning the boss against the obstacle with the direct velocity.
		if (self.horizontalCollision)
			return;

		Vector3d currentMotion = self.getDeltaMovement();
		double deltaX = target.getX() - self.getX();
		double deltaZ = target.getZ() - self.getZ();
		double horizontalDistance = Math.sqrt(deltaX * deltaX + deltaZ * deltaZ);
		double horizontalSpeed = Math.min(
				MAX_HORIZONTAL_SPEED,
				self.getAttributeValue(Attributes.MOVEMENT_SPEED) * 0.6D
		);
		double desiredX;
		double desiredZ;

		if (horizontalDistance > NEAR_DISTANCE) {
			double slowdown = Math.min(1.0D, (horizontalDistance - NEAR_DISTANCE) / (SLOWDOWN_DISTANCE - NEAR_DISTANCE));
			double speed = horizontalSpeed * slowdown;

			desiredX = deltaX / horizontalDistance * speed;
			desiredZ = deltaZ / horizontalDistance * speed;
		}
		else {
			// Kill the residual water momentum that used to carry the boss past the player.
			desiredX = currentMotion.x * 0.25D;
			desiredZ = currentMotion.z * 0.25D;
		}

		double deltaY = target.getY() - self.getY();
		double desiredY = Math.abs(deltaY) < 0.25D
				? 0.0D
				: Math.max(-MAX_VERTICAL_SPEED, Math.min(MAX_VERTICAL_SPEED, deltaY * VERTICAL_GAIN));

		self.setDeltaMovement(desiredX, desiredY, desiredZ);
	}
}
