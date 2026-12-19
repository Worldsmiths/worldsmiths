package io.github.worldsmiths.core.gdx;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.HdpiUtils;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Matrix4;
import io.github.worldsmiths.core.Camera2DProjection;
import io.github.worldsmiths.core.Camera2DView;
import io.github.worldsmiths.core.Draw2D;
import io.github.worldsmiths.core.DrawMode;
import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.NineSlice;
import java.util.ArrayDeque;
import java.util.Deque;

/**
 * GDX-backed {@link Draw2D} owning a {@link ShapeRenderer} and a {@link SpriteBatch} for textured
 * rects. Not part of the author-facing API.
 * Games obtain this via {@link io.github.worldsmiths.core.EngineServices#draw2d()}; the host calls
 * {@link #dispose()} after author dispose. Authors must not free the bag instance themselves
 * ({@link #dispose()} is leaf-idempotent if a leftover author call still runs).
 *
 * <p>Scissor uses GL scissor test so subsequent Font / SpriteBatch draws are clipped too.
 * Logical HDPI converts the rect through {@link HdpiUtils} so the clip matches the logical
 * viewport when the backbuffer scale is not 1. Nested
 * {@link #pushScissor} intersects with the active rect. Mid-batch ShapeRenderer is flushed around
 * scissor state changes. Textured rects resolve through the bag {@link GdxTextures} cache and
 * flush an open ShapeRenderer batch around the sprite blit. Consecutive same-texture blits keep
 * the SpriteBatch open; it flushes on texture switch, scissor, shapes, {@link #setOrtho2D} /
 * {@link #applyCamera2D}, {@link #end}, dispose, and host pass end.
 */
final class GdxDraw2D implements Draw2D {
    private final ShapeRenderer shapes;
    private final SpriteBlitter sprites;
    private final GdxTextures textures;
    private final Matrix4 projection = new Matrix4();
    private float colorR = 1f;
    private float colorG = 1f;
    private float colorB = 1f;
    private float colorA = 1f;
    private boolean disposed;
    private DrawMode activeMode;
    private boolean spritesDrawing;
    private String openTexturePath;
    private Runnable flushFonts;
    private EngineServices cameraServices;
    private final Deque<int[]> scissorStack = new ArrayDeque<int[]>();

    /** Production path: owns ShapeRenderer + SpriteBatch and resolves via {@code textures}. */
    GdxDraw2D(GdxTextures textures) {
        this(new ShapeRenderer(), new GdxSpriteBlitter(new SpriteBatch()), textures);
    }

    /** Package-visible for tests that inject a fake or already-constructed renderer. */
    GdxDraw2D(ShapeRenderer shapes) {
        this(shapes, null, null);
    }

    /** Package-visible for headless tests that inject a recording sprite blit. */
    GdxDraw2D(ShapeRenderer shapes, SpriteBlitter sprites, GdxTextures textures) {
        this.shapes = shapes;
        this.sprites = sprites;
        this.textures = textures;
    }

    /** Package-visible bag wiring: Draw2D GPU work must submit leftover Font batches first. */
    void bindFlushFonts(Runnable flushFonts) {
        this.flushFonts = flushFonts;
    }

    @Override
    public void setOrtho2D(float x, float y, float width, float height) {
        flushFonts();
        flushSprites();
        projection.setToOrtho2D(x, y, width, height);
        if (shapes != null) {
            shapes.setProjectionMatrix(projection);
        }
    }

    void bindCameraServices(EngineServices cameraServices) {
        this.cameraServices = cameraServices;
    }

    @Override
    public void applyCamera2D() {
        float logicalW = 0f;
        float logicalH = 0f;
        Camera2DView view = Camera2DView.IDENTITY;
        if (cameraServices != null) {
            int vw = cameraServices.viewport().logicalWidth();
            int vh = cameraServices.viewport().logicalHeight();
            logicalW =
                    vw > 0
                            ? vw
                            : (Gdx.graphics != null
                                    ? Gdx.graphics.getWidth()
                                    : cameraServices.graphics().getWidth());
            logicalH =
                    vh > 0
                            ? vh
                            : (Gdx.graphics != null
                                    ? Gdx.graphics.getHeight()
                                    : cameraServices.graphics().getHeight());
            view = cameraServices.worldCamera2D();
        }
        Camera2DProjection world = Camera2DProjection.of(view, logicalW, logicalH);
        setOrtho2D(world.x, world.y, world.width, world.height);
    }

