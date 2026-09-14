package com.cambiosdedificutltadmystrix.client.mixin;

import com.cambiosdedificutltadmystrix.client.ClientDifficultyState;
import com.cambiosdedificutltadmystrix.difficulty.Difficulty;
import net.minecraft.world.level.biome.Biome;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Fundamental water-color fallback. Alternative renderers frequently query Biome#getWaterColor
 * directly instead of calling vanilla BiomeColors#getAverageWaterColor.
 */
@Mixin(Biome.class)
public abstract class BiomeWaterColorMixin {
    private static final int MYSTRIX_TOXIC_PURPLE = 0x8A2BE2;

    @Inject(method = "getWaterColor", at = @At("HEAD"), cancellable = true)
    private void mystrix$purpleBiomeWater(CallbackInfoReturnable<Integer> cir) {
        if (ClientDifficultyState.isActive(Difficulty.TOXIC_WATER)) {
            cir.setReturnValue(MYSTRIX_TOXIC_PURPLE);
        }
    }
}
