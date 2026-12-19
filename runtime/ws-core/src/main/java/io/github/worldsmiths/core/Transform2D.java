package io.github.worldsmiths.core;

/**
 * Built-in 2D transform component: position, rotation, scale, and visibility in scene units.
 * {@link #rotation} is degrees, matching {@link Transform3D} euler units. Retained 2D
 * draws this rotation and {@link #scaleX}/{@link #scaleY}. {@link #visible} defaults
 * true; a hidden transform skips the node and its subtree.
 */
@WsComponent
public final class Transform2D {

    public float x;
    public float y;
    /** Rotation in degrees. */
    public float rotation;
    public float scaleX = 1f;
    public float scaleY = 1f;
    public boolean visible = true;

    public Transform2D() {}

    public Transform2D(float x, float y) {
        this.x = x;
        this.y = y;
    }
}