    @Override
    public void setColor(float r, float g, float b, float a) {
        colorR = r;
        colorG = g;
        colorB = b;
        colorA = a;
        if (shapes != null) {
            shapes.setColor(r, g, b, a);
        }
    }

    @Override
    public void begin(DrawMode mode) {
        flushFonts();
        flushSprites();
        activeMode = mode;
        if (shapes != null) {
            shapes.begin(toShapeType(mode));
        }
    }

    @Override
    public void line(float x1, float y1, float x2, float y2) {
        shapes.line(x1, y1, x2, y2);
    }

    @Override
    public void rect(float x, float y, float width, float height) {
        shapes.rect(x, y, width, height);
    }

    @Override
    public void texturedRect(String internalPath, float x, float y, float width, float height) {
        if (textures == null) {
            throw new EngineException("Draw2D textures are not wired");
        }
        final Texture texture = textures.require(internalPath);
        flushFonts();
        withFlushedShapes(
                new Runnable() {
                    @Override
                    public void run() {
                        ensureSpriteBatch(internalPath);
                        sprites.setColor(colorR, colorG, colorB, colorA);
                        sprites.draw(texture, x, y, width, height);
                    }
                });
    }

    @Override
    public void texturedRect(
            String internalPath,
            float x,
            float y,
            float width,
            float height,
            float srcX,
            float srcY,
            float srcWidth,
            float srcHeight) {
        if (textures == null) {
            throw new EngineException("Draw2D textures are not wired");
        }
        final Texture texture = textures.require(internalPath);
        flushFonts();
        final int regionX = Math.round(srcX);
        final int regionY = Math.round(srcY);
        final int regionWidth = Math.round(srcWidth);
        final int regionHeight = Math.round(srcHeight);
        withFlushedShapes(
                new Runnable() {
                    @Override
                    public void run() {
                        ensureSpriteBatch(internalPath);
                        sprites.setColor(colorR, colorG, colorB, colorA);
                        sprites.draw(
                                texture,
                                x,
                                y,
                                width,
                                height,
                                regionX,
                                regionY,
                                regionWidth,
                                regionHeight);
                    }
                });
    }

    @Override
    public void nineSlice(
            String internalPath,
            float x,
            float y,
            float width,
            float height,
            float left,
            float right,
            float top,
            float bottom) {
        if (textures == null) {
            throw new EngineException("Draw2D textures are not wired");
        }
        GdxTextures.LoadedTexture loaded = textures.requireLoaded(internalPath);
        NineSlice.paint(
                this,
                internalPath,
                x,
                y,
                width,
                height,
                left,
                right,
                top,
                bottom,
                loaded.width(),
                loaded.height());
    }

    @Override
    public void end() {
        flushFonts();
        flushSprites();
        if (shapes != null) {
            shapes.end();
        }
        activeMode = null;
    }

    @Override
    public void pushScissor(float x, float y, float width, float height) {
        flushFonts();
        flushSprites();
        withFlushedShapes(
                new Runnable() {
                    @Override
                    public void run() {
                        int[] rect =
                                new int[] {
                                    Math.round(x),
                                    Math.round(y),
                                    Math.max(0, Math.round(width)),
                                    Math.max(0, Math.round(height))
                                };
                        if (!scissorStack.isEmpty()) {
                            rect = intersect(scissorStack.peek(), rect);
                        }
                        scissorStack.push(rect);
                        Gdx.gl.glEnable(GL20.GL_SCISSOR_TEST);
                        HdpiUtils.glScissor(rect[0], rect[1], rect[2], rect[3]);
                    }
                });
    }

