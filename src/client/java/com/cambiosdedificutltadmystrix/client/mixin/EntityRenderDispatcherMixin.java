package com.cambiosdedificutltadmystrix.client.mixin;

import com.cambiosdedificutltadmystrix.client.ClientDifficultyState;
import com.cambiosdedificutltadmystrix.client.render.PurpleVertexConsumer;
import com.cambiosdedificutltadmystrix.difficulty.Difficulty;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {
    @ModifyVariable(method = "fireVertex", at = @At("HEAD"), argsOnly = true, index = 1)
    private static VertexConsumer mystrix$purpleEntityFire(VertexConsumer consumer) {
        if (!ClientDifficultyState.isActive(Difficulty.INFERNAL_FIRE)
                && !ClientDifficultyState.isActive(Difficulty.ETERNAL_FIRE)) return consumer;
        return new PurpleVertexConsumer(consumer, PurpleVertexConsumer.Mode.FIRE);
    }
}
