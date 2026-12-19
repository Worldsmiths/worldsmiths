package io.github.worldsmiths.core.viewport;

import io.github.worldsmiths.core.Camera2DProjection;
import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.EngineServices;

/**
 * Production {@link Viewport} backed by {@link ViewportCalculator}. Owns configure / apply / remap
 * state. GDX bags wire this; {@link FakeViewport} delegates here and only adds command recording.
 */
public final class DefaultViewport implements Viewport {
    private ScaleMode mode;
    private int fixedLogicalWidth;
    private int fixedLogicalHeight;
    private int fixedRenderWidth;
    private int fixedRenderHeight;

    private int windowWidth;
    private int windowHeight;
    private int logicalWidth;
    private int logicalHeight;
    private int renderWidth;
    private int renderHeight;
    private PresentRect presentRect = new PresentRect(0, 0, 0, 0);
    private EngineServices cameraServices;

    @Override
    public void setScaleMode(ScaleMode mode) {
        if (mode == null) {
            throw new IllegalArgumentException("scale mode must be non-null");
        }
        this.mode = mode;
        reapplyIfSized();
    }

    @Override
    public ScaleMode scaleMode() {
        return mode;
    }

    @Override
    public void setLogicalResolution(int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new EngineException("logical resolution must be positive: " + width + "x" + height);
        }
        this.fixedLogicalWidth = width;
        this.fixedLogicalHeight = height;
        reapplyIfSized();
    }

    @Override
    public void clearLogicalResolution() {
        this.fixedLogicalWidth = 0;
        this.fixedLogicalHeight = 0;
        reapplyIfSized();
    }

    @Override
    public void setRenderResolution(int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new EngineException("render resolution must be positive: " + width + "x" + height);
        }
        this.fixedRenderWidth = width;
        this.fixedRenderHeight = height;
        reapplyIfSized();
    }

    @Override
    public void clearRenderResolution() {
        this.fixedRenderWidth = 0;
        this.fixedRenderHeight = 0;
        reapplyIfSized();
    }

    @Override
    public boolean hasFixedRenderResolution() {
        return fixedRenderWidth > 0 && fixedRenderHeight > 0;
    }

    @Override
    public void onWindowResize(int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        apply(width, height);
    }

    @Override
    public int logicalWidth() {
        return logicalWidth;
    }

    @Override
    public int logicalHeight() {
        return logicalHeight;
    }

    @Override
    public int renderWidth() {
        return renderWidth;
    }

    @Override
    public int renderHeight() {
        return renderHeight;
    }

    @Override
    public PresentRect presentRect() {
        return presentRect;
    }

    @Override
    public boolean windowToContent(float windowX, float windowY, float[] outXy) {
        return ViewportRemap.windowToContent(
                mode, presentRect, logicalWidth, logicalHeight, windowX, windowY, outXy);
    }

    @Override
    public boolean contentToWindow(float contentX, float contentY, float[] outXy) {
        return ViewportRemap.contentToWindow(
                mode, presentRect, logicalWidth, logicalHeight, contentX, contentY, outXy);
    }

    /** Bag wiring so {@link #windowToWorld2D} reads the resolved scene camera. */
    public void bindCameraServices(EngineServices cameraServices) {
        this.cameraServices = cameraServices;
    }

    @Override
    public boolean windowToWorld2D(float windowX, float windowY, float[] outXy) {
        if (!windowToContent(windowX, windowY, outXy)) {
            return false;
        }
        float contentX = outXy[0];
        float contentYUp = logicalHeight - outXy[1];
        Camera2DProjection projection =
                cameraServices == null
                        ? Camera2DProjection.of(null, logicalWidth, logicalHeight)
                        : Camera2DProjection.of(
                                cameraServices.worldCamera2D(), logicalWidth, logicalHeight);
        float zoom =
                projection.width <= 0f || logicalWidth <= 0
                        ? 1f
                        : logicalWidth / projection.width;
        outXy[0] = projection.x + contentX / zoom;
        outXy[1] = projection.y + contentYUp / zoom;
        return true;
    }

    private void reapplyIfSized() {
        if (windowWidth > 0 && windowHeight > 0) {
            apply(windowWidth, windowHeight);
        }
    }

    private void apply(int width, int height) {
        windowWidth = width;
        windowHeight = height;
        ViewportPolicy policy =
                ViewportCalculator.calculate(
                        width,
                        height,
                        mode,
                        fixedLogicalWidth,
                        fixedLogicalHeight,
                        fixedRenderWidth,
                        fixedRenderHeight);
        logicalWidth = policy.logicalWidth;
        logicalHeight = policy.logicalHeight;
        renderWidth = policy.renderWidth;
        renderHeight = policy.renderHeight;
        presentRect = policy.presentRect;
    }
}
