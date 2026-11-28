package io.github.worldsmiths.core.viewport;

import io.github.worldsmiths.core.EngineException;

/**
 * Production {@link Viewport} backed by {@link ViewportCalculator}. No command recording — GDX bags
 * wire this; tests use {@link FakeViewport}.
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
        if (outXy == null || outXy.length < 2) {
            throw new IllegalArgumentException("outXy must hold at least 2 floats");
        }
        if (presentRect.width <= 0 || presentRect.height <= 0) {
            return false;
        }
        if (!presentRect.contains(windowX, windowY)) {
            return false;
        }
        float u = (windowX - presentRect.x) / (float) presentRect.width;
        float v = (windowY - presentRect.y) / (float) presentRect.height;
        outXy[0] = u * logicalWidth;
        outXy[1] = v * logicalHeight;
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
