package io.github.worldsmiths.core;

/**
 * Built-in 3D camera component. Pose lives on a sibling {@link Transform3D}. Perspective this
 * increment. {@link #fov} / {@link #near} / {@link #far} default to the bag {@link WorldSeats}
 * seat ({@code 55}, {@code 0.1}, {@code 100}). {@link #current} defaults false; {@link #visible}
 * defaults true. The first current visible camera in walk / insert order wins.
 */
@WsComponent
public final class Camera3D {

    /** When true, this camera is a candidate to become the world 3D camera. Default false. */
    public boolean current;

    /** Hidden cameras do not win. Default true. */
    public boolean visible = true;

    /** Vertical field of view in degrees. Default {@link WorldSeats#DEFAULT_FOV_Y}. */
    public float fov = WorldSeats.DEFAULT_FOV_Y;

    /** Near clip plane. Default {@link WorldSeats#DEFAULT_NEAR}. */
    public float near = WorldSeats.DEFAULT_NEAR;

    /** Far clip plane. Default {@link WorldSeats#DEFAULT_FAR}. */
    public float far = WorldSeats.DEFAULT_FAR;

    public Camera3D() {}
}
