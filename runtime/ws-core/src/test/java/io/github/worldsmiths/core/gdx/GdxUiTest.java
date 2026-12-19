package io.github.worldsmiths.core.gdx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.math.Matrix4;
import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.Font;
import io.github.worldsmiths.core.TextMetrics;
import io.github.worldsmiths.core.ui.DefaultUiKit;
import io.github.worldsmiths.core.ui.Insets;
import io.github.worldsmiths.core.ui.Label;
import io.github.worldsmiths.core.ui.TextStyle;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Headless GdxUi coverage via an injected {@link GdxUi.FontOpener} and {@link GdxUi.FontBatch} —
 * no Application / display required, and no LibGDX {@code Batch} stub.
 */
class GdxUiTest {

    @BeforeEach
    void clearGraphicsBefore() {
        Gdx.graphics = null;
    }

    @AfterEach
    void clearGraphicsAfter() {
        Gdx.graphics = null;
    }

    @Test
    void createsDrawsAndDisposesViaInjectedOpener() {
        RecordingFont gdxFont = new RecordingFont();
        Map<String, GdxUi.LoadedBitmapFont> catalog =
                new HashMap<String, GdxUi.LoadedBitmapFont>();
        catalog.put("fonts/hud.fnt", gdxFont);
        RecordingFontBatch batch = new RecordingFontBatch();

        GdxUi ui =
                new GdxUi(
                        new GdxUi.FontOpener() {
                            @Override
                            public GdxUi.LoadedBitmapFont open(
                                    String path, GdxUi.FontBatch ignored) {
                                return catalog.get(path);
                            }
                        },
                        new GdxUi.FontBatchFactory() {
                            @Override
                            public GdxUi.FontBatch create() {
                                return batch;
                            }
                        });

        Font font = ui.createFont("fonts/hud.fnt");
        font.drawString("1:23", 8f, 24f);
        font.dispose();

        assertEquals(java.util.Arrays.asList("begin", "end", "dispose"), batch.calls);
        assertEquals(
                java.util.Arrays.asList("draw:1:23@8.0,24.0#scale=1.0", "dispose"), gdxFont.calls);
    }

    @Test
    void twoDrawStringsKeepOneOpenBatchUntilOverlayPassEnd() {
        RecordingFont gdxFont = new RecordingFont();
        Map<String, GdxUi.LoadedBitmapFont> catalog =
                new HashMap<String, GdxUi.LoadedBitmapFont>();
        catalog.put("fonts/hud.fnt", gdxFont);
        RecordingFontBatch batch = new RecordingFontBatch();

        GdxUi ui =
                new GdxUi(
                        new GdxUi.FontOpener() {
                            @Override
                            public GdxUi.LoadedBitmapFont open(
                                    String path, GdxUi.FontBatch ignored) {
                                return catalog.get(path);
                            }
                        },
                        new GdxUi.FontBatchFactory() {
                            @Override
                            public GdxUi.FontBatch create() {
                                return batch;
                            }
                        });

        Font font = ui.createFont("fonts/hud.fnt");
        font.drawString("Score: 0", 8f, 24f);
        font.drawString("Score: 1", 8f, 48f);

        assertEquals(java.util.Arrays.asList("begin"), batch.calls);
        assertEquals(
                java.util.Arrays.asList(
                        "draw:Score: 0@8.0,24.0#scale=1.0", "draw:Score: 1@8.0,48.0#scale=1.0"),
                gdxFont.calls);

        ui.flushOpenFontBatches();

        assertEquals(java.util.Arrays.asList("begin", "end"), batch.calls);
    }

    @Test
    void consecutiveDrawStringsDoNotSetProjectionWhileBatchIsOpen() {
        Gdx.graphics = logicalGraphics(800, 600);
        RecordingFont gdxFont = new RecordingFont();
        Map<String, GdxUi.LoadedBitmapFont> catalog =
                new HashMap<String, GdxUi.LoadedBitmapFont>();
        catalog.put("fonts/hud.fnt", gdxFont);
        RecordingFontBatch batch = new RecordingFontBatch();

        GdxUi ui =
                new GdxUi(
                        new GdxUi.FontOpener() {
                            @Override
                            public GdxUi.LoadedBitmapFont open(
                                    String path, GdxUi.FontBatch ignored) {
                                return catalog.get(path);
                            }
                        },
                        new GdxUi.FontBatchFactory() {
                            @Override
                            public GdxUi.FontBatch create() {
                                return batch;
                            }
                        });

        Font font = ui.createFont("fonts/hud.fnt");
        font.drawString("Score: 0", 8f, 24f);
        font.drawString("Score: 1", 8f, 48f);

        assertEquals(
                java.util.Arrays.asList("setProjectionMatrix", "begin"),
                batch.calls,
                "second drawString while the Font batch is open must not setProjectionMatrix");
        assertEquals(
                java.util.Arrays.asList(
                        "draw:Score: 0@8.0,24.0#scale=1.0", "draw:Score: 1@8.0,48.0#scale=1.0"),
                gdxFont.calls);
    }

