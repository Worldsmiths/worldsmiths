package io.github.worldsmiths.core.gdx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.glutils.HdpiMode;
import com.badlogic.gdx.graphics.glutils.HdpiUtils;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Matrix4;
import io.github.worldsmiths.core.Draw2D;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * Compile / API seat for {@link GdxDraw2D} scissor. Live GL behaviour is covered by desktop smoke
 * once Scroll (T4) uses push/pop; this asserts the public {@link Draw2D} methods are implemented.
 */
class GdxDraw2DScissorTest {

    @AfterEach
    void clearGdxStatics() {
        Gdx.graphics = null;
        Gdx.gl = null;
        HdpiUtils.setMode(HdpiMode.Logical);
    }

    @Test
    void implementsDraw2DScissorApi() throws Exception {
        assertTrue(Draw2D.class.isAssignableFrom(GdxDraw2D.class));

        Method push =
                GdxDraw2D.class.getMethod(
                        "pushScissor", float.class, float.class, float.class, float.class);
        Method pop = GdxDraw2D.class.getMethod("popScissor");
        assertNotNull(push);
        assertNotNull(pop);
    }

    @Test
    void logicalHdpiScissorUsesBackBufferPixelsWhenScaleIsNotOne() {
        HdpiUtils.setMode(HdpiMode.Logical);
        Gdx.graphics = logicalGraphics(100, 80, 200, 160);
        List<int[]> scissors = new ArrayList<int[]>();
        Gdx.gl = recordingGl(scissors);

        GdxDraw2D draw2d = new GdxDraw2D((ShapeRenderer) null);
        draw2d.pushScissor(10f, 20f, 30f, 40f);
        draw2d.pushScissor(12f, 22f, 8f, 10f);
        draw2d.popScissor();

        assertEquals(3, scissors.size());
        assertBackBufferScissor(scissors.get(0), 10, 20, 30, 40);
        assertBackBufferScissor(scissors.get(1), 12, 22, 8, 10);
        assertBackBufferScissor(scissors.get(2), 10, 20, 30, 40);
    }

    @Test
    void pushScissorFlushesOpenTexturedBatchBeforeClipChanges() {
        HdpiUtils.setMode(HdpiMode.Logical);
        Gdx.graphics = logicalGraphics(100, 80, 100, 80);
        List<int[]> scissors = new ArrayList<int[]>();
        Gdx.gl = recordingGl(scissors);

        GdxTextures textures =
                new GdxTextures(
                        new GdxTextures.TextureOpener() {
                            @Override
                            public GdxTextures.LoadedTexture open(String path) {
                                return stubTexture();
                            }
                        });
        RecordingBlitter blitter = new RecordingBlitter();
        GdxDraw2D draw2d = new GdxDraw2D((ShapeRenderer) null, blitter, textures);

        draw2d.texturedRect("ui/heart.png", 10f, 20f, 32f, 32f);
        assertEquals(java.util.Arrays.asList("projection", "begin", "color"), blitter.calls);

        draw2d.pushScissor(4f, 8f, 16f, 16f);

        assertEquals(
                java.util.Arrays.asList("projection", "begin", "color", "end"), blitter.calls);
        assertEquals(1, scissors.size());
    }

    @Test
    void popScissorFlushesOpenTexturedBatchBeforeClipChanges() {
        HdpiUtils.setMode(HdpiMode.Logical);
        Gdx.graphics = logicalGraphics(100, 80, 100, 80);
        List<int[]> scissors = new ArrayList<int[]>();
        Gdx.gl = recordingGl(scissors);

        GdxTextures textures =
                new GdxTextures(
                        new GdxTextures.TextureOpener() {
                            @Override
                            public GdxTextures.LoadedTexture open(String path) {
                                return stubTexture();
                            }
                        });
        RecordingBlitter blitter = new RecordingBlitter();
        GdxDraw2D draw2d = new GdxDraw2D((ShapeRenderer) null, blitter, textures);

        draw2d.pushScissor(4f, 8f, 16f, 16f);
        draw2d.texturedRect("ui/heart.png", 10f, 20f, 32f, 32f);
        assertEquals(java.util.Arrays.asList("projection", "begin", "color"), blitter.calls);

        draw2d.popScissor();

        assertEquals(
                java.util.Arrays.asList("projection", "begin", "color", "end"), blitter.calls);
    }

    private static GdxTextures.LoadedTexture stubTexture() {
        return new GdxTextures.LoadedTexture() {
            @Override
            public Texture gdxTexture() {
                return null;
            }

            @Override
            public int width() {
                return 1;
            }

            @Override
            public int height() {
                return 1;
            }

            @Override
            public void dispose() {}
        };
    }

    private static void assertBackBufferScissor(int[] actual, int x, int y, int width, int height) {
        assertEquals(HdpiUtils.toBackBufferX(x), actual[0]);
        assertEquals(HdpiUtils.toBackBufferY(y), actual[1]);
        assertEquals(HdpiUtils.toBackBufferX(width), actual[2]);
        assertEquals(HdpiUtils.toBackBufferY(height), actual[3]);
    }

    private static com.badlogic.gdx.Graphics logicalGraphics(
            int width, int height, int backBufferWidth, int backBufferHeight) {
        return (com.badlogic.gdx.Graphics)
                Proxy.newProxyInstance(
                        com.badlogic.gdx.Graphics.class.getClassLoader(),
                        new Class<?>[] {com.badlogic.gdx.Graphics.class},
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

    private static GL20 recordingGl(final List<int[]> scissors) {
        return (GL20)
                Proxy.newProxyInstance(
                        GL20.class.getClassLoader(),
                        new Class<?>[] {GL20.class},
                        (proxy, method, args) -> {
                            if ("glScissor".equals(method.getName()) && args != null) {
                                scissors.add(
                                        new int[] {
                                            ((Number) args[0]).intValue(),
                                            ((Number) args[1]).intValue(),
                                            ((Number) args[2]).intValue(),
                                            ((Number) args[3]).intValue()
                                        });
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

    private static final class RecordingBlitter implements GdxDraw2D.SpriteBlitter {
        final List<String> calls = new ArrayList<String>();

        @Override
        public void setProjectionMatrix(Matrix4 matrix) {
            calls.add("projection");
        }

        @Override
        public void begin() {
            calls.add("begin");
        }

        @Override
        public void setColor(float r, float g, float b, float a) {
            calls.add("color");
        }

        @Override
        public void draw(Texture texture, float x, float y, float width, float height) {}

        @Override
        public void draw(
                Texture texture,
                float x,
                float y,
                float width,
                float height,
                int srcX,
                int srcY,
                int srcWidth,
                int srcHeight) {}

        @Override
        public void end() {
            calls.add("end");
        }

        @Override
        public void dispose() {
            calls.add("dispose");
        }
    }
}
