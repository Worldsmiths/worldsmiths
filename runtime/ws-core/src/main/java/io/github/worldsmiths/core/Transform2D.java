package io.github.worldsmiths.core;

/**
 * Built-in 2D transform component: position, rotation, and scale in scene units.
 * {@link #rotation} is degrees, matching {@link Transform3D} euler units. Retained 2D
 * draws this rotation and {@link #scaleX}/{@link #scaleY}.
 */
@WsComponent
public final class Transform2D {

    public float x;
    public float y;
    /** Rotation in degrees. */
    public float rotation;
    public float scaleX = 1f;
    public float scaleY = 1f;

    public Transform2D() {}

    public Transform2D(float x, float y) {
        this.x = x;
        this.y = y;
    }
}
