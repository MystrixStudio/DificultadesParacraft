package com.cambiosdedificutltadmystrix.mixin;

import com.cambiosdedificutltadmystrix.difficulty.Difficulty;
import com.cambiosdedificutltadmystrix.difficulty.DifficultyManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Radiation disables every vanilla BoneMealItem growth entry point, not only
 * right-click use. This also closes dispenser and direct API calls that invoke
 * the vanilla static fertilization helpers used by direct/API/dispenser paths.
 */
@Mixin(BoneMealItem.class)
public abstract class BoneMealItemMixin {
    @Inject(method = "useOn", at = @At("HEAD"), cancellable = true)
    private void mystrix$disableBoneMealUse(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
        if (!context.getLevel().isClientSide && DifficultyManager.isActive(Difficulty.RADIATION)) {
            cir.setReturnValue(InteractionResult.FAIL);
        }
    }

    @Inject(method = "growCrop", at = @At("HEAD"), cancellable = true)
    private static void mystrix$disableCropFertilization(
            ItemStack stack,
            Level level,
            BlockPos pos,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (!level.isClientSide && DifficultyManager.isActive(Difficulty.RADIATION)) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "growWaterPlant", at = @At("HEAD"), cancellable = true)
    private static void mystrix$disableGroundFertilization(
            ItemStack stack,
            Level level,
            BlockPos pos,
            Direction facing,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (!level.isClientSide && DifficultyManager.isActive(Difficulty.RADIATION)) {
            cir.setReturnValue(false);
        }
    }
}
