package io.github.worldsmiths.core.viewport;

import java.util.function.IntSupplier;

/**
 * Shared content vs display sizes for 2D ortho (retained scene + particle passes). Uses {@link
 * Viewport#logicalWidth()}/{@link Viewport#logicalHeight()} when positive; otherwise the supplied
 * graphics/display fallback. Overlay / display sizes are the graphics window sizes. Not an author
 * Draw2D API.
 */
public final class OrthoSizeHelper {
    private OrthoSizeHelper() {}

    /** WORLD / retained content width: logical when &gt; 0, else graphics fallback. */
    public static IntSupplier logicalWidth(
            final Viewport viewport, final IntSupplier graphicsWidth) {
        return new IntSupplier() {
            @Override
            public int getAsInt() {
                int logical = viewport.logicalWidth();
                if (logical > 0) {
                    return logical;
                }
                return graphicsWidth.getAsInt();
            }
        };
    }

    /** WORLD / retained content height: logical when &gt; 0, else graphics fallback. */
    public static IntSupplier logicalHeight(
            final Viewport viewport, final IntSupplier graphicsHeight) {
        return new IntSupplier() {
            @Override
            public int getAsInt() {
                int logical = viewport.logicalHeight();
                if (logical > 0) {
                    return logical;
                }
                return graphicsHeight.getAsInt();
            }
        };
    }

    /** OVERLAY / display width (window). */
    public static IntSupplier displayWidth(final IntSupplier graphicsWidth) {
        return graphicsWidth;
    }

    /** OVERLAY / display height (window). */
    public static IntSupplier displayHeight(final IntSupplier graphicsHeight) {
        return graphicsHeight;
    }
}
