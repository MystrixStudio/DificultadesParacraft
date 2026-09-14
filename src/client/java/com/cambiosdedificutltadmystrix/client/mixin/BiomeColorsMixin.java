package com.cambiosdedificutltadmystrix.client.mixin;

import com.cambiosdedificutltadmystrix.client.ClientDifficultyState;
import com.cambiosdedificutltadmystrix.difficulty.Difficulty;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BiomeColors.class)
public abstract class BiomeColorsMixin {
    private static final int MYSTRIX_TOXIC_PURPLE = 0x8A2BE2;

    @Inject(method = "getAverageWaterColor", at = @At("HEAD"), cancellable = true)
    private static void mystrix$purpleToxicWater(
            BlockAndTintGetter level,
            BlockPos pos,
            CallbackInfoReturnable<Integer> cir
    ) {
        if (ClientDifficultyState.isActive(Difficulty.TOXIC_WATER)) {
            cir.setReturnValue(MYSTRIX_TOXIC_PURPLE);
        }
    }
}
