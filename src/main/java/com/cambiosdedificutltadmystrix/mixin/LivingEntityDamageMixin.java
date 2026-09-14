package com.cambiosdedificutltadmystrix.mixin;

import com.cambiosdedificutltadmystrix.difficulty.Difficulty;
import com.cambiosdedificutltadmystrix.difficulty.DifficultyManager;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityDamageMixin {
    @ModifyVariable(method = "hurt", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float mystrix$multiplyDifficultyDamage(float amount, DamageSource source, float originalAmount) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.level().isClientSide || !(self instanceof Player)) return amount;

        /*
         * Lava is part of vanilla's #minecraft:is_fire tag. Handle it first as one
         * combined rule so Fuego infernal alone still triples lava while enabling
         * Fuego infernal + Lava mortal never stacks into an accidental x9.
         */
        if (source.is(DamageTypes.LAVA)) {
            boolean tripleLava = DifficultyManager.isActive(Difficulty.DEADLY_LAVA)
                    || DifficultyManager.isActive(Difficulty.INFERNAL_FIRE);
            return tripleLava ? amount * 3.0F : amount;
        }

        if (source.is(DamageTypeTags.IS_FIRE) && DifficultyManager.isActive(Difficulty.INFERNAL_FIRE)) {
            return amount * 3.0F;
        }
        return amount;
    }

    /**
     * Apply Caída aumentada x3 at vanilla's fall-damage calculation itself.
     * Only the fall multiplier changes, so unrelated damage can never be touched.
     */
    @ModifyVariable(method = "calculateFallDamage", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private float mystrix$multiplyFallDamageMultiplier(float damageMultiplier) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.level().isClientSide || !(self instanceof Player)) return damageMultiplier;
        return DifficultyManager.isActive(Difficulty.FALL_X3) ? damageMultiplier * 3.0F : damageMultiplier;
    }
}