    @Test
    void missingInternalPathThrowsEngineException() {
        GdxUi ui =
                new GdxUi(
                        new GdxUi.FontOpener() {
                            @Override
                            public GdxUi.LoadedBitmapFont open(
                                    String path, GdxUi.FontBatch ignored) {
                                return null;
                            }
                        });

        EngineException thrown =
                assertThrows(EngineException.class, () -> ui.createFont("gone.fnt"));
        assertTrue(thrown.getMessage().contains("gone.fnt"));
    }

    @Test
    void unloadableOpenThrowsEngineException() {
        GdxUi ui =
                new GdxUi(
                        new GdxUi.FontOpener() {
                            @Override
                            public GdxUi.LoadedBitmapFont open(
                                    String path, GdxUi.FontBatch ignored) {
                                throw new IllegalStateException("decode failed");
                            }
                        });

        EngineException thrown =
                assertThrows(EngineException.class, () -> ui.createFont("bad.fnt"));
        assertTrue(thrown.getMessage().contains("bad.fnt"));
        assertTrue(thrown.getCause() instanceof IllegalStateException);
    }

    @Test
    void drawStringAfterDisposeStaysBestEffort() {
        RecordingFont gdxFont = new RecordingFont();
        GdxUi ui =
                new GdxUi(
                        new GdxUi.FontOpener() {
                            @Override
                            public GdxUi.LoadedBitmapFont open(
                                    String path, GdxUi.FontBatch ignored) {
                                return gdxFont;
                            }
                        });

        Font font = ui.createFont("fonts/hud.fnt");
        font.dispose();
        font.drawString("gone", 0f, 0f);
    }

    @Test
    void drawStringSwallowsDelegateFailures() {
        FailingFont gdxFont = new FailingFont();
        GdxUi ui =
                new GdxUi(
                        new GdxUi.FontOpener() {
                            @Override
                            public GdxUi.LoadedBitmapFont open(
                                    String path, GdxUi.FontBatch ignored) {
                                return gdxFont;
                            }
                        });

        Font font = ui.createFont("fonts/hud.fnt");
        font.drawString("boom", 0f, 0f);
        assertEquals(1, gdxFont.attempts);
    }

    @Test
    void measureDoesNotSwallowDelegateFailures() {
        FailingFont gdxFont = new FailingFont();
        GdxUi ui =
                new GdxUi(
                        new GdxUi.FontOpener() {
                            @Override
                            public GdxUi.LoadedBitmapFont open(
                                    String path, GdxUi.FontBatch ignored) {
                                return gdxFont;
                            }
                        });

        Font font = ui.createFont("fonts/hud.fnt");
        EngineException thrown =
                assertThrows(EngineException.class, () -> font.measure("boom", 14f));
        assertTrue(thrown.getCause() instanceof IllegalStateException);
    }

    @Test
    void measureAfterDisposeThrowsEngineException() {
        RecordingFont gdxFont = new RecordingFont();
        GdxUi ui =
                new GdxUi(
                        new GdxUi.FontOpener() {
                            @Override
                            public GdxUi.LoadedBitmapFont open(
                                    String path, GdxUi.FontBatch ignored) {
                                return gdxFont;
                            }
                        });

        Font font = ui.createFont("fonts/hud.fnt");
        font.dispose();

        assertThrows(EngineException.class, () -> font.measure("Play", 14f));
    }

