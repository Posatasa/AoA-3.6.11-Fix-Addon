package com.posatasa.aoa3fixes.mixin.aoa;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.util.math.EntityRayTraceResult;
import net.minecraft.util.math.RayTraceResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fixes the Phantom Staff's piercing shot damaging the same target several times.
 *
 * <h2>What AoA does</h2>
 *
 * <p>{@code PhantomShotEntity#func_70227_a(RayTraceResult)} (the SRG name of
 * {@code ProjectileEntity#onHit}) has a {@code lastHit} UUID field and skips a target whose UUID
 * equals it - but {@code lastHit} is never assigned, so the check never fires. The entity branch
 * also does not remove the projectile (it is meant to pierce), so the shot damages the same target
 * over and over while it passes through.</p>
 *
 * <p>On top of that the projectile is ticked twice for impact purposes every tick: AoA's
 * {@code BaseEnergyShot#tick} does its own ray trace and calls {@code func_70227_a} directly, and
 * then calls {@code super.tick()} ({@code ThrowableEntity#tick}), which traces again and calls the
 * same {@code func_70227_a}. With the ray trace's oversized hit box both traces can hit the same
 * entity in the same tick, which is where the double hit (48 instead of 24) comes from;
 * {@code DamageUtil#dealMagicDamage} even resets {@code invulnerableTime} so the second hit is not
 * blocked by the damage-immunity window.</p>
 *
 * <h2>What this mixin does</h2>
 *
 * <p>Each projectile instance remembers every entity UUID it has already hit; an entity impact
 * for a UUID that is already in the set is cancelled. That makes the original author's intent
 * actually work: one hit of 24 damage per target, no matter how many ticks the shot overlaps it or
 * how many times the two tick paths call the impact handler for it, while the shot still passes
 * through and can hit every other entity once. The existing (inert) {@code lastHit} check is left
 * alone.</p>
 *
 * <p>{@code remap = false}: the target is an AoA class and {@code func_70227_a} is the SRG name it
 * was compiled with, so no mapping may be applied to it. The handler is not described with a
 * Minecraft-side {@code @Shadow}; only vanilla classes are referenced, and their names are stable
 * across mappings.</p>
 */
@Pseudo
@Mixin(targets = "net.tslat.aoa3.content.entity.projectile.staff.PhantomShotEntity", remap = false)
public abstract class MixinPhantomShotEntity {
	@Unique
	private Set<UUID> aoa3fixes$hitEntities;

	@Inject(
			method = "func_70227_a(Lnet/minecraft/util/math/RayTraceResult;)V",
			at = @At("HEAD"),
			cancellable = true,
			require = 0,
			remap = false
	)
	private void aoa3fixes$hitEachTargetOnce(RayTraceResult result, CallbackInfo ci) {
		// A block impact removes the shot, but BaseEnergyShot#tick still lets
		// ThrowableEntity#tick run afterwards, which can call this method a second time.
		if (!((Entity) (Object) this).isAlive()) {
			ci.cancel();

			return;
		}

		if (result.getType() != RayTraceResult.Type.ENTITY)
			return;

		Entity target = ((EntityRayTraceResult) result).getEntity();

		if (target == null)
			return;

		Set<UUID> hit = this.aoa3fixes$hitEntities;

		if (hit == null) {
			hit = new HashSet<>();
			this.aoa3fixes$hitEntities = hit;
		}

		if (!hit.add(target.getUUID()))
			ci.cancel();
	}
}
