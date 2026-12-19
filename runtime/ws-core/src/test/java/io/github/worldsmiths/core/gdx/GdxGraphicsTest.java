package io.github.worldsmiths.core.gdx;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Application.ApplicationType;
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
        Gdx.app = null;
        GdxWebCssSafeArea.clear();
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

    @Test
    void webSafeInsetsUseInstalledCssReaderNotHostZeros() {
        Gdx.app = hostApp(ApplicationType.WebGL);
        Gdx.graphics = logicalClient(800, 600, 800, 600, 0, 0, 0, 0);
        GdxWebCssSafeArea.install(() -> new Insets(47, 0, 34, 0));

        Insets insets = new GdxGraphics().safeInsets();

        assertEquals(47, insets.top);
        assertEquals(0, insets.left);
        assertEquals(34, insets.bottom);
        assertEquals(0, insets.right);
    }

    @Test
    void webSafeInsetsStayZeroWhenCssReaderFailsOrReturnsNothing() {
        Gdx.app = hostApp(ApplicationType.WebGL);
        Gdx.graphics = logicalClient(800, 600, 800, 600, 9, 8, 7, 6);

        GdxWebCssSafeArea.install(() -> {
            throw new RuntimeException("css read failed");
        });
        Insets failed = new GdxGraphics().safeInsets();
        assertEquals(0, failed.top);
        assertEquals(0, failed.left);
        assertEquals(0, failed.bottom);
        assertEquals(0, failed.right);

        GdxWebCssSafeArea.install(() -> null);
        Insets missing = new GdxGraphics().safeInsets();
        assertEquals(0, missing.top);
        assertEquals(0, missing.left);
        assertEquals(0, missing.bottom);
        assertEquals(0, missing.right);
    }

    @Test
    void desktopSafeInsetsStayHostZerosEvenIfCssReaderIsInstalled() {
        Gdx.app = hostApp(ApplicationType.Desktop);
        Gdx.graphics = hostGraphics(0, 0, 0, 0, 1f);
        GdxWebCssSafeArea.install(() -> new Insets(47, 12, 34, 8));

        Insets insets = new GdxGraphics().safeInsets();

        assertEquals(0, insets.top);
        assertEquals(0, insets.left);
        assertEquals(0, insets.bottom);
        assertEquals(0, insets.right);
    }

    @Test
    void androidSafeInsetsStayHostCutoutEvenIfCssReaderIsInstalled() {
        Gdx.app = hostApp(ApplicationType.Android);
        Gdx.graphics = hostGraphics(12, 8, 16, 4, 2f);
        GdxWebCssSafeArea.install(() -> new Insets(47, 12, 34, 8));

        Insets insets = new GdxGraphics().safeInsets();

        assertEquals(12, insets.top);
        assertEquals(8, insets.left);
        assertEquals(16, insets.bottom);
        assertEquals(4, insets.right);
    }

    private static Application hostApp(ApplicationType type) {
        return (Application)
                Proxy.newProxyInstance(
                        Application.class.getClassLoader(),
                        new Class<?>[] {Application.class},
                        (proxy, method, args) -> {
                            if ("getType".equals(method.getName())) {
                                return type;
                            }
                            Class<?> returnType = method.getReturnType();
                            if (returnType == boolean.class) {
                                return Boolean.FALSE;
                            }
                            if (returnType == int.class) {
                                return Integer.valueOf(0);
                            }
                            if (returnType == long.class) {
                                return Long.valueOf(0L);
                            }
                            return null;
                        });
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
