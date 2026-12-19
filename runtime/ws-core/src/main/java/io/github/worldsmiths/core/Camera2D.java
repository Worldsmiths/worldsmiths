package io.github.worldsmiths.core;

/**
 * Built-in 2D camera component. Pose lives on a sibling {@link Transform2D} and is the view
 * center in cells. {@link #zoom} defaults to 1 (one cell = 32 logical pixels). {@link #current}
 * defaults false; {@link #visible} defaults true. The first current visible camera in walk /
 * insert order wins.
 */
@WsComponent
public final class Camera2D {

    /** Magnification. {@code 1} keeps one cell at 32 logical pixels; values {@code <= 0} count as 1. */
    public float zoom = 1f;

    /** When true, this camera is a candidate to become the world 2D camera. Default false. */
    public boolean current;

    /** Hidden cameras do not win. Default true. */
    public boolean visible = true;

    public Camera2D() {}
}
