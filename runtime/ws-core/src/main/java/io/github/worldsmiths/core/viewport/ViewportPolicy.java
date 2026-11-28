package io.github.worldsmiths.core.viewport;

/**
 * Immutable snapshot of sizes produced by {@link ViewportCalculator} for a window × policy input.
 */
public final class ViewportPolicy {
    public final int logicalWidth;
    public final int logicalHeight;
    public final int renderWidth;
    public final int renderHeight;
    public final PresentRect presentRect;

    public ViewportPolicy(
            int logicalWidth,
            int logicalHeight,
            int renderWidth,
            int renderHeight,
            PresentRect presentRect) {
        this.logicalWidth = logicalWidth;
        this.logicalHeight = logicalHeight;
        this.renderWidth = renderWidth;
        this.renderHeight = renderHeight;
        this.presentRect = presentRect;
    }
}
