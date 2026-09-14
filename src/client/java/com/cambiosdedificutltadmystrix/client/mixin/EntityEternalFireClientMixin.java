package com.cambiosdedificutltadmystrix.client.mixin;

import com.cambiosdedificutltadmystrix.client.ClientDifficultyState;
import com.cambiosdedificutltadmystrix.difficulty.Difficulty;
import com.cambiosdedificutltadmystrix.difficulty.EternalFireExtinguishContext;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Client prediction for Fuego eterno. The server remains authoritative; this only prevents
 * the local player/entity flame overlay from disappearing for a frame while standing in water or rain.
 */
@Mixin(Entity.class)
public abstract class EntityEternalFireClientMixin {
    @Unique
    private int mystrix$clientEternalFireTicksAtTickStart = -1;

    @Inject(method = "baseTick", at = @At("HEAD"))
    private void mystrix$captureClientEternalFireTimer(CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (self.level().isClientSide
                && ClientDifficultyState.isActive(Difficulty.ETERNAL_FIRE)
                && self.isInWaterRainOrBubble()
                && self.getRemainingFireTicks() > 0) {
            mystrix$clientEternalFireTicksAtTickStart = self.getRemainingFireTicks();
        } else {
            mystrix$clientEternalFireTicksAtTickStart = -1;
        }
    }

    @Inject(method = "clearFire", at = @At("HEAD"), cancellable = true)
    private void mystrix$preventClientWaterExtinguish(CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (self.level().isClientSide
                && ClientDifficultyState.isActive(Difficulty.ETERNAL_FIRE)
                && self.isInWaterRainOrBubble()
                && self.getRemainingFireTicks() > 0
                && !EternalFireExtinguishContext.isIntentionalExtinguish()) {
            ci.cancel();
        }
    }

    @Inject(method = "baseTick", at = @At("TAIL"))
    private void mystrix$advanceClientEternalFireTimer(CallbackInfo ci) {
        if (mystrix$clientEternalFireTicksAtTickStart <= 0) return;

        Entity self = (Entity) (Object) this;
        int start = mystrix$clientEternalFireTicksAtTickStart;
        mystrix$clientEternalFireTicksAtTickStart = -1;

        if (!self.level().isClientSide
                || !ClientDifficultyState.isActive(Difficulty.ETERNAL_FIRE)
                || !self.isInWaterRainOrBubble()) {
            return;
        }

        int expected = Math.max(0, start - (self.fireImmune() ? 4 : 1));
        if (self.getRemainingFireTicks() > expected) {
            self.setRemainingFireTicks(expected);
        }
    }
}
