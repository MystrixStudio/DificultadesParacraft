package com.cambiosdedificutltadmystrix.mixin;

import com.cambiosdedificutltadmystrix.difficulty.Difficulty;
import com.cambiosdedificutltadmystrix.difficulty.DifficultyManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
public abstract class LivingEntityTotemMixin {
    @Inject(method = "checkTotemDeathProtection", at = @At("HEAD"), cancellable = true)
    private void mystrix$applyTotemChance(DamageSource source, CallbackInfoReturnable<Boolean> cir) {
        LivingEntity self = (LivingEntity) (Object) this;
        if (!(self instanceof ServerPlayer) || !DifficultyManager.isActive(Difficulty.TOTEM_50)) return;

        // Vanilla cannot save these deaths with a totem; do not roll a meaningless 50% chance.
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;

        boolean hasTotem = self.getMainHandItem().is(Items.TOTEM_OF_UNDYING)
                || self.getOffhandItem().is(Items.TOTEM_OF_UNDYING);
        if (!hasTotem) return;

        // Failed 50%: stop before vanilla consumes the totem.
        if (self.getRandom().nextFloat() >= 0.5F) {
            cir.setReturnValue(false);
        }
    }
}
