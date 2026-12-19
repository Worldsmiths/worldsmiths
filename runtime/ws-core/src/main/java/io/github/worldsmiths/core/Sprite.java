package io.github.worldsmiths.core;

/**
 * Built-in sprite component. {@code texture} is an asset key; null/blank paints a colored rect.
 * {@link #width}/{@link #height} are cells (0, omitted, or negative = one cell). {@link #originX}/
 * {@link #originY} default to the dest bottom-left. {@link #layer} is a stable draw order key.
 */
@WsComponent
public final class Sprite {

    public String texture;
    public float r = 1f;
    public float g = 1f;
    public float b = 1f;
    public float a = 1f;
    public int layer;
    public boolean visible = true;
    /** Size in cells. {@code 0}, omitted, or negative means one cell. */
    public float width;
    /** Size in cells. {@code 0}, omitted, or negative means one cell. */
    public float height;
    /** Pivot in cells from the dest bottom-left. Default {@code 0} is the bottom-left origin. */
    public float originX;
    /** Pivot in cells from the dest bottom-left. Default {@code 0} is the bottom-left origin. */
    public float originY;

    public Sprite() {}

    public Sprite(String texture) {
        this.texture = texture;
    }

    public Sprite(String texture, int layer) {
        this.texture = texture;
        this.layer = layer;
    }
}
