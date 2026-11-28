package io.github.worldsmiths.core.viewport;

/**
 * Author-selected present / logical scale policy. Default (unset) is raw 1:1 — window equals
 * logical and render with a full-window present rect. Modes are opt-in via {@link
 * Viewport#setScaleMode}.
 */
public enum ScaleMode {
    /** Non-uniform scale into the full window. */
    STRETCH,
    /** Uniform scale; letterbox/pillarbox gutters outside {@link PresentRect}. */
    FIT,
    /** Uniform scale covering the window; crops overflowing design edges. */
    FILL,
    /** Uniform scale; grows logical/world size to match window aspect (no crop). */
    EXTEND
}
