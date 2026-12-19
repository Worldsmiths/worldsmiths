package io.github.worldsmiths.core.gdx;

import io.github.worldsmiths.core.ui.Insets;

/**
 * Maps CSS {@code env(safe-area-inset-*)} pixels onto {@link io.github.worldsmiths.core.Graphics}
 * width/height space. Invalid or unread values stay {@link Insets#ZERO}.
 */
public final class CssSafeAreaMapping {

    private CssSafeAreaMapping() {}

    public static Insets toGraphicsInsets(
            float cssTop,
            float cssLeft,
            float cssBottom,
            float cssRight,
            int graphicsWidth,
            int graphicsHeight,
            float cssWidth,
            float cssHeight) {
        if (!finite(cssTop)
                || !finite(cssLeft)
                || !finite(cssBottom)
                || !finite(cssRight)
                || !finite(cssWidth)
                || !finite(cssHeight)
                || cssWidth <= 0f
                || cssHeight <= 0f
                || graphicsWidth <= 0
                || graphicsHeight <= 0) {
            return Insets.ZERO;
        }
        float scaleX = graphicsWidth / cssWidth;
        float scaleY = graphicsHeight / cssHeight;
        return new Insets(
                roundNonNegative(cssTop * scaleY),
                roundNonNegative(cssLeft * scaleX),
                roundNonNegative(cssBottom * scaleY),
                roundNonNegative(cssRight * scaleX));
    }

    private static boolean finite(float value) {
        return !Float.isNaN(value) && !Float.isInfinite(value);
    }

    private static int roundNonNegative(float value) {
        if (value <= 0f) {
            return 0;
        }
        return Math.round(value);
    }
}
