package com.cambiosdedificutltadmystrix.client.mixin;

import com.cambiosdedificutltadmystrix.client.ClientDifficultyState;
import com.cambiosdedificutltadmystrix.client.render.PurpleRenderSpriteCache;
import com.cambiosdedificutltadmystrix.difficulty.Difficulty;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.block.LiquidBlockRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Purple fluid rendering for the active difficulties.
 *
 * Toxic water keeps the normal texture and receives a vertex tint (water is
 * designed for tinting). Lava Mortal directly replaces LiquidBlockRenderer's
 * vanilla lava sprite array with dedicated purple animated atlas sprites.
 */
@Mixin(LiquidBlockRenderer.class)
public abstract class LiquidBlockRendererMixin {
    @Unique
    private static final ThreadLocal<Boolean> MYSTRIX_PURPLE_WATER = ThreadLocal.withInitial(() -> false);

    @Shadow
    @Final
    private TextureAtlasSprite[] lavaIcons;

    @Inject(method = "tesselate", at = @At("HEAD"), order = 900)
    private void mystrix$beginFluidRender(
            BlockAndTintGetter level,
            BlockPos pos,
            VertexConsumer consumer,
            BlockState blockState,
            FluidState fluidState,
            CallbackInfo ci
    ) {
        boolean purpleWater = fluidState.is(FluidTags.WATER)
                && ClientDifficultyState.isActive(Difficulty.TOXIC_WATER);

        MYSTRIX_PURPLE_WATER.set(purpleWater);
    }

    /**
     * Replace vanilla's lava sprite array at the exact point LiquidBlockRenderer
     * selects it. This avoids the previous UV-remapping path, which could leave
     * already-built lava sections using the vanilla orange atlas sprite.
     */
    @Redirect(
            method = "tesselate",
            at = @At(
                    value = "FIELD",
                    target = "Lnet/minecraft/client/renderer/block/LiquidBlockRenderer;lavaIcons:[Lnet/minecraft/client/renderer/texture/TextureAtlasSprite;"
            )
    )
    private TextureAtlasSprite[] mystrix$deadlyLavaSprites(LiquidBlockRenderer instance) {
        if (ClientDifficultyState.isActive(Difficulty.DEADLY_LAVA)) {
            TextureAtlasSprite[] purple = PurpleRenderSpriteCache.lavaSprites();
            if (purple.length == 2) {
                return purple;
            }
        }
        return this.lavaIcons;
    }

    @ModifyVariable(method = "vertex", at = @At("HEAD"), argsOnly = true, index = 5)
    private float mystrix$purpleWaterRed(float value) {
        return MYSTRIX_PURPLE_WATER.get() ? 0.541F : value;
    }

    @ModifyVariable(method = "vertex", at = @At("HEAD"), argsOnly = true, index = 6)
    private float mystrix$purpleWaterGreen(float value) {
        return MYSTRIX_PURPLE_WATER.get() ? 0.169F : value;
    }

    @ModifyVariable(method = "vertex", at = @At("HEAD"), argsOnly = true, index = 7)
    private float mystrix$purpleWaterBlue(float value) {
        return MYSTRIX_PURPLE_WATER.get() ? 0.886F : value;
    }

    @Inject(method = "tesselate", at = @At("TAIL"))
    private void mystrix$endFluidRender(
            BlockAndTintGetter level,
            BlockPos pos,
            VertexConsumer consumer,
            BlockState blockState,
            FluidState fluidState,
            CallbackInfo ci
    ) {
        MYSTRIX_PURPLE_WATER.remove();
    }
}
