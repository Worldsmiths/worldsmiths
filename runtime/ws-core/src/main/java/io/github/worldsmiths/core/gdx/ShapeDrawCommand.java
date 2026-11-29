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
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.r = r;
        this.g = g;
        this.b = b;
        this.a = a;
        this.textureKey = textureKey;
    }
}
