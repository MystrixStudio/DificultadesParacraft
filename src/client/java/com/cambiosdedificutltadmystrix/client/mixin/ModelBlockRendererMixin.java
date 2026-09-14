package com.cambiosdedificutltadmystrix.client.mixin;

import com.cambiosdedificutltadmystrix.client.ClientDifficultyState;
import com.cambiosdedificutltadmystrix.client.render.PurpleVertexConsumer;
import com.cambiosdedificutltadmystrix.difficulty.Difficulty;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.block.ModelBlockRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelBlockRenderer.class)
public abstract class ModelBlockRendererMixin {
    @Unique
    private static final ThreadLocal<Boolean> MYSTRIX_RENDERING_INFERNAL_FIRE = ThreadLocal.withInitial(() -> false);

    @Inject(method = "tesselateBlock", at = @At("HEAD"), order = 900)
    private void mystrix$detectFire(
            BlockAndTintGetter level,
            BakedModel model,
            BlockState state,
            BlockPos pos,
            PoseStack poseStack,
            VertexConsumer consumer,
            boolean checkSides,
            RandomSource random,
            long seed,
            int overlay,
            CallbackInfo ci
    ) {
        MYSTRIX_RENDERING_INFERNAL_FIRE.set((ClientDifficultyState.isActive(Difficulty.INFERNAL_FIRE)
                || ClientDifficultyState.isActive(Difficulty.ETERNAL_FIRE))
                && (state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE)));
    }

    @ModifyVariable(method = "tesselateBlock", at = @At("HEAD"), argsOnly = true, index = 6)
    private VertexConsumer mystrix$purpleWorldFire(VertexConsumer consumer) {
        return MYSTRIX_RENDERING_INFERNAL_FIRE.get() ? new PurpleVertexConsumer(consumer, PurpleVertexConsumer.Mode.FIRE) : consumer;
    }

    @Inject(method = "tesselateBlock", at = @At("TAIL"))
    private void mystrix$finishFire(
            BlockAndTintGetter level,
            BakedModel model,
            BlockState state,
            BlockPos pos,
            PoseStack poseStack,
            VertexConsumer consumer,
            boolean checkSides,
            RandomSource random,
            long seed,
            int overlay,
            CallbackInfo ci
    ) {
        MYSTRIX_RENDERING_INFERNAL_FIRE.remove();
    }
}
