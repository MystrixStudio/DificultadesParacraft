package com.cambiosdedificutltadmystrix.item;

import com.cambiosdedificutltadmystrix.difficulty.Difficulty;
import com.cambiosdedificutltadmystrix.difficulty.DifficultyManager;
import com.cambiosdedificutltadmystrix.difficulty.ZombificationLogic;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Infection vaccine consumable. */
public class InfectionVaccineItem extends Item {
    public InfectionVaccineItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            if (!DifficultyManager.isActive(Difficulty.ZOMBIFICATION)
                    || !DifficultyManager.playerState(serverPlayer).zombified) {
                return InteractionResultHolder.fail(player.getItemInHand(hand));
            }
        }
        return super.use(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity livingEntity) {
        ItemStack result = super.finishUsingItem(stack, level, livingEntity);
        if (!level.isClientSide && livingEntity instanceof ServerPlayer player) {
            ZombificationLogic.resetWithVaccine(player);
        }
        return result;
    }
}
