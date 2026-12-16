package io.github.worldsmiths.core;

import io.github.worldsmiths.core.ui.Insets;

/**
 * Portable graphics meta: framebuffer size and a best-effort window title. {@link #setTitle(String)}
 * may be ignored on platforms without a window title (e.g. Android).
 */
public interface Graphics {

    /** Backbuffer / window width in pixels. */
    int getWidth();

    /** Backbuffer / window height in pixels. */
    int getHeight();

    /**
     * Best-effort window title update. Desktop/web may apply it; mobile may ignore. Never throws for
     * an unsupported platform.
     */
    void setTitle(String title);

    /**
     * Safe-area insets in logical pixels. Always non-null. Desktop and web are {@link Insets#ZERO};
     * Android may be non-zero when the host reports cutout clearance. Does not invent heuristic
     * padding.
     */
    Insets safeInsets();

    /**
     * Logical pixel density relative to mdpi ({@code 1} = 160 dpi). Orthogonal to {@link
     * #safeInsets()}.
     */
    float density();
}
