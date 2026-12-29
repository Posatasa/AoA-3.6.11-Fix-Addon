package com.posatasa.aoa3fixes.mixin.aoa;

import com.posatasa.aoa3fixes.util.AttackSwingTracker;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.SwordItem;
import net.minecraft.potion.Effects;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Makes the random damage of the Lunar and Millennium Greatblades respect the attack cooldown.
 *
 * <h2>The bug</h2>
 *
 * <p>Both items set their weapon ATTACK_DAMAGE attribute to zero and roll their damage entirely
 * in {@code getDamageForAttack}. In 3.6.11 that roll is</p>
 *
 * <pre>random * (maxDamage - baseDamage) + baseDamage - 1</pre>
 *
 * <p>where {@code baseDamage} is the already cooldown-scaled amount from {@code LivingHurtEvent}.
 * Because the weapon attribute contributes almost nothing (only the player's base 1 damage),
 * the roll's ceiling stays at the fixed maximum at every cooldown level. Spam-clicking therefore
 * produces nearly the same damage as a fully charged swing. This is the same bug AoA later fixed
 * upstream by applying a swing-effectiveness multiplier to the random damage.</p>
 *
 * <h2>The fix</h2>
 *
 * <p>Recompute the weapon-specific part of the hit here, using the exact attack-strength scale
 * captured by {@link AttackSwingTracker} when the click started:</p>
 *
 * <pre>result = baseDamage + (weaponBase - playerBase + randomBonus) * (0.2 + 0.8 * swing^2)</pre>
 *
 * <p>The {@code - playerBase} term avoids counting the player's innate 1 attack damage twice;
 * the weapon base and the random bonus are both multiplied by the vanilla cooldown factor. At a
 * full swing the total range at no Strength/enchantments is the weapon's documented range
 * (12.5-37.5 for Lunar, 13.25-39.75 for Millennium); at zero charge it is 20% of that range,
 * exactly like a normal sword's cooldown scaling.</p>
 *
 * <p>{@code BaseGreatblade}'s falling Sever-enchantment bonus is preserved. Other BaseSword
 * weapons are not touched.</p>
 */
@Pseudo
@Mixin(
		targets = {
				"net.tslat.aoa3.content.item.weapon.greatblade.LunarGreatblade",
				"net.tslat.aoa3.content.item.weapon.greatblade.MillenniumGreatblade"
		},
		remap = false
)
public abstract class MixinRandomGreatblade {
	private static final String LUNAR_GREATBLADE = "net.tslat.aoa3.content.item.weapon.greatblade.LunarGreatblade";

	@Inject(
			method = "getDamageForAttack(Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/entity/LivingEntity;Lnet/minecraft/item/ItemStack;D)D",
			at = @At("HEAD"),
			cancellable = true,
			require = 0,
			remap = false
	)
	private void aoa3fixes$scaleRandomDamageWithCooldown(
			LivingEntity target,
			LivingEntity attacker,
			ItemStack stack,
			double baseDamage,
			CallbackInfoReturnable<Double> callback
	) {
		if (!(attacker instanceof PlayerEntity))
			return;

		PlayerEntity player = (PlayerEntity) attacker;
		float swing = MathHelper.clamp(AttackSwingTracker.getSwingStrength(player), 0.0F, 1.0F);
		double weaponBase = ((SwordItem) (Object) this).getDamage();
		// These are the maxDmg constants in the two 3.6.11 classes. Inlining them avoids a
		// @Shadow annotation on an AoA field: Mixin rejected that shadow at mod-load time
		// ("Found a remappable @Shadow annotation on maxDmg"), which made this whole fix a no-op.
		double maxDamage = LUNAR_GREATBLADE.equals(getClass().getName()) ? 37.5D : 39.75D;
		double cooldownFactor = 0.2D + 0.8D * swing * swing;
		double randomBonus = player.getRandom().nextFloat() * (maxDamage - weaponBase);
		double result = baseDamage + (weaponBase - 1.0D + randomBonus) * cooldownFactor;

		// BaseGreatblade's falling-attack bonus from the Sever enchantment.
		Enchantment sever = ForgeRegistries.ENCHANTMENTS.getValue(new ResourceLocation("aoa3", "sever"));

		if (sever != null
				&& swing >= 1.0F
				&& player.fallDistance > 0.0F
				&& !player.isOnGround()
				&& !player.onClimbable()
				&& !player.isInWater()
				&& !player.isPassenger()
				&& !player.hasEffect(Effects.BLINDNESS)) {
			result += 1.15D * EnchantmentHelper.getItemEnchantmentLevel(sever, stack);
		}

		callback.setReturnValue(result);
	}
}
