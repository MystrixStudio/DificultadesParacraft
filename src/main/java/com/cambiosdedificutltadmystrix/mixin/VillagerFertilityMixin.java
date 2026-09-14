package com.cambiosdedificutltadmystrix.mixin;

import com.cambiosdedificutltadmystrix.difficulty.Difficulty;
import com.cambiosdedificutltadmystrix.difficulty.DifficultyManager;
import net.minecraft.world.entity.npc.Villager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Makes adult villagers food-independent for breeding while the difficulty is active.
 * Vanilla still owns partner selection, sleep/activity, bed validation, pathfinding and
 * breeding cooldown because age==0 remains mandatory here.
 */
@Mixin(Villager.class)
public abstract class VillagerFertilityMixin {
    @Inject(method = "canBreed", at = @At("RETURN"), cancellable = true)
    private void mystrix$fertileVillagers(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue()) return;
        if (!DifficultyManager.isActive(Difficulty.FERTILE_VILLAGERS)) return;

        Villager self = (Villager) (Object) this;
        // Bypass only the food requirement. Babies and villagers on the vanilla breeding
        // cooldown keep a non-zero age and therefore remain unable to breed.
        if (self.getAge() == 0) {
            cir.setReturnValue(true);
        }
    }
    @Inject(method = "eatAndDigestFood", at = @At("HEAD"), cancellable = true)
    private void mystrix$skipBreedingFoodConsumption(CallbackInfo ci) {
        if (DifficultyManager.isActive(Difficulty.FERTILE_VILLAGERS)) {
            // In fertile mode food is not a breeding currency. Cancelling this vanilla
            // deduction keeps the internal food counter valid even when it starts at zero.
            ci.cancel();
        }
    }

}
