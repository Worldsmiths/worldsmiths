package io.github.worldsmiths.core;

/**
 * One filled-rect draw command produced by walking a {@link Scene}. Plain floats only — no
 * libGDX draw types. Optional {@link #textureKey} selects a textured quad when non-null.
 */
public final class RectDraw {

    public final float x;
    public final float y;
    public final float width;
    public final float height;
    public final float r;
    public final float g;
    public final float b;
    public final float a;
    /** Non-blank sprite texture key, or null for a colored rect. */
    public final String textureKey;
    /** Rotation in degrees about {@link #originX}/{@link #originY}. */
    public final float rotation;
    /** Pivot X in pixels from dest bottom-left. */
    public final float originX;
    /** Pivot Y in pixels from dest bottom-left. */
    public final float originY;
    /** Draw layer; higher draws after lower. */
    public final int layer;

    /** Colored-rect command with no texture key (compatible with existing callers). */
    public RectDraw(
            float x, float y, float width, float height, float r, float g, float b, float a) {
        this(x, y, width, height, r, g, b, a, null);
    }

    public RectDraw(
            float x,
            float y,
            float width,
            float height,
            float r,
            float g,
            float b,
            float a,
            String textureKey) {
        this(x, y, width, height, r, g, b, a, textureKey, 0f, 0f, 0f, 0);
    }

    public RectDraw(
            float x,
            float y,
            float width,
            float height,
            float r,
            float g,
            float b,
            float a,
            String textureKey,
            float rotation,
            float originX,
            float originY,
            int layer) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.r = r;
        this.g = g;
        this.b = b;
        this.a = a;
        this.textureKey = textureKey;
        this.rotation = rotation;
        this.originX = originX;
        this.originY = originY;
        this.layer = layer;
    }
}
