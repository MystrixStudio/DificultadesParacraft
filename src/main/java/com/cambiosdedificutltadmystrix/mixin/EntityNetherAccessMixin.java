package com.cambiosdedificutltadmystrix.mixin;

import com.cambiosdedificutltadmystrix.difficulty.DifficultyManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;

/** Server-authoritative gate for non-player entities and generic teleport paths. */
@Mixin(Entity.class)
public abstract class EntityNetherAccessMixin {
    @Inject(method = "changeDimension", at = @At("HEAD"), cancellable = true)
    private void mystrix$blockNetherDimensionChange(
            DimensionTransition transition, CallbackInfoReturnable<Entity> cir
    ) {
        if (!DifficultyManager.isNetherEnabled() && transition.newLevel().dimension() == Level.NETHER) {
            ((Entity) (Object) this).setPortalCooldown();
            cir.setReturnValue(null);
        }
    }

    @Inject(
            method = "teleportTo(Lnet/minecraft/server/level/ServerLevel;DDDLjava/util/Set;FF)Z",
            at = @At("HEAD"),
            cancellable = true
    )
    private void mystrix$blockGenericTeleportIntoNether(
            ServerLevel target, double x, double y, double z, Set<RelativeMovement> relativeMovement,
            float yRot, float xRot, CallbackInfoReturnable<Boolean> cir
    ) {
        if (!DifficultyManager.isNetherEnabled() && target.dimension() == Level.NETHER) {
            cir.setReturnValue(false);
        }
    }
}