    @Test
    void injectedMeasureStubReturnsNonLengthTimesEightWidth() {
        FixedMeasureFont gdxFont = new FixedMeasureFont(13f, 17f);
        GdxUi ui =
                new GdxUi(
                        new GdxUi.FontOpener() {
                            @Override
                            public GdxUi.LoadedBitmapFont open(
                                    String path, GdxUi.FontBatch ignored) {
                                return gdxFont;
                            }
                        });

        Font font = ui.createFont("fonts/hud.fnt");
        TextMetrics metrics = font.measure("ab", 15f);

        assertEquals(13f, metrics.width, 1e-5f);
        assertEquals(17f, metrics.lineHeight, 1e-5f);
        assertTrue(metrics.width != "ab".length() * 8f);
    }

    @Test
    void injectedMeasureStubBoundIntoDefaultUiKitLayoutsFromStub() {
        FixedMeasureFont gdxFont = new FixedMeasureFont(13f, 17f);
        GdxUi ui =
                new GdxUi(
                        new GdxUi.FontOpener() {
                            @Override
                            public GdxUi.LoadedBitmapFont open(
                                    String path, GdxUi.FontBatch ignored) {
                                return gdxFont;
                            }
                        });

        Font font = ui.createFont("fonts/hud.fnt");
        TextMetrics stub = font.measure("ab", TextStyle.body().size);

        DefaultUiKit kit = new DefaultUiKit();
        kit.setViewport(400, 600, Insets.ZERO, 1f);
        kit.bindMeasure(font);
        Label label = kit.label("lbl", "ab");
        kit.layout();

        assertNotNull(label.bounds());
        // Label width = stub advance + BUTTON_PAD (16); not length*8 theatre
        assertEquals(stub.width + 16f, label.bounds().width, 0.01f);
        assertEquals(stub.lineHeight, label.bounds().height, 0.01f);
        assertTrue(Math.abs(label.bounds().width - "ab".length() * 8f) > 0.5f);
    }

    @Test
    void measureScaleRestoreLeavesBaselineMetricsUnchanged() {
        RecordingFont gdxFont = new RecordingFont();
        GdxUi ui =
                new GdxUi(
                        new GdxUi.FontOpener() {
                            @Override
                            public GdxUi.LoadedBitmapFont open(
                                    String path, GdxUi.FontBatch ignored) {
                                return gdxFont;
                            }
                        });

        Font font = ui.createFont("fonts/hud.fnt");
        TextMetrics baseline = font.measure("Hi", 15f);
        TextMetrics title = font.measure("Hi", 30f);
        TextMetrics afterTitle = font.measure("Hi", 15f);

        assertEquals(baseline.width * 2f, title.width, 1e-5f);
        assertEquals(baseline.width, afterTitle.width, 1e-5f);
        assertEquals(baseline.lineHeight, afterTitle.lineHeight, 1e-5f);
        assertEquals(1f, gdxFont.scaleX, 1e-5f);
        assertEquals(1f, gdxFont.scaleY, 1e-5f);
    }

    @Test
    void sizedDrawAppliesSizeOverFaceAndRestoresScale() {
        RecordingFont gdxFont = new RecordingFont();
        GdxUi ui =
                new GdxUi(
                        new GdxUi.FontOpener() {
                            @Override
                            public GdxUi.LoadedBitmapFont open(
                                    String path, GdxUi.FontBatch ignored) {
                                return gdxFont;
                            }
                        });

        Font font = ui.createFont("fonts/hud.fnt");
        font.drawString("Hi", 1f, 2f, 30f); // faceSize 15 → scale 2

        assertEquals(1f, gdxFont.scaleX, 1e-5f);
        assertEquals(1f, gdxFont.scaleY, 1e-5f);
        assertTrue(
                gdxFont.calls.contains("draw:Hi@1.0,2.0#scale=2.0"),
                "sized draw must apply sizePx/faceSize before paint: " + gdxFont.calls);
    }

    @Test
    void setColorAppliesToSubsequentDraw() {
        RecordingFont gdxFont = new RecordingFont();
        GdxUi ui =
                new GdxUi(
                        new GdxUi.FontOpener() {
                            @Override
                            public GdxUi.LoadedBitmapFont open(
                                    String path, GdxUi.FontBatch ignored) {
                                return gdxFont;
                            }
                        });

        Font font = ui.createFont("fonts/hud.fnt");
        font.setColor(0.2f, 0.4f, 0.6f, 0.8f);
        font.drawString("Score: 0", 8f, 24f, 18f);

        assertTrue(
                gdxFont.calls.contains("setColor:0.2,0.4,0.6,0.8"),
                "setColor must reach the loaded font: " + gdxFont.calls);
        assertTrue(
                gdxFont.calls.contains("draw:Score: 0@8.0,24.0#scale=1.2"),
                "sized draw must still paint after setColor: " + gdxFont.calls);
    }

