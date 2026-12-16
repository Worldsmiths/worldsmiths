package io.github.worldsmiths.core.gdx;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import io.github.worldsmiths.core.ui.Insets;
import java.lang.reflect.Proxy;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class GdxGraphicsTest {

    @AfterEach
    void clearGraphics() {
        Gdx.graphics = null;
    }

    @Test
    void safeInsetsMapsHostCutoutClearance() {
        Gdx.graphics = hostGraphics(12, 8, 16, 4, 1f);

        Insets insets = new GdxGraphics().safeInsets();

        assertEquals(12, insets.top);
        assertEquals(8, insets.left);
        assertEquals(16, insets.bottom);
        assertEquals(4, insets.right);
    }

    @Test
    void densityMapsHostDensity() {
        Gdx.graphics = hostGraphics(0, 0, 0, 0, 2.75f);

        assertEquals(2.75f, new GdxGraphics().density(), 0f);
    }

    @Test
    void hostZeroInsetsStayZeroWithoutHeuristicPadding() {
        Gdx.graphics = hostGraphics(0, 0, 0, 0, 1f);

        Insets insets = new GdxGraphics().safeInsets();

        assertEquals(0, insets.top);
        assertEquals(0, insets.left);
        assertEquals(0, insets.bottom);
        assertEquals(0, insets.right);
    }

    @Test
    void safeInsetsMatchGetWidthSpaceNotBackBuffer() {
        Gdx.graphics = logicalClient(100, 80, 200, 160, 4, 2, 6, 8);

        GdxGraphics graphics = new GdxGraphics();

        assertEquals(100, graphics.getWidth());
        assertEquals(80, graphics.getHeight());
        Insets insets = graphics.safeInsets();
        assertEquals(4, insets.top);
        assertEquals(2, insets.left);
        assertEquals(6, insets.bottom);
        assertEquals(8, insets.right);
    }

    private static Graphics logicalClient(
            int width,
            int height,
            int backBufferWidth,
            int backBufferHeight,
            int top,
            int left,
            int bottom,
            int right) {
        return hostGraphics(
                width, height, backBufferWidth, backBufferHeight, top, left, bottom, right, 0f);
    }

    private static Graphics hostGraphics(
            int top, int left, int bottom, int right, float density) {
        return hostGraphics(0, 0, 0, 0, top, left, bottom, right, density);
    }

    private static Graphics hostGraphics(
            int width,
            int height,
            int backBufferWidth,
            int backBufferHeight,
            int top,
            int left,
            int bottom,
            int right,
            float density) {
        return (Graphics)
                Proxy.newProxyInstance(
                        Graphics.class.getClassLoader(),
                        new Class<?>[] {Graphics.class},
                        (proxy, method, args) -> {
                            String name = method.getName();
                            if ("getWidth".equals(name)) {
                                return Integer.valueOf(width);
                            }
                            if ("getHeight".equals(name)) {
                                return Integer.valueOf(height);
                            }
                            if ("getBackBufferWidth".equals(name)) {
                                return Integer.valueOf(backBufferWidth);
                            }
                            if ("getBackBufferHeight".equals(name)) {
                                return Integer.valueOf(backBufferHeight);
                            }
                            if ("getSafeInsetTop".equals(name)) {
                                return Integer.valueOf(top);
                            }
                            if ("getSafeInsetLeft".equals(name)) {
                                return Integer.valueOf(left);
                            }
                            if ("getSafeInsetBottom".equals(name)) {
                                return Integer.valueOf(bottom);
                            }
                            if ("getSafeInsetRight".equals(name)) {
                                return Integer.valueOf(right);
                            }
                            if ("getDensity".equals(name)) {
                                return Float.valueOf(density);
                            }
                            Class<?> type = method.getReturnType();
                            if (type == boolean.class) {
                                return Boolean.FALSE;
                            }
                            if (type == int.class) {
                                return Integer.valueOf(0);
                            }
                            if (type == float.class) {
                                return Float.valueOf(0f);
                            }
                            if (type == long.class) {
                                return Long.valueOf(0L);
                            }
                            if (type == double.class) {
                                return Double.valueOf(0d);
                            }
                            return null;
                        });
    }
}
