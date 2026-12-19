package io.github.worldsmiths.core.gdx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import io.github.worldsmiths.core.ui.Insets;
import org.junit.jupiter.api.Test;

class CssSafeAreaMappingTest {

    @Test
    void mapsCssInsetsIntoTheSamePixelsAsGraphicsWidthAndHeight() {
        Insets insets =
                CssSafeAreaMapping.toGraphicsInsets(
                        47f, 0f, 34f, 0f, 800, 600, 800f, 600f);

        assertEquals(47, insets.top);
        assertEquals(0, insets.left);
        assertEquals(34, insets.bottom);
        assertEquals(0, insets.right);
    }

    @Test
    void scalesCssInsetsWhenCanvasCssSizeDiffersFromGraphicsSize() {
        Insets insets =
                CssSafeAreaMapping.toGraphicsInsets(
                        20f, 10f, 8f, 6f, 1600, 1200, 800f, 600f);

        assertEquals(40, insets.top);
        assertEquals(20, insets.left);
        assertEquals(16, insets.bottom);
        assertEquals(12, insets.right);
    }

    @Test
    void unreadOrInvalidCssLeavesInsetsZero() {
        assertSame(
                Insets.ZERO,
                CssSafeAreaMapping.toGraphicsInsets(
                        Float.NaN, 0f, 0f, 0f, 800, 600, 800f, 600f));
        assertSame(
                Insets.ZERO,
                CssSafeAreaMapping.toGraphicsInsets(
                        10f, 10f, 10f, 10f, 800, 600, 0f, 600f));
        assertSame(
                Insets.ZERO,
                CssSafeAreaMapping.toGraphicsInsets(
                        10f, 10f, 10f, 10f, 0, 600, 800f, 600f));
    }

    @Test
    void negativeCssInsetsClampToZeroWithoutInventingPadding() {
        Insets insets =
                CssSafeAreaMapping.toGraphicsInsets(
                        -4f, -1f, 12f, 0f, 800, 600, 800f, 600f);

        assertEquals(0, insets.top);
        assertEquals(0, insets.left);
        assertEquals(12, insets.bottom);
        assertEquals(0, insets.right);
    }
}
