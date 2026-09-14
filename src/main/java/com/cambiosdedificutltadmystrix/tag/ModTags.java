package com.cambiosdedificutltadmystrix.tag;

import com.cambiosdedificutltadmystrix.CambiosDificultadMystrix;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

public final class ModTags {
    public static final TagKey<Block> RADIATION_GROWTH = TagKey.create(
            Registries.BLOCK,
            CambiosDificultadMystrix.id("radiation_growth")
    );

    private ModTags() {
    }
}
