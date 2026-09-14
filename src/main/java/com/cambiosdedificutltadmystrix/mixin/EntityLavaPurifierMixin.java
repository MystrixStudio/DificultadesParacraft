package com.cambiosdedificutltadmystrix.mixin;

import com.cambiosdedificutltadmystrix.difficulty.Difficulty;
import com.cambiosdedificutltadmystrix.difficulty.DifficultyManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class EntityLavaPurifierMixin {
    @Inject(method = "lavaHurt", at = @At("HEAD"))
    private void mystrix$purifyFireResistance(CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (self instanceof ServerPlayer player
                && !self.level().isClientSide
                && DifficultyManager.isActive(Difficulty.PURIFYING_LAVA)) {
            player.removeEffect(MobEffects.FIRE_RESISTANCE);
        }
    }
}
