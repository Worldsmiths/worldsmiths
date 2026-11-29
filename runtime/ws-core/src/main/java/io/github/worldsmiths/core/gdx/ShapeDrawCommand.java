package io.github.worldsmiths.core.gdx;

/**
 * One filled-rect or textured-quad draw mapped from a core {@link
 * io.github.worldsmiths.core.RectDraw} for ShapeRenderer / SpriteBatch / recording. Public so
 * backend listener tests (until T3) and {@code SceneShapeRendererTest} can assert adapter output
 * without starting a display.
 */
public final class ShapeDrawCommand {

    public final float x;
    public final float y;
    public final float width;
    public final float height;
    public final float r;
    public final float g;
    public final float b;
    public final float a;
    /** Non-blank texture key, or null for a colored rect. */
    public final String textureKey;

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
