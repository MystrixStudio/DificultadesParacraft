package com.cambiosdedificutltadmystrix.mixin;

import com.cambiosdedificutltadmystrix.difficulty.EternalFireExtinguishContext;
import net.minecraft.world.entity.projectile.ThrownPotion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Vanilla calls applyWater only for a thrown WATER potion. During that exact method
 * Fuego eterno must allow vanilla's extinguishFire/clearFire chain to complete.
 */
@Mixin(ThrownPotion.class)
public abstract class ThrownPotionWaterEternalFireMixin {
    @Inject(method = "applyWater", at = @At("HEAD"))
    private void mystrix$beginSplashWaterExtinguish(CallbackInfo ci) {
        EternalFireExtinguishContext.beginIntentionalExtinguish();
    }

    @Inject(method = "applyWater", at = @At("RETURN"))
    private void mystrix$endSplashWaterExtinguish(CallbackInfo ci) {
        EternalFireExtinguishContext.endIntentionalExtinguish();
    }
}
