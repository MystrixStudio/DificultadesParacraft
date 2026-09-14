package com.cambiosdedificutltadmystrix.mixin;

import com.cambiosdedificutltadmystrix.difficulty.Difficulty;
import com.cambiosdedificutltadmystrix.difficulty.DifficultyManager;
import com.cambiosdedificutltadmystrix.difficulty.EternalFireExtinguishContext;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Implements Fuego eterno on the authoritative server.
 *
 * Vanilla clears the complete fire timer when an entity touches water/a bubble column.
 * Restoring the timer only at baseTick TAIL is too late for some of vanilla's fire-state
 * bookkeeping. Instead we block that water-driven clear and explicitly advance the normal
 * timer by one tick, so water or rain can no longer extinguish the entity instantly while the fire
 * still expires naturally when its original duration reaches zero.
 */
@Mixin(Entity.class)
public abstract class EntityEternalFireMixin {
    @Unique
    private int mystrix$eternalFireTicksAtTickStart = -1;

    @Inject(method = "baseTick", at = @At("HEAD"))
    private void mystrix$captureEternalFireTimer(CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (!self.level().isClientSide
                && DifficultyManager.isActive(Difficulty.ETERNAL_FIRE)
                && self.isInWaterRainOrBubble()
                && self.getRemainingFireTicks() > 0) {
            mystrix$eternalFireTicksAtTickStart = self.getRemainingFireTicks();
        } else {
            mystrix$eternalFireTicksAtTickStart = -1;
        }
    }

    /**
     * Prevent only the water/rain/bubble-column extinguish path while Fuego eterno is active.
     * clearFire calls outside water continue to work normally. Water cauldrons and splash
     * water potions explicitly bypass this guard through EternalFireExtinguishContext.
     */
    @Inject(method = "clearFire", at = @At("HEAD"), cancellable = true)
    private void mystrix$preventWaterExtinguish(CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        if (!self.level().isClientSide
                && DifficultyManager.isActive(Difficulty.ETERNAL_FIRE)
                && self.isInWaterRainOrBubble()
                && self.getRemainingFireTicks() > 0
                && !EternalFireExtinguishContext.isIntentionalExtinguish()) {
            ci.cancel();
        }
    }

    @Inject(method = "baseTick", at = @At("TAIL"))
    private void mystrix$advanceEternalFireTimerNaturally(CallbackInfo ci) {
        if (mystrix$eternalFireTicksAtTickStart <= 0) return;

        Entity self = (Entity) (Object) this;
        int start = mystrix$eternalFireTicksAtTickStart;
        mystrix$eternalFireTicksAtTickStart = -1;

        if (self.level().isClientSide
                || !DifficultyManager.isActive(Difficulty.ETERNAL_FIRE)
                || !self.isInWaterRainOrBubble()) {
            return;
        }

        // Exactly one tick of natural burn duration is consumed while submerged.
        // Math.min prevents us from ever increasing a timer another mod already shortened.
        int expected = Math.max(0, start - (self.fireImmune() ? 4 : 1));
        if (self.getRemainingFireTicks() > expected) {
            self.setRemainingFireTicks(expected);
        }
    }
}
