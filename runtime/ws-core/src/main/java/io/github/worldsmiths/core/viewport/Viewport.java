package io.github.worldsmiths.core.viewport;

/**
 * Bag-owned viewport / scale-mode facade. Authors configure mode and optional fixed resolutions;
 * hosts call {@link #onWindowResize} with logical window size. Game sources stay GDX-free.
 */
public interface Viewport {

    /**
     * Selects a scale mode. {@code null} is rejected (fail-closed). Default before any call is raw
     * 1:1 (no mode).
     */
    void setScaleMode(ScaleMode mode);

    /** Current mode, or {@code null} when still on raw 1:1 default. */
    ScaleMode scaleMode();

    /**
     * Optional fixed logical / world design size used as the aspect source for FIT/FILL/STRETCH and
     * the base size for EXTEND. Both dimensions must be positive.
     */
    void setLogicalResolution(int width, int height);

    /** Clears a previously set logical resolution. */
    void clearLogicalResolution();

    /**
     * Optional fixed render-target size for world/post FBOs. Both dimensions must be positive.
     * When unset, render size follows the display-matched window (Fake) / back-buffer policy.
     */
    void setRenderResolution(int width, int height);

    /** Clears a previously set render resolution. */
    void clearRenderResolution();

    /** True when a fixed render resolution from {@link #setRenderResolution} is in effect. */
    boolean hasFixedRenderResolution();

    /**
     * Applies the active policy to a new logical window size. Non-positive width or height is
     * ignored (prior sizes unchanged).
     */
    void onWindowResize(int width, int height);

    /** Logical / world width after the last applied resize (grown under {@link ScaleMode#EXTEND}). */
    int logicalWidth();

    int logicalHeight();

    /** Render-target width after the last applied resize. */
    int renderWidth();

    int renderHeight();

    /** Present / content destination rect in logical window coordinates. */
    PresentRect presentRect();

    /**
     * Maps a window pointer into content (logical) space using the present rect. Returns {@code
     * false} when the point lies outside the present rect (letterbox gutter → miss). Under {@link
     * ScaleMode#FILL}, maps onto the visible crop of logical space. On hit, writes content X/Y
     * into {@code outXy[0]} / {@code outXy[1]}.
     */
    boolean windowToContent(float windowX, float windowY, float[] outXy);

    /**
     * Inverse of {@link #windowToContent}. Returns {@code false} when the content point is outside
     * the visible region (e.g. FILL crop). On hit, writes window X/Y into {@code outXy[0]} / {@code
     * outXy[1]}.
     */
    boolean contentToWindow(float contentX, float contentY, float[] outXy);

    /**
     * Maps a window pointer into 2D world pixels: window → content → Y-flip → camera. Returns
     * {@code false} on letterbox miss. Writes world X/Y (origin bottom-left, Y-up) into {@code
     * outXy[0]} / {@code outXy[1]}. D3 {@code getPickRay} stays Input-space and unflipped.
     */
    boolean windowToWorld2D(float windowX, float windowY, float[] outXy);
}
