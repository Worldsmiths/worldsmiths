package io.github.worldsmiths.core;

import io.github.worldsmiths.core.ui.Insets;

/**
 * Portable graphics meta: logical client size and a best-effort window title. {@link #setTitle(String)}
 * may be ignored on platforms without a window title (e.g. Android).
 *
 * <p>{@link #getWidth()}, {@link #getHeight()}, and {@link #safeInsets()} share one logical-pixel
 * space. Physical backbuffer size is not this facade. LibGDX {@code Graphics.getBackBufferWidth()} /
 * {@code getBackBufferHeight()} report it, and {@code HdpiUtils} converts a logical clip into those
 * pixels when the backbuffer scale is not 1.
 */
public interface Graphics {

    /** Logical client width in the same pixels as {@link #safeInsets()}. */
    int getWidth();

    /** Logical client height in the same pixels as {@link #safeInsets()}. */
    int getHeight();

    /**
     * Best-effort window title update. Desktop/web may apply it; mobile may ignore. Never throws for
     * an unsupported platform.
     */
    void setTitle(String title);

    /**
     * Safe-area insets in the same logical pixels as {@link #getWidth()} and {@link #getHeight()}.
     * Always non-null. Leave them unscaled by backbuffer size or {@link #density()}. Desktop and web
     * are {@link Insets#ZERO}; Android may be non-zero when the host reports cutout clearance. Does
     * not invent heuristic padding.
     */
    Insets safeInsets();

    /**
     * Logical pixel density relative to mdpi ({@code 1} = 160 dpi). Orthogonal to {@link
     * #safeInsets()}.
     */
    float density();
}
