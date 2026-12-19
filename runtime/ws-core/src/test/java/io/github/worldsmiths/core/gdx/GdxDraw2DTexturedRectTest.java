package io.github.worldsmiths.core.gdx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.DrawMode;
import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.Font;
import io.github.worldsmiths.core.TextMetrics;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Matrix4;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class GdxDraw2DTexturedRectTest {

    @Test
    void eightConsecutiveSameTextureBlitsShareOneBeginEndPair() {
        final AtomicInteger opens = new AtomicInteger();
        GdxTextures textures =
                new GdxTextures(
                        new GdxTextures.TextureOpener() {
                            @Override
                            public GdxTextures.LoadedTexture open(String path) {
                                opens.incrementAndGet();
                                assertEquals("ui/heart.png", path);
                                return stubTexture();
                            }
                        });
        RecordingBlitter blitter = new RecordingBlitter();
        GdxDraw2D draw2d = new GdxDraw2D((ShapeRenderer) null, blitter, textures);

        draw2d.setColor(0.1f, 0.2f, 0.3f, 0.4f);
        for (int i = 0; i < 8; i++) {
            draw2d.texturedRect("ui/heart.png", 10f, 20f, 32f, 48f);
        }
        draw2d.end();

        assertEquals(1, opens.get());
        assertEquals(8, blitter.draws.size());
        RecordingBlitter.Draw draw = blitter.draws.get(0);
        assertEquals(10f, draw.x, 0f);
        assertEquals(20f, draw.y, 0f);
        assertEquals(32f, draw.width, 0f);
        assertEquals(48f, draw.height, 0f);
        assertEquals(0.1f, draw.r, 0f);
        assertEquals(0.2f, draw.g, 0f);
        assertEquals(0.3f, draw.b, 0f);
        assertEquals(0.4f, draw.a, 0f);
        assertEquals(1, countCalls(blitter, "begin"));
        assertEquals(1, countCalls(blitter, "end"));
    }

    @Test
    void regionTexturedRectBlitsResolvedTextureWithSourceRect() {
        GdxTextures textures =
                new GdxTextures(
                        new GdxTextures.TextureOpener() {
                            @Override
                            public GdxTextures.LoadedTexture open(String path) {
                                assertEquals("ui/panel.png", path);
                                return stubTexture();
                            }
                        });
        RecordingBlitter blitter = new RecordingBlitter();
        GdxDraw2D draw2d = new GdxDraw2D((ShapeRenderer) null, blitter, textures);

        draw2d.setColor(0.5f, 0.6f, 0.7f, 0.8f);
        draw2d.texturedRect("ui/panel.png", 10f, 20f, 100f, 40f, 2f, 4f, 16f, 8f);
        draw2d.end();

        assertEquals(1, blitter.draws.size());
        RecordingBlitter.Draw draw = blitter.draws.get(0);
        assertEquals(10f, draw.x, 0f);
        assertEquals(20f, draw.y, 0f);
        assertEquals(100f, draw.width, 0f);
        assertEquals(40f, draw.height, 0f);
        assertEquals(2, draw.srcX);
        assertEquals(4, draw.srcY);
        assertEquals(16, draw.srcWidth);
        assertEquals(8, draw.srcHeight);
        assertEquals(0.5f, draw.r, 0f);
        assertEquals(0.6f, draw.g, 0f);
        assertEquals(0.7f, draw.b, 0f);
        assertEquals(0.8f, draw.a, 0f);
        assertTrue(blitter.calls.contains("begin"));
        assertTrue(blitter.calls.contains("end"));
    }

    @Test
    void nineSliceExpandsToAtMostNineRegionBlits() {
        GdxTextures textures =
                new GdxTextures(
                        new GdxTextures.TextureOpener() {
                            @Override
                            public GdxTextures.LoadedTexture open(String path) {
                                assertEquals("ui/panel.png", path);
                                return stubTexture(32, 32);
                            }
                        });
        RecordingBlitter blitter = new RecordingBlitter();
        GdxDraw2D draw2d = new GdxDraw2D((ShapeRenderer) null, blitter, textures);

        draw2d.nineSlice("ui/panel.png", 10f, 20f, 100f, 60f, 8f, 8f, 8f, 8f);
        draw2d.end();

        assertTrue(blitter.draws.size() <= 9);
        assertEquals(9, blitter.draws.size());
        assertEquals(1, countCalls(blitter, "begin"));
        assertEquals(1, countCalls(blitter, "end"));
        RecordingBlitter.Draw center = blitter.draws.get(4);
        assertEquals(18f, center.x, 0f);
        assertEquals(28f, center.y, 0f);
        assertEquals(84f, center.width, 0f);
        assertEquals(44f, center.height, 0f);
        assertEquals(8, center.srcX);
        assertEquals(8, center.srcY);
        assertEquals(16, center.srcWidth);
        assertEquals(16, center.srcHeight);
    }

    @Test
    void missingTextureThrowsAndDoesNotBlit() {
        GdxTextures textures =
                new GdxTextures(
                        new GdxTextures.TextureOpener() {
                            @Override
                            public GdxTextures.LoadedTexture open(String path) {
                                return null;
                            }
                        });
        RecordingBlitter blitter = new RecordingBlitter();
        GdxDraw2D draw2d = new GdxDraw2D((ShapeRenderer) null, blitter, textures);

        EngineException thrown =
                assertThrows(
                        EngineException.class,
                        () -> draw2d.texturedRect("ui/missing.png", 1f, 2f, 3f, 4f));

        assertTrue(thrown.getMessage().contains("ui/missing.png"));
        assertTrue(blitter.draws.isEmpty());
        assertTrue(blitter.calls.isEmpty());
    }

    @Test
    void setOrtho2DMidTexturedBatchFlushesBeforeTheNextBlit() {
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

        draw2d.texturedRect("ui/heart.png", 10f, 20f, 32f, 48f);
        draw2d.texturedRect("ui/heart.png", 12f, 22f, 32f, 48f);
        assertEquals(0, countCalls(blitter, "end"));

        draw2d.setOrtho2D(0f, 0f, 640f, 480f);

        assertEquals(1, countCalls(blitter, "end"));

        draw2d.texturedRect("ui/heart.png", 14f, 24f, 32f, 48f);
        draw2d.end();

        assertEquals(3, blitter.draws.size());
        assertEquals(2, countCalls(blitter, "begin"));
        assertEquals(2, countCalls(blitter, "end"));
    }

    @Test
    void beginAfterTexturedFlushesTheOpenBatchWhenShapeRendererIsNull() {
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

        draw2d.texturedRect("ui/heart.png", 10f, 20f, 32f, 48f);
        assertEquals(0, countCalls(blitter, "end"));

        draw2d.begin(DrawMode.LINE);

        assertEquals(1, countCalls(blitter, "end"));
        draw2d.end();
    }

    @Test
    void textureSwitchFlushesTheOpenBatchBeforeTheNextBlit() {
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

        draw2d.texturedRect("ui/heart.png", 10f, 20f, 32f, 48f);
        draw2d.texturedRect("ui/panel.png", 12f, 22f, 16f, 16f);
        draw2d.end();

        assertEquals(2, blitter.draws.size());
        assertEquals(2, countCalls(blitter, "begin"));
        assertEquals(2, countCalls(blitter, "end"));
    }

    @Test
    void fontDrawThenTexturedRectFlushesTheOpenFontBatch() {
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
        final List<String> fontCalls = new ArrayList<String>();
        GdxUi ui =
                new GdxUi(
                        new GdxUi.FontOpener() {
                            @Override
                            public GdxUi.LoadedBitmapFont open(
                                    String path, GdxUi.FontBatch ignored) {
                                return new GdxUi.LoadedBitmapFont() {
                                    @Override
                                    public void draw(String text, float x, float y) {}

                                    @Override
                                    public void drawTruncated(
                                            String text, float x, float y, float maxWidth) {}

                                    @Override
                                    public float faceSizePx() {
                                        return 15f;
                                    }

                                    @Override
                                    public float getScaleX() {
                                        return 1f;
                                    }

                                    @Override
                                    public float getScaleY() {
                                        return 1f;
                                    }

                                    @Override
                                    public void setScale(float scaleX, float scaleY) {}

                                    @Override
                                    public void setColor(float r, float g, float b, float a) {}

                                    @Override
                                    public TextMetrics measureGlyphs(String text) {
                                        return new TextMetrics(0f, 0f);
                                    }

                                    @Override
                                    public void dispose() {}
                                };
                            }
                        },
                        new GdxUi.FontBatchFactory() {
                            @Override
                            public GdxUi.FontBatch create() {
                                return new GdxUi.FontBatch() {
                                    @Override
                                    public void begin() {
                                        fontCalls.add("begin");
                                    }

                                    @Override
                                    public void end() {
                                        fontCalls.add("end");
                                    }

                                    @Override
                                    public void setProjectionMatrix(Matrix4 matrix) {}

                                    @Override
                                    public void dispose() {
                                        fontCalls.add("dispose");
                                    }

                                    @Override
                                    public Batch gdxBatch() {
                                        return null;
                                    }
                                };
                            }
                        });
        draw2d.bindFlushFonts(
                new Runnable() {
                    @Override
                    public void run() {
                        ui.flushOpenFontBatches();
                    }
                });
        ui.bindFlushDraw2d(
                new Runnable() {
                    @Override
                    public void run() {
                        draw2d.flushSprites();
                    }
                });

        Font font = ui.createFont("fonts/hud.fnt");
        font.drawString("HUD", 4f, 8f);
        assertEquals(Arrays.asList("begin"), fontCalls);

        draw2d.texturedRect("ui/heart.png", 10f, 20f, 32f, 32f);

        assertEquals(Arrays.asList("begin", "end"), fontCalls);
        draw2d.end();
        assertTrue(blitter.calls.contains("end"));
    }

    @Test
    void bagWiresDraw2DToItsGdxTextures() throws IOException {
        String source =
                new String(
                        Files.readAllBytes(
                                repoRoot()
                                        .resolve(
                                                "runtime/ws-core/src/main/java/io/github/worldsmiths/core/gdx/GdxEngineServices.java")),
                        StandardCharsets.UTF_8);
        assertTrue(
                source.contains("new GdxDraw2D(textures)"),
                "GdxDraw2D must resolve through the bag GdxTextures");
    }

    private static int countCalls(RecordingBlitter blitter, String name) {
        int count = 0;
        for (int i = 0; i < blitter.calls.size(); i++) {
            if (name.equals(blitter.calls.get(i))) {
                count++;
            }
        }
        return count;
    }

    private static Path repoRoot() {
        Path dir = Paths.get("").toAbsolutePath().normalize();
        while (dir != null) {
            if (Files.isRegularFile(dir.resolve("settings.gradle.kts"))
                    && Files.isDirectory(dir.resolve("samples"))
                    && Files.isDirectory(dir.resolve("runtime"))) {
                return dir;
            }
            dir = dir.getParent();
        }
        throw new IllegalStateException("could not locate worldsmiths repo root from " + Paths.get(""));
    }

    private static GdxTextures.LoadedTexture stubTexture() {
        return stubTexture(1, 1);
    }

    private static GdxTextures.LoadedTexture stubTexture(final int width, final int height) {
        return new GdxTextures.LoadedTexture() {
            @Override
            public Texture gdxTexture() {
                return null;
            }

            @Override
            public int width() {
                return width;
            }

            @Override
            public int height() {
                return height;
            }

            @Override
            public void dispose() {}
        };
    }

    private static final class RecordingBlitter implements GdxDraw2D.SpriteBlitter {
        final List<String> calls = new ArrayList<String>();
        final List<Draw> draws = new ArrayList<Draw>();
        private float r = 1f;
        private float g = 1f;
        private float b = 1f;
        private float a = 1f;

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
            this.r = r;
            this.g = g;
            this.b = b;
            this.a = a;
            calls.add("color");
        }

        @Override
        public void draw(Texture texture, float x, float y, float width, float height) {
            Draw recorded = new Draw();
            recorded.x = x;
            recorded.y = y;
            recorded.width = width;
            recorded.height = height;
            recorded.r = r;
            recorded.g = g;
            recorded.b = b;
            recorded.a = a;
            draws.add(recorded);
        }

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
                int srcHeight) {
            Draw recorded = new Draw();
            recorded.x = x;
            recorded.y = y;
            recorded.width = width;
            recorded.height = height;
            recorded.srcX = srcX;
            recorded.srcY = srcY;
            recorded.srcWidth = srcWidth;
            recorded.srcHeight = srcHeight;
            recorded.r = r;
            recorded.g = g;
            recorded.b = b;
            recorded.a = a;
            draws.add(recorded);
        }

        @Override
        public void end() {
            calls.add("end");
        }

        @Override
        public void dispose() {
            calls.add("dispose");
        }

        static final class Draw {
            float x;
            float y;
            float width;
            float height;
            int srcX = -1;
            int srcY = -1;
            int srcWidth = -1;
            int srcHeight = -1;
            float r;
            float g;
            float b;
            float a;
        }
    }
}
