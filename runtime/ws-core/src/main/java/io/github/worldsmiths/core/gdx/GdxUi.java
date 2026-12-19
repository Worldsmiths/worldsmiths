package io.github.worldsmiths.core.gdx;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Align;
import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.Font;
import io.github.worldsmiths.core.TextMetrics;
import io.github.worldsmiths.core.Ui;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * GDX-backed {@link Ui} loading bitmap fonts via internal files. Each {@link Font} owns its
 * SpriteBatch (created at {@link #createFont}, disposed with the font). Consecutive {@link
 * Font#drawString} calls keep that batch open; the host flushes it at overlay pass end. SpriteBatch
 * stays hidden inside this package — not part of the author-facing API. Backends assemble this via
 * {@link GdxEngineServices}.
 */
final class GdxUi implements Ui {
    private final FontOpener opener;
    private final FontBatchFactory batchFactory;
    private final List<GdxFont> liveFonts = new ArrayList<GdxFont>();
    private Runnable flushDraw2d;

    GdxUi() {
        this(
                new FontOpener() {
                    @Override
                    public LoadedBitmapFont open(String path, FontBatch fontBatch) {
                        FileHandle handle = Gdx.files.internal(path);
                        if (handle == null || !handle.exists()) {
                            return null;
                        }
                        final float faceSizePx = readFaceSizePx(handle);
                        final BitmapFont font = new BitmapFont(handle);
                        final GlyphLayout layout = new GlyphLayout();
                        final Batch batch = fontBatch.gdxBatch();
                        return new LoadedBitmapFont() {
                            @Override
                            public void draw(String text, float x, float y) {
                                font.draw(batch, text, x, y);
                            }

                            @Override
                            public void drawTruncated(String text, float x, float y, float maxWidth) {
                                String safe = text == null ? "" : text;
                                String ellipsis =
                                        font.getData().getGlyph('\u2026') != null ? "\u2026" : "...";
                                layout.setText(
                                        font,
                                        safe,
                                        0,
                                        safe.length(),
                                        font.getColor(),
                                        maxWidth,
                                        Align.left,
                                        false,
                                        ellipsis);
                                font.draw(batch, layout, x, y);
                            }

                            @Override
                            public float faceSizePx() {
                                return faceSizePx;
                            }

                            @Override
                            public float getScaleX() {
                                return font.getScaleX();
                            }

                            @Override
                            public float getScaleY() {
                                return font.getScaleY();
                            }

                            @Override
                            public void setScale(float scaleX, float scaleY) {
                                font.getData().setScale(scaleX, scaleY);
                            }

                            @Override
                            public void setColor(float r, float g, float b, float a) {
                                font.setColor(r, g, b, a);
                            }

                            @Override
                            public TextMetrics measureGlyphs(String text) {
                                String safe = text == null ? "" : text;
                                layout.setText(font, safe);
                                return new TextMetrics(layout.width, font.getLineHeight());
                            }

                            @Override
                            public void dispose() {
                                font.dispose();
                            }
                        };
                    }
                },
                SpriteFontBatch.FACTORY);
    }

    /**
     * Package-visible for tests that inject fonts without a live Application / display. Uses a
     * no-op {@link FontBatch} (no GL).
     */
    GdxUi(FontOpener opener) {
        this(opener, NoopFontBatch.FACTORY);
    }

    /**
     * Package-visible for tests that also inject a {@link FontBatchFactory} (e.g. to assert batch
     * dispose).
     */
    GdxUi(FontOpener opener, FontBatchFactory batchFactory) {
        this.opener = opener;
        this.batchFactory = batchFactory;
    }

    @Override
    public Font createFont(String internalPath) {
        FontBatch batch = batchFactory.create();
        LoadedBitmapFont gdxFont;
        try {
            gdxFont = opener.open(internalPath, batch);
        } catch (RuntimeException e) {
            batch.dispose();
            throw new EngineException("Failed to load font: " + internalPath, e);
        }
        if (gdxFont == null) {
            batch.dispose();
            throw new EngineException("Missing or unloadable font: " + internalPath);
        }
        GdxFont created = new GdxFont(gdxFont, batch);
        liveFonts.add(created);
        return created;
    }

    /** Package-visible bag wiring: Font GPU work must submit leftover Draw2D sprites first. */
    void bindFlushDraw2d(Runnable flushDraw2d) {
        this.flushDraw2d = flushDraw2d;
    }

    /** Package-visible host hook: submit leftover Font SpriteBatches at overlay pass end. */
    void flushOpenFontBatches() {
        for (int i = 0; i < liveFonts.size(); i++) {
            liveFonts.get(i).flushBatch();
        }
    }

    /**
     * Resolves an internal path to a loaded LibGDX bitmap font. Return {@code null} when the path
     * is missing; throw on unloadable decode failures. {@code fontBatch} is the font-owned batch —
     * production closes over {@link FontBatch#gdxBatch()} for {@link BitmapFont#draw}; test stubs
     * may ignore it.
     */
    interface FontOpener {
        LoadedBitmapFont open(String path, FontBatch fontBatch);
    }

    /**
     * Thin seam over {@link BitmapFont} so unit tests can inject recording stubs without
     * constructing a real font (which needs GL textures). Draw takes text/position only — the
     * production wrap closes over BitmapFont and the font-owned batch. Measure uses face size +
     * scale save/restore in {@link GdxFont} with {@link #measureGlyphs} at the temporary scale.
     */
    interface LoadedBitmapFont {
        void draw(String text, float x, float y);

        /**
         * Draws {@code text} truncated to {@code maxWidth} with an ellipsis (U+2026 when present in
         * the face, otherwise ASCII {@code "..."}).
         */
        void drawTruncated(String text, float x, float y, float maxWidth);

        /** Design face size in px from the packaged {@code .fnt} ({@code info size=}). */
        float faceSizePx();

        float getScaleX();

        float getScaleY();

        void setScale(float scaleX, float scaleY);

        /** Tint for subsequent draws. Production forwards to {@link BitmapFont#setColor}. */
        void setColor(float r, float g, float b, float a);

        /**
         * Glyph advance / line height at the font's <em>current</em> scale. Fail-closed — may throw
         * {@link RuntimeException}; callers must not swallow like draw.
         */
        TextMetrics measureGlyphs(String text);

        void dispose();
    }

    /** Parses {@code info ... size=N} from the start of a BMFont file. */
    static float readFaceSizePx(FileHandle handle) {
        BufferedReader reader = null;
        try {
            reader = new BufferedReader(handle.reader(256));
            String line = reader.readLine();
            if (line == null || !line.startsWith("info ")) {
                throw new EngineException("Missing BMFont info line");
            }
            String[] tokens = line.split(" ");
            for (int i = 0; i < tokens.length; i++) {
                if (tokens[i].startsWith("size=")) {
                    return Float.parseFloat(tokens[i].substring(5));
                }
            }
            throw new EngineException("Missing BMFont face size");
        } catch (IOException e) {
            throw new EngineException("Failed to read BMFont face size", e);
        } catch (NumberFormatException e) {
            throw new EngineException("Invalid BMFont face size", e);
        } finally {
            if (reader != null) {
                try {
                    reader.close();
                } catch (IOException ignored) {
                    // ignore close failures after parse
                }
            }
        }
    }

    /**
     * Narrow batch surface used by {@link GdxFont} — begin/end/ortho/dispose only. Avoids requiring
     * the full LibGDX {@link Batch} interface in tests. Production {@link #gdxBatch()} returns the
     * underlying {@link SpriteBatch}.
     */
    interface FontBatch {
        void begin();

        void end();

        void setProjectionMatrix(Matrix4 matrix);

        void dispose();

        /** Underlying LibGDX batch for {@link BitmapFont#draw}; may be {@code null} in tests. */
        Batch gdxBatch();
    }

    /** Creates a font-owned {@link FontBatch} per {@link #createFont}. */
    interface FontBatchFactory {
        FontBatch create();
    }

    private static final class SpriteFontBatch implements FontBatch {
        static final FontBatchFactory FACTORY =
                new FontBatchFactory() {
                    @Override
                    public FontBatch create() {
                        return new SpriteFontBatch(new SpriteBatch());
                    }
                };

        private final SpriteBatch sprite;

        SpriteFontBatch(SpriteBatch sprite) {
            this.sprite = sprite;
        }

        @Override
        public void begin() {
            sprite.begin();
        }

        @Override
        public void end() {
            sprite.end();
        }

        @Override
        public void setProjectionMatrix(Matrix4 matrix) {
            sprite.setProjectionMatrix(matrix);
        }

        @Override
        public void dispose() {
            sprite.dispose();
        }

        @Override
        public Batch gdxBatch() {
            return sprite;
        }
    }

    private static final class NoopFontBatch implements FontBatch {
        static final FontBatchFactory FACTORY =
                new FontBatchFactory() {
                    @Override
                    public FontBatch create() {
                        return new NoopFontBatch();
                    }
                };

        @Override
        public void begin() {}

        @Override
        public void end() {}

        @Override
        public void setProjectionMatrix(Matrix4 matrix) {}

        @Override
        public void dispose() {}

        @Override
        public Batch gdxBatch() {
            return null;
        }
    }

    private final class GdxFont implements Font {
        private final LoadedBitmapFont delegate;
        private final FontBatch batch;
        private boolean disposed;
        private boolean batchOpen;

        GdxFont(LoadedBitmapFont delegate, FontBatch batch) {
            this.delegate = delegate;
            this.batch = batch;
        }

        @Override
        public void setColor(float r, float g, float b, float a) {
            try {
                delegate.setColor(r, g, b, a);
            } catch (RuntimeException ignored) {
                // best-effort — never fail the game
            }
        }

        @Override
        public void drawString(String text, float x, float y) {
            try {
                flushPeerDraw2d();
                applyOrtho();
                beginBatchIfNeeded();
                delegate.draw(text, x, y);
            } catch (RuntimeException ignored) {
                // best-effort — never fail the game
            }
        }

        @Override
        public void drawString(String text, float x, float y, float sizePx) {
            float oldX = delegate.getScaleX();
            float oldY = delegate.getScaleY();
            try {
                float face = delegate.faceSizePx();
                if (face > 0f && sizePx > 0f) {
                    float scale = sizePx / face;
                    delegate.setScale(scale, scale);
                }
                flushPeerDraw2d();
                applyOrtho();
                beginBatchIfNeeded();
                delegate.draw(text, x, y);
            } catch (RuntimeException ignored) {
                // best-effort — never fail the game
            } finally {
                try {
                    delegate.setScale(oldX, oldY);
                } catch (RuntimeException ignored) {
                    // best-effort restore
                }
            }
        }

        @Override
        public void drawString(String text, float x, float y, float sizePx, float maxWidth) {
            float oldX = delegate.getScaleX();
            float oldY = delegate.getScaleY();
            try {
                float face = delegate.faceSizePx();
                if (face > 0f && sizePx > 0f) {
                    float scale = sizePx / face;
                    delegate.setScale(scale, scale);
                }
                flushPeerDraw2d();
                applyOrtho();
                beginBatchIfNeeded();
                if (maxWidth < 0f) {
                    delegate.draw(text, x, y);
                } else {
                    delegate.drawTruncated(text, x, y, maxWidth);
                }
            } catch (RuntimeException ignored) {
                // best-effort — never fail the game
            } finally {
                try {
                    delegate.setScale(oldX, oldY);
                } catch (RuntimeException ignored) {
                    // best-effort restore
                }
            }
        }

        @Override
        public TextMetrics measure(String text, float sizePx) {
            if (disposed) {
                throw new EngineException("Font is disposed");
            }
            float oldX = delegate.getScaleX();
            float oldY = delegate.getScaleY();
            try {
                float face = delegate.faceSizePx();
                if (!(face > 0f) || !(sizePx > 0f)) {
                    throw new EngineException("Unusable font measure size");
                }
                float scale = sizePx / face;
                delegate.setScale(scale, scale);
                return delegate.measureGlyphs(text);
            } catch (EngineException e) {
                throw e;
            } catch (RuntimeException e) {
                throw new EngineException("Failed to measure text", e);
            } finally {
                delegate.setScale(oldX, oldY);
            }
        }

        @Override
        public void dispose() {
            if (disposed) {
                return;
            }
            disposed = true;
            try {
                flushBatch();
            } catch (RuntimeException ignored) {
                // best-effort flush before dispose
            }
            liveFonts.remove(this);
            delegate.dispose();
            batch.dispose();
        }

        void flushBatch() {
            if (!batchOpen) {
                return;
            }
            try {
                batch.end();
            } finally {
                batchOpen = false;
            }
        }

        private void flushPeerDraw2d() {
            if (flushDraw2d != null) {
                flushDraw2d.run();
            }
        }

        private void beginBatchIfNeeded() {
            if (batchOpen) {
                return;
            }
            batch.begin();
            batchOpen = true;
        }

        private void applyOrtho() {
            if (Gdx.graphics == null) {
                return;
            }
            batch.setProjectionMatrix(
                    new Matrix4()
                            .setToOrtho2D(0f, 0f, Gdx.graphics.getWidth(), Gdx.graphics.getHeight()));
        }
    }
}
