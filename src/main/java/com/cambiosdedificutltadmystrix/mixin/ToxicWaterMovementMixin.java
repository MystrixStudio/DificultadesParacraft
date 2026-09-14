package com.cambiosdedificutltadmystrix.mixin;

import com.cambiosdedificutltadmystrix.difficulty.Difficulty;
import com.cambiosdedificutltadmystrix.difficulty.DifficultyManager;
import com.cambiosdedificutltadmystrix.difficulty.WaterHazardProtection;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Server-side authority for the lava-like movement of Agua Tóxica. */
@Mixin(LivingEntity.class)
public abstract class ToxicWaterMovementMixin {
    private static final float MYSTRIX_LAVA_LIKE_WATER_DRAG = 0.5F;
    private static final double MYSTRIX_SPRINT_NORMALIZER = 0.5D / 0.9D;

    @Inject(method = "getWaterSlowDown", at = @At("HEAD"), cancellable = true)
    private void mystrix$toxicWaterUsesLavaDrag(CallbackInfoReturnable<Float> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.level().isClientSide
                || !(self instanceof Player)
                || WaterHazardProtection.isProtectedFromWaterHazards(self)
                || !DifficultyManager.isActive(Difficulty.TOXIC_WATER)
                || !mystrix$isTouchingWater(self)) {
            return;
        }
        cir.setReturnValue(MYSTRIX_LAVA_LIKE_WATER_DRAG);
    }

    @Inject(method = "travel", at = @At("TAIL"))
    private void mystrix$normalizeToxicSprintSwimming(Vec3 movementInput, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (self.level().isClientSide
                || !(self instanceof Player)
                || !self.isSprinting()
                || !DifficultyManager.isActive(Difficulty.TOXIC_WATER)
                || !mystrix$isTouchingWater(self)) {
            return;
        }

        Vec3 velocity = self.getDeltaMovement();
        self.setDeltaMovement(
                velocity.x * MYSTRIX_SPRINT_NORMALIZER,
                velocity.y,
                velocity.z * MYSTRIX_SPRINT_NORMALIZER
        );
    }

    private static boolean mystrix$isTouchingWater(LivingEntity entity) {
        if (WaterHazardProtection.isProtectedFromWaterHazards(entity)) return false;
        if (entity.isInWater() || entity.isInWaterOrBubble() || entity.isUnderWater()) return true;

        BlockPos feet = entity.blockPosition();
        BlockPos body = BlockPos.containing(entity.getX(), entity.getY() + entity.getBbHeight() * 0.5D, entity.getZ());
        BlockPos eyes = BlockPos.containing(entity.getX(), entity.getEyeY(), entity.getZ());
        return entity.level().getFluidState(feet).is(FluidTags.WATER)
                || entity.level().getFluidState(body).is(FluidTags.WATER)
                || entity.level().getFluidState(eyes).is(FluidTags.WATER);
    }
}
