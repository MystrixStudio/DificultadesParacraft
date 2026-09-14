package com.cambiosdedificutltadmystrix.mixin;

import com.cambiosdedificutltadmystrix.difficulty.DifficultyManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.portal.DimensionTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;

/** Blocks every normal ServerPlayer entry route into the Nether at runtime. */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerNetherAccessMixin {
    @Unique
    private long mystrix$lastNetherDeniedMessageTick = Long.MIN_VALUE;

    @Inject(method = "changeDimension", at = @At("HEAD"), cancellable = true)
    private void mystrix$blockPlayerDimensionChange(
            DimensionTransition transition, CallbackInfoReturnable<Entity> cir
    ) {
        if (!mystrix$isBlockedNether(transition.newLevel())) return;
        ServerPlayer self = (ServerPlayer) (Object) this;
        self.setPortalCooldown();
        mystrix$denyMessage(self);
        cir.setReturnValue(null);
    }

    @Inject(
            method = "teleportTo(Lnet/minecraft/server/level/ServerLevel;DDDLjava/util/Set;FF)Z",
            at = @At("HEAD"),
            cancellable = true
    )
    private void mystrix$blockPlayerTeleportIntoNether(
            ServerLevel target, double x, double y, double z, Set<RelativeMovement> relativeMovement,
            float yRot, float xRot, CallbackInfoReturnable<Boolean> cir
    ) {
        if (!mystrix$isBlockedNether(target)) return;
        ServerPlayer self = (ServerPlayer) (Object) this;
        mystrix$denyMessage(self);
        cir.setReturnValue(false);
    }

    @Inject(
            method = "teleportTo(Lnet/minecraft/server/level/ServerLevel;DDDFF)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void mystrix$blockSimplePlayerTeleportIntoNether(
            ServerLevel target, double x, double y, double z, float yRot, float xRot, CallbackInfo ci
    ) {
        if (!mystrix$isBlockedNether(target)) return;
        ServerPlayer self = (ServerPlayer) (Object) this;
        mystrix$denyMessage(self);
        ci.cancel();
    }

    @Unique
    private static boolean mystrix$isBlockedNether(ServerLevel target) {
        return !DifficultyManager.isNetherEnabled() && target.dimension() == Level.NETHER;
    }

    @Unique
    private void mystrix$denyMessage(ServerPlayer self) {
        long now = self.serverLevel().getGameTime();
        if (now - mystrix$lastNetherDeniedMessageTick < 20L) return;
        mystrix$lastNetherDeniedMessageTick = now;
        self.sendSystemMessage(Component.literal("§c[Mystrix] El Nether está deshabilitado."), true);
    }
}