    @Test
    void disposeIsIdempotentAndDisposesFontThenBatchOnce() {
        RecordingFont gdxFont = new RecordingFont();
        RecordingFontBatch batch = new RecordingFontBatch();
        GdxUi ui =
                new GdxUi(
                        new GdxUi.FontOpener() {
                            @Override
                            public GdxUi.LoadedBitmapFont open(
                                    String path, GdxUi.FontBatch ignored) {
                                return gdxFont;
                            }
                        },
                        new GdxUi.FontBatchFactory() {
                            @Override
                            public GdxUi.FontBatch create() {
                                return batch;
                            }
                        });

        Font font = ui.createFont("fonts/hud.fnt");
        font.dispose();
        font.dispose();

        assertEquals(java.util.Arrays.asList("dispose"), gdxFont.calls);
        assertEquals(java.util.Arrays.asList("dispose"), batch.calls);
    }

    private static final class RecordingFont implements GdxUi.LoadedBitmapFont {
        final List<String> calls = new ArrayList<String>();
        float scaleX = 1f;
        float scaleY = 1f;

        @Override
        public void draw(String text, float x, float y) {
            calls.add("draw:" + text + "@" + x + "," + y + "#scale=" + scaleX);
        }

        @Override
        public void drawTruncated(String text, float x, float y, float maxWidth) {
            calls.add("drawTruncated:" + text + "@" + x + "," + y + "#max=" + maxWidth);
        }

        @Override
        public float faceSizePx() {
            return 15f;
        }

        @Override
        public float getScaleX() {
            return scaleX;
        }

        @Override
        public float getScaleY() {
            return scaleY;
        }

        @Override
        public void setScale(float scaleX, float scaleY) {
            this.scaleX = scaleX;
            this.scaleY = scaleY;
        }

        @Override
        public TextMetrics measureGlyphs(String text) {
            String safe = text == null ? "" : text;
            return new TextMetrics(safe.length() * 8f * scaleX, 18f * scaleY);
        }

        @Override
        public void setColor(float r, float g, float b, float a) {
            calls.add("setColor:" + r + "," + g + "," + b + "," + a);
        }

        @Override
        public void dispose() {
            calls.add("dispose");
        }
    }

    private static final class FailingFont implements GdxUi.LoadedBitmapFont {
        int attempts;

        @Override
        public void draw(String text, float x, float y) {
            attempts++;
            throw new IllegalStateException("gpu busy");
        }

        @Override
        public void drawTruncated(String text, float x, float y, float maxWidth) {
            attempts++;
            throw new IllegalStateException("gpu busy");
        }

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
        public TextMetrics measureGlyphs(String text) {
            throw new IllegalStateException("gpu busy");
        }

        @Override
        public void setColor(float r, float g, float b, float a) {}

        @Override
        public void dispose() {}
    }

    private static final class FixedMeasureFont implements GdxUi.LoadedBitmapFont {
        private final float width;
        private final float lineHeight;

        FixedMeasureFont(float width, float lineHeight) {
            this.width = width;
            this.lineHeight = lineHeight;
        }

        @Override
        public void draw(String text, float x, float y) {}

        @Override
        public void drawTruncated(String text, float x, float y, float maxWidth) {}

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
        public TextMetrics measureGlyphs(String text) {
            return new TextMetrics(width, lineHeight);
        }

        @Override
        public void setColor(float r, float g, float b, float a) {}

        @Override
        public void dispose() {}
    }

    private static final class RecordingFontBatch implements GdxUi.FontBatch {
        final List<String> calls = new ArrayList<String>();

        @Override
        public void begin() {
            calls.add("begin");
        }

        @Override
        public void end() {
            calls.add("end");
        }

        @Override
        public void setProjectionMatrix(Matrix4 matrix) {
            calls.add("setProjectionMatrix");
        }

        @Override
        public void dispose() {
            calls.add("dispose");
        }

        @Override
        public com.badlogic.gdx.graphics.g2d.Batch gdxBatch() {
            return null;
        }
    }

    private static Graphics logicalGraphics(int width, int height) {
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