    @Override
    public void popScissor() {
        flushFonts();
        flushSprites();
        withFlushedShapes(
                new Runnable() {
                    @Override
                    public void run() {
                        if (!scissorStack.isEmpty()) {
                            scissorStack.pop();
                        }
                        if (scissorStack.isEmpty()) {
                            Gdx.gl.glDisable(GL20.GL_SCISSOR_TEST);
                        } else {
                            int[] rect = scissorStack.peek();
                            HdpiUtils.glScissor(rect[0], rect[1], rect[2], rect[3]);
                        }
                    }
                });
    }

    @Override
    public void dispose() {
        if (disposed) {
            return;
        }
        disposed = true;
        flushFonts();
        if (shapes != null) {
            shapes.dispose();
        }
        flushSprites();
        if (sprites != null) {
            sprites.dispose();
        }
    }

    private void flushFonts() {
        if (flushFonts != null) {
            flushFonts.run();
        }
    }

    private void ensureSpriteBatch(String internalPath) {
        if (spritesDrawing
                && openTexturePath != null
                && !openTexturePath.equals(internalPath)) {
            flushSprites();
        }
        if (!spritesDrawing) {
            sprites.setProjectionMatrix(projection);
            sprites.begin();
            spritesDrawing = true;
            openTexturePath = internalPath;
        }
    }

    /** Ends an open textured SpriteBatch. Package-visible for host pass-end flush. */
    void flushSprites() {
        if (!spritesDrawing || sprites == null) {
            spritesDrawing = false;
            openTexturePath = null;
            return;
        }
        sprites.end();
        spritesDrawing = false;
        openTexturePath = null;
    }

    private void withFlushedShapes(Runnable change) {
        DrawMode mode = activeMode;
        if (mode != null && shapes != null && shapes.isDrawing()) {
            shapes.end();
        }
        change.run();
        if (mode != null && shapes != null) {
            shapes.begin(toShapeType(mode));
        }
    }

    private static int[] intersect(int[] a, int[] b) {
        int x1 = Math.max(a[0], b[0]);
        int y1 = Math.max(a[1], b[1]);
        int x2 = Math.min(a[0] + a[2], b[0] + b[2]);
        int y2 = Math.min(a[1] + a[3], b[1] + b[3]);
        int w = Math.max(0, x2 - x1);
        int h = Math.max(0, y2 - y1);
        return new int[] {x1, y1, w, h};
    }

    private static ShapeRenderer.ShapeType toShapeType(DrawMode mode) {
        if (mode == DrawMode.FILLED) {
            return ShapeRenderer.ShapeType.Filled;
        }
        return ShapeRenderer.ShapeType.Line;
    }

    /** Narrow SpriteBatch surface so tests avoid constructing a live GL SpriteBatch. */
    interface SpriteBlitter {
        void setProjectionMatrix(Matrix4 matrix);

        void begin();

        void setColor(float r, float g, float b, float a);

        void draw(Texture texture, float x, float y, float width, float height);

        void draw(
                Texture texture,
                float x,
                float y,
                float width,
                float height,
                int srcX,
                int srcY,
                int srcWidth,
                int srcHeight);

        void end();

        void dispose();
    }

    private static final class GdxSpriteBlitter implements SpriteBlitter {
        private final SpriteBatch batch;

        GdxSpriteBlitter(SpriteBatch batch) {
            this.batch = batch;
        }

        @Override
        public void setProjectionMatrix(Matrix4 matrix) {
            batch.setProjectionMatrix(matrix);
        }

        @Override
        public void begin() {
            batch.begin();
        }

        @Override
        public void setColor(float r, float g, float b, float a) {
            batch.setColor(r, g, b, a);
        }

        @Override
        public void draw(Texture texture, float x, float y, float width, float height) {
            batch.draw(texture, x, y, width, height);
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
            batch.draw(texture, x, y, width, height, srcX, srcY, srcWidth, srcHeight, false, false);
        }

        @Override
        public void end() {
            batch.end();
        }

        @Override
        public void dispose() {
            batch.dispose();
        }
    }
}
