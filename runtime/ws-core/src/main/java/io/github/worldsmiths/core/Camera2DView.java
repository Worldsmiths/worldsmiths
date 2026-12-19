package io.github.worldsmiths.core;

/**
 * GDX-free snapshot of the resolved 2D world camera. {@link #x}/{@link #y} are the composed
 * view-center pose in cells. No current camera → identity ({@link #active} false, zoom 1).
 */
public final class Camera2DView {

    /** Identity snapshot used when no current visible camera is resolved. */
    public static final Camera2DView IDENTITY = new Camera2DView(0f, 0f, 1f, false);

    /** View-center X in cells. */
    public final float x;

    /** View-center Y in cells. */
    public final float y;

    /** Magnification after the {@code <= 0 → 1} rule. */
    public final float zoom;

    /** True when a current visible camera won. */
    public final boolean active;

    public Camera2DView(float x, float y, float zoom, boolean active) {
        this.x = x;
        this.y = y;
        this.zoom = zoom;
        this.active = active;
    }
}
