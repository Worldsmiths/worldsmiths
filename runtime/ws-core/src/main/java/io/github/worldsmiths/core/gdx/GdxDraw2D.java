package io.github.worldsmiths.core.gdx;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Matrix4;
import io.github.worldsmiths.core.Draw2D;
import io.github.worldsmiths.core.DrawMode;
import java.util.ArrayDeque;
import java.util.Deque;

/**
 * GDX-backed {@link Draw2D} owning a {@link ShapeRenderer}. Not part of the author-facing API.
 * Games obtain this via {@link io.github.worldsmiths.core.EngineServices#draw2d()}; the host calls
 * {@link #dispose()} after author dispose. Authors must not free the bag instance themselves
 * ({@link #dispose()} is leaf-idempotent if a leftover author call still runs).
 *
 * <p>Scissor uses GL scissor test so subsequent Font / SpriteBatch draws are clipped too. Nested
 * {@link #pushScissor} intersects with the active rect. Mid-batch ShapeRenderer is flushed around
 * scissor state changes.
 */
final class GdxDraw2D implements Draw2D {
    private final ShapeRenderer shapes;
    private boolean disposed;
    private DrawMode activeMode;
    private final Deque<int[]> scissorStack = new ArrayDeque<int[]>();

    GdxDraw2D() {
        this(new ShapeRenderer());
    }

    /** Package-visible for tests that inject a fake or already-constructed renderer. */
    GdxDraw2D(ShapeRenderer shapes) {
        this.shapes = shapes;
    }

    @Override
    public void setOrtho2D(float x, float y, float width, float height) {
        shapes.setProjectionMatrix(new Matrix4().setToOrtho2D(x, y, width, height));
    }

    @Override
    public void setColor(float r, float g, float b, float a) {
        shapes.setColor(r, g, b, a);
    }

    @Override
    public void begin(DrawMode mode) {
        activeMode = mode;
        shapes.begin(toShapeType(mode));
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
    public void end() {
        shapes.end();
        activeMode = null;
    }

    @Override
    public void pushScissor(float x, float y, float width, float height) {
        withScissorChange(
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
                        Gdx.gl.glScissor(rect[0], rect[1], rect[2], rect[3]);
                    }
                });
    }

    @Override
    public void popScissor() {
        withScissorChange(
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
                            Gdx.gl.glScissor(rect[0], rect[1], rect[2], rect[3]);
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
        shapes.dispose();
    }

    private void withScissorChange(Runnable change) {
        DrawMode mode = activeMode;
        if (mode != null && shapes.isDrawing()) {
            shapes.end();
        }
        change.run();
        if (mode != null) {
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
}
