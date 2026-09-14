package com.cambiosdedificutltadmystrix.mixin;

import com.cambiosdedificutltadmystrix.difficulty.InfectionEventManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Detecta el instante real en que termina el uso/comida del item.
 * HEAD es intencional: getUseItem() todavía contiene la manzana que vanilla va a consumir.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityInfectionEventConsumeMixin {
    @Inject(method = "completeUsingItem", at = @At("HEAD"))
    private void mystrix$cureInfectionEventAfterEating(CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!(self instanceof ServerPlayer player)) return;

        ItemStack consumed = player.getUseItem();
        InfectionEventManager.tryCureWithConsumedItem(player, consumed);
    }
}
