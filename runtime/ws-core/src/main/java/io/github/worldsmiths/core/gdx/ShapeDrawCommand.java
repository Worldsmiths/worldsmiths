package io.github.worldsmiths.core.gdx;

/**
 * One filled-rect or textured-quad draw mapped from a core {@link
 * io.github.worldsmiths.core.RectDraw} for ShapeRenderer / SpriteBatch / recording. Package-visible
 * so {@code SceneShapeRendererTest} / {@link GdxEngineHostTest} can assert adapter output without
 * starting a display.
 */
final class ShapeDrawCommand {

    final float x;
    final float y;
    final float width;
    final float height;
    final float r;
    final float g;
    final float b;
    final float a;
    /** Non-blank texture key, or null for a colored rect. */
    final String textureKey;
    final float rotation;
    final float originX;
    final float originY;
    final int layer;

    ShapeDrawCommand(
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

    ShapeDrawCommand(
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
