package com.cambiosdedificutltadmystrix.client.render;

import com.cambiosdedificutltadmystrix.CambiosDificultadMystrix;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.resources.ResourceLocation;

import java.util.function.Function;

/**
 * Resolves the vanilla fire/lava sprites and their purple equivalents in the
 * block atlas. The immutable snapshots are safe to read from chunk-builder
 * threads after refresh has run on the client thread.
 */
public final class PurpleRenderSpriteCache {
    private static final ResourceLocation FIRE_0 = ResourceLocation.withDefaultNamespace("block/fire_0");
    private static final ResourceLocation FIRE_1 = ResourceLocation.withDefaultNamespace("block/fire_1");
    private static final ResourceLocation SOUL_FIRE_0 = ResourceLocation.withDefaultNamespace("block/soul_fire_0");
    private static final ResourceLocation SOUL_FIRE_1 = ResourceLocation.withDefaultNamespace("block/soul_fire_1");
    private static final ResourceLocation LAVA_STILL = ResourceLocation.withDefaultNamespace("block/lava_still");
    private static final ResourceLocation LAVA_FLOW = ResourceLocation.withDefaultNamespace("block/lava_flow");

    private static final ResourceLocation PURPLE_FIRE_0 = CambiosDificultadMystrix.id("block/purple_fire_0");
    private static final ResourceLocation PURPLE_FIRE_1 = CambiosDificultadMystrix.id("block/purple_fire_1");
    private static final ResourceLocation PURPLE_LAVA_STILL = CambiosDificultadMystrix.id("block/purple_lava_still");
    private static final ResourceLocation PURPLE_LAVA_FLOW = CambiosDificultadMystrix.id("block/purple_lava_flow");

    private static final UvMapping[] EMPTY = new UvMapping[0];
    private static volatile UvMapping[] fireMappings = EMPTY;
    private static volatile UvMapping[] lavaMappings = EMPTY;
    private static volatile TextureAtlasSprite[] purpleLavaSprites = new TextureAtlasSprite[0];

    private PurpleRenderSpriteCache() {
    }

    /** Re-resolve atlas UVs after a world/resource visual refresh. */
    public static void refresh() {
        Minecraft minecraft = Minecraft.getInstance();
        Function<ResourceLocation, TextureAtlasSprite> atlas = minecraft.getTextureAtlas(TextureAtlas.LOCATION_BLOCKS);
        if (atlas == null) {
            fireMappings = EMPTY;
            lavaMappings = EMPTY;
            purpleLavaSprites = new TextureAtlasSprite[0];
            return;
        }

        fireMappings = new UvMapping[] {
                UvMapping.of(atlas.apply(FIRE_0), atlas.apply(PURPLE_FIRE_0)),
                UvMapping.of(atlas.apply(FIRE_1), atlas.apply(PURPLE_FIRE_1)),
                UvMapping.of(atlas.apply(SOUL_FIRE_0), atlas.apply(PURPLE_FIRE_0)),
                UvMapping.of(atlas.apply(SOUL_FIRE_1), atlas.apply(PURPLE_FIRE_1))
        };
        TextureAtlasSprite purpleStill = atlas.apply(PURPLE_LAVA_STILL);
        TextureAtlasSprite purpleFlow = atlas.apply(PURPLE_LAVA_FLOW);
        purpleLavaSprites = new TextureAtlasSprite[] {purpleStill, purpleFlow};
        lavaMappings = new UvMapping[] {
                UvMapping.of(atlas.apply(LAVA_STILL), purpleStill),
                UvMapping.of(atlas.apply(LAVA_FLOW), purpleFlow)
        };
    }

    public static UvMapping[] mappings(PurpleVertexConsumer.Mode mode) {
        UvMapping[] mappings = mode == PurpleVertexConsumer.Mode.FIRE ? fireMappings : lavaMappings;
        if (mappings.length == 0) {
            // Fallback for the first frame after resource loading. In normal play
            // ClientDifficultyState refreshes this before chunks are rebuilt.
            refresh();
            mappings = mode == PurpleVertexConsumer.Mode.FIRE ? fireMappings : lavaMappings;
        }
        return mappings;
    }

    /**
     * Dedicated purple lava sprites for LiquidBlockRenderer. Returning the actual
     * sprites is more reliable than trying to rewrite UVs after vanilla already
     * selected its lava atlas entries.
     */
    public static TextureAtlasSprite[] lavaSprites() {
        TextureAtlasSprite[] sprites = purpleLavaSprites;
        if (sprites.length != 2) {
            refresh();
            sprites = purpleLavaSprites;
        }
        return sprites;
    }

    public record UvMapping(
            float sourceU0,
            float sourceU1,
            float sourceV0,
            float sourceV1,
            float targetU0,
            float targetU1,
            float targetV0,
            float targetV1
    ) {
        private static UvMapping of(TextureAtlasSprite source, TextureAtlasSprite target) {
            return new UvMapping(
                    source.getU0(), source.getU1(), source.getV0(), source.getV1(),
                    target.getU0(), target.getU1(), target.getV0(), target.getV1()
            );
        }

        public boolean contains(float u, float v) {
            // Baked models/liquid rendering can use tiny interpolation insets.
            // The epsilon handles floating point noise without touching adjacent sprites.
            final float epsilon = 1.0e-6F;
            return u >= sourceU0 - epsilon && u <= sourceU1 + epsilon
                    && v >= sourceV0 - epsilon && v <= sourceV1 + epsilon;
        }

        public float remapU(float u) {
            float width = sourceU1 - sourceU0;
            if (Math.abs(width) < 1.0e-8F) return targetU0;
            float t = clamp01((u - sourceU0) / width);
            return targetU0 + (targetU1 - targetU0) * t;
        }

        public float remapV(float v) {
            float height = sourceV1 - sourceV0;
            if (Math.abs(height) < 1.0e-8F) return targetV0;
            float t = clamp01((v - sourceV0) / height);
            return targetV0 + (targetV1 - targetV0) * t;
        }

        private static float clamp01(float value) {
            return Math.max(0.0F, Math.min(1.0F, value));
        }
    }
}
