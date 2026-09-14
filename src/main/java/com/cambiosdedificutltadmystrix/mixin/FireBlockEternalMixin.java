package com.cambiosdedificutltadmystrix.mixin;

import com.cambiosdedificutltadmystrix.difficulty.Difficulty;
import com.cambiosdedificutltadmystrix.difficulty.DifficultyManager;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FireBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * World-block half of Fuego eterno.
 *
 * We do not cancel FireBlock's normal scheduled tick globally. Instead:
 * 1) exposed rain is kept as a valid extinguish path; and
 * 2) when dry, the AGE value used by vanilla's scheduled tick is normalized to zero so the
 *    fire cannot reach its age-based natural burnout branches.
 *
 * This preserves vanilla fire spreading and block-validity checks. Real water continues to
 * extinguish/replace fire through the normal fluid/block update path.
 */
@Mixin(FireBlock.class)
public abstract class FireBlockEternalMixin {
    @Shadow
    protected abstract boolean isNearRain(Level level, BlockPos pos);

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true, order = 900)
    private void mystrix$rainStillExtinguishes(
            BlockState state,
            ServerLevel level,
            BlockPos pos,
            RandomSource random,
            CallbackInfo ci
    ) {
        if (DifficultyManager.isActive(Difficulty.ETERNAL_FIRE)
                && state.is(Blocks.FIRE)
                && level.isRaining()
                && isNearRain(level, pos)) {
            // Fuego eterno only protects against natural burnout. Rain remains a deliberate,
            // reliable extinguishing mechanic.
            level.removeBlock(pos, false);
            ci.cancel();
        }
    }

    @ModifyVariable(method = "tick", at = @At("HEAD"), argsOnly = true, index = 1)
    private BlockState mystrix$preventNaturalFireAgeBurnout(BlockState state) {
        if (DifficultyManager.isActive(Difficulty.ETERNAL_FIRE) && state.is(Blocks.FIRE)) {
            // AGE=0 keeps the flame out of vanilla's age-based self-extinguish branches without
            // stopping scheduled fire logic or spread attempts.
            return state.setValue(FireBlock.AGE, 0);
        }
        return state;
    }
}
