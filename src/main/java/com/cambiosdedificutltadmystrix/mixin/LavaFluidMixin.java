package com.cambiosdedificutltadmystrix.mixin;

import com.cambiosdedificutltadmystrix.difficulty.Difficulty;
import com.cambiosdedificutltadmystrix.difficulty.DifficultyManager;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.LavaFluid;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LavaFluid.class)
public abstract class LavaFluidMixin {
    @Inject(method = "getTickDelay", at = @At("HEAD"), cancellable = true)
    private void mystrix$waterSpeedLava(LevelReader level, CallbackInfoReturnable<Integer> cir) {
        if (DifficultyManager.isActive(Difficulty.SLIPPERY_LAVA)) {
            // Water-like update cadence.
            cir.setReturnValue(5);
        }
    }

    @Inject(method = "getSpreadDelay", at = @At("HEAD"), cancellable = true)
    private void mystrix$waterSpreadDelay(
            Level level,
            BlockPos pos,
            FluidState currentState,
            FluidState newState,
            CallbackInfoReturnable<Integer> cir
    ) {
        if (DifficultyManager.isActive(Difficulty.SLIPPERY_LAVA)) {
            // LavaFluid normally adds additional spread delay in several situations.
            // Pinning this path too makes the visual/physical propagation match water cadence more closely.
            cir.setReturnValue(5);
        }
    }
}
