package com.cambiosdedificutltadmystrix.mixin;

import com.cambiosdedificutltadmystrix.difficulty.EternalFireExtinguishContext;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A real water cauldron is an intentional counter to Fuego eterno.
 * We wrap vanilla's own entityInside logic instead of reimplementing the cauldron
 * height/contact checks, so water level consumption and vanilla sounds stay intact.
 */
@Mixin(LayeredCauldronBlock.class)
public abstract class WaterCauldronEternalFireMixin {
    @Inject(method = "entityInside", at = @At("HEAD"))
    private void mystrix$beginWaterCauldronExtinguish(
            BlockState state, Level level, BlockPos pos, Entity entity, CallbackInfo ci
    ) {
        if (state.is(Blocks.WATER_CAULDRON)) {
            EternalFireExtinguishContext.beginIntentionalExtinguish();
        }
    }

    @Inject(method = "entityInside", at = @At("RETURN"))
    private void mystrix$endWaterCauldronExtinguish(
            BlockState state, Level level, BlockPos pos, Entity entity, CallbackInfo ci
    ) {
        if (state.is(Blocks.WATER_CAULDRON)) {
            EternalFireExtinguishContext.endIntentionalExtinguish();
        }
    }
}
