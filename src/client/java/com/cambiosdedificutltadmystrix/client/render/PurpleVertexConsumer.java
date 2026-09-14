package com.cambiosdedificutltadmystrix.client.render;

import com.mojang.blaze3d.vertex.VertexConsumer;

/**
 * Rewrites atlas UVs from vanilla fire/lava sprites to the mod's genuinely
 * purple sprites. This is intentionally not just an RGB vertex tint: vanilla
 * fire/lava textures contain almost no blue, so multiplicative tinting cannot
 * produce a reliable purple result.
 */
public final class PurpleVertexConsumer implements VertexConsumer {
    public enum Mode {
        FIRE,
        LAVA
    }

    private final VertexConsumer delegate;
    private final PurpleRenderSpriteCache.UvMapping[] mappings;

    public PurpleVertexConsumer(VertexConsumer delegate, Mode mode) {
        this.delegate = delegate;
        this.mappings = PurpleRenderSpriteCache.mappings(mode);
    }

    /** Compatibility constructor for existing fire call sites. */
    public PurpleVertexConsumer(VertexConsumer delegate) {
        this(delegate, Mode.FIRE);
    }

    @Override
    public VertexConsumer addVertex(float x, float y, float z) {
        delegate.addVertex(x, y, z);
        return this;
    }

    @Override
    public VertexConsumer setColor(int red, int green, int blue, int alpha) {
        // Keep vanilla AO/light/shading. Hue now lives in the sampled purple texture.
        delegate.setColor(red, green, blue, alpha);
        return this;
    }

    @Override
    public VertexConsumer setUv(float u, float v) {
        for (PurpleRenderSpriteCache.UvMapping mapping : mappings) {
            if (mapping.contains(u, v)) {
                delegate.setUv(mapping.remapU(u), mapping.remapV(v));
                return this;
            }
        }
        delegate.setUv(u, v);
        return this;
    }

    @Override
    public VertexConsumer setUv1(int u, int v) {
        delegate.setUv1(u, v);
        return this;
    }

    @Override
    public VertexConsumer setUv2(int u, int v) {
        delegate.setUv2(u, v);
        return this;
    }

    @Override
    public VertexConsumer setNormal(float x, float y, float z) {
        delegate.setNormal(x, y, z);
        return this;
    }
}
