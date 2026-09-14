package com.cambiosdedificutltadmystrix.mixin;

import com.cambiosdedificutltadmystrix.difficulty.Difficulty;
import com.cambiosdedificutltadmystrix.difficulty.DifficultyManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Radiation also blocks the vanilla bee crop-growth path. Bee pollination can
 * advance several crops without a random tick, so randomTick/bone-meal hooks
 * alone are not sufficient for a strict "vegetation does not grow" rule.
 */
@Mixin(targets = "net.minecraft.world.entity.animal.Bee$BeeGrowCropGoal")
public abstract class BeeGrowCropGoalMixin {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void mystrix$stopBeeCropGrowth(CallbackInfo ci) {
        if (DifficultyManager.isActive(Difficulty.RADIATION)) {
            ci.cancel();
        }
    }
}
