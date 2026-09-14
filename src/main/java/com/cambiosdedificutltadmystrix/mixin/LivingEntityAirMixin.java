package com.cambiosdedificutltadmystrix.mixin;

import com.cambiosdedificutltadmystrix.difficulty.Difficulty;
import com.cambiosdedificutltadmystrix.difficulty.DifficultyManager;
import com.cambiosdedificutltadmystrix.difficulty.WaterHazardProtection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityAirMixin {
    @Inject(method = "decreaseAirSupply", at = @At("RETURN"), cancellable = true)
    private void mystrix$ignoreRespirationEnchant(int air, CallbackInfoReturnable<Integer> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self instanceof ServerPlayer
                && DifficultyManager.isActive(Difficulty.FIRST_DECREE)
                && !WaterHazardProtection.isProtectedFromWaterHazards(self)) {
            // Un punto por tick, siempre: Respiración del casco ya no alarga el oxígeno.
            cir.setReturnValue(air - 1);
        }
    }
}
