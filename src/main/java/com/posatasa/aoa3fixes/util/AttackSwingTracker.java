package com.posatasa.aoa3fixes.util;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import com.posatasa.aoa3fixes.AoA3Fixes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Remembers the attack-strength scale of each player's current left-click attack.
 *
 * <p>Vanilla applies the attack cooldown inside {@code PlayerEntity.attack} and immediately
 * resets the cooldown ticker before the hit reaches {@code LivingHurtEvent}. AoA's
 * {@code getDamageForAttack} hook runs from that later event, so it cannot read the player's
 * cooldown anymore. This listener runs at the start of the attack (the Forge
 * {@link AttackEntityEvent} is posted by the same {@code onPlayerAttackTarget} hook that calls
 * the weapon's left-click callback) and stores the exact scale vanilla used for the hit.</p>
 *
 * <p>The value is read only by the fixes for the Millennium and Lunar Greatblades. If no
 * value is present (for example a damage event caused by something other than a normal
 * left-click), the callers fall back to a scale of 1.0, which preserves the non-cooldown bonus
 * rather than silently removing it.</p>
 */
@Mod.EventBusSubscriber(modid = AoA3Fixes.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AttackSwingTracker {
	private static final Map<UUID, Float> ATTACK_STRENGTH = new ConcurrentHashMap<>();

	private AttackSwingTracker() {
	}

	@SubscribeEvent
	public static void onAttack(AttackEntityEvent event) {
		PlayerEntity player = event.getPlayer();

		// Only the server-side attack value is used; ignore the client's separate copy so a
		// client tick can never overwrite the value read by the server's damage event.
		if (player != null && !player.level.isClientSide)
			ATTACK_STRENGTH.put(player.getUUID(), player.getAttackStrengthScale(0.5F));
	}

	@SubscribeEvent
	public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
		ATTACK_STRENGTH.remove(event.getPlayer().getUUID());
	}

	public static float getSwingStrength(PlayerEntity player) {
		Float strength = ATTACK_STRENGTH.get(player.getUUID());

		return strength == null ? 1.0F : strength;
	}
}
