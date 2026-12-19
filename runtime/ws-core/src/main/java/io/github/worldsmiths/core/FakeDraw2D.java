package io.github.worldsmiths.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;

/**
 * Recording {@link Draw2D} for headless tests. Captures projection, color, and draw commands without
 * touching GL.
 */
public final class FakeDraw2D implements Draw2D {
    private float orthoX = Float.NaN;
    private float orthoY = Float.NaN;
    private float orthoWidth = Float.NaN;
    private float orthoHeight = Float.NaN;
    private float colorR = 1f;
    private float colorG = 1f;
    private float colorB = 1f;
    private float colorA = 1f;
    private DrawMode activeMode;
    private boolean disposed;
    private final List<Command> commands = new ArrayList<Command>();
    private final Deque<float[]> scissorStack = new ArrayDeque<float[]>();
    private Textures textures;
    private EngineServices cameraServices;

    @Override
    public void setOrtho2D(float x, float y, float width, float height) {
        orthoX = x;
        orthoY = y;
        orthoWidth = width;
        orthoHeight = height;
        commands.add(Command.ortho(x, y, width, height));
    }

    /** Bag wiring so {@link #applyCamera2D} reads the resolved scene camera. */
    public void bindCameraServices(EngineServices cameraServices) {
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
            logicalW = vw > 0 ? vw : cameraServices.graphics().getWidth();
            logicalH = vh > 0 ? vh : cameraServices.graphics().getHeight();
            view = cameraServices.worldCamera2D();
        }
        Camera2DProjection projection = Camera2DProjection.of(view, logicalW, logicalH);
        setOrtho2D(projection.x, projection.y, projection.width, projection.height);
    }

    @Override
    public void setColor(float r, float g, float b, float a) {
        colorR = r;
        colorG = g;
        colorB = b;
        colorA = a;
        commands.add(Command.color(r, g, b, a));
    }

    @Override
    public void begin(DrawMode mode) {
        activeMode = mode;
        commands.add(Command.begin(mode));
    }

    @Override
    public void line(float x1, float y1, float x2, float y2) {
        commands.add(Command.line(x1, y1, x2, y2, colorR, colorG, colorB, colorA));
    }

    @Override
    public void rect(float x, float y, float width, float height) {
        commands.add(Command.rect(x, y, width, height, colorR, colorG, colorB, colorA));
    }

    /** Bag wiring: {@link #texturedRect} resolves paths through this cache. */
    public void bindTextures(Textures textures) {
        this.textures = textures;
    }

    @Override
    public void texturedRect(String internalPath, float x, float y, float width, float height) {
        if (textures == null) {
            throw new EngineException("Draw2D textures are not wired");
        }
        textures.resolve(internalPath);
        commands.add(
                Command.texturedRect(
                        internalPath, x, y, width, height, colorR, colorG, colorB, colorA));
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
        textures.resolve(internalPath);
        commands.add(
                Command.texturedRegion(
                        internalPath,
                        x,
                        y,
                        width,
                        height,
                        srcX,
                        srcY,
                        srcWidth,
                        srcHeight,
                        colorR,
                        colorG,
                        colorB,
                        colorA));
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
        if (!(textures instanceof FakeTextures)) {
            throw new EngineException("FakeDraw2D nineSlice requires FakeTextures");
        }
        FakeTextures fakeTextures = (FakeTextures) textures;
        fakeTextures.resolve(internalPath);
        float textureWidth = fakeTextures.textureWidth(internalPath);
        float textureHeight = fakeTextures.textureHeight(internalPath);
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
                textureWidth,
                textureHeight);
    }

    @Override
    public void end() {
        activeMode = null;
        commands.add(Command.end());
    }

    @Override
    public void pushScissor(float x, float y, float width, float height) {
        float[] rect = new float[] {x, y, width, height};
        if (!scissorStack.isEmpty()) {
            float[] cur = scissorStack.peek();
            rect = intersect(cur, rect);
        }
        scissorStack.push(rect);
        commands.add(Command.pushScissor(x, y, width, height));
    }

    @Override
    public void popScissor() {
        if (!scissorStack.isEmpty()) {
            scissorStack.pop();
        }
        commands.add(Command.popScissor());
    }

    @Override
    public void dispose() {
        disposed = true;
        commands.add(Command.dispose());
    }

    public float lastOrthoX() {
        return orthoX;
    }

    public float lastOrthoY() {
        return orthoY;
    }

    public float lastOrthoWidth() {
        return orthoWidth;
    }

    public float lastOrthoHeight() {
        return orthoHeight;
    }

    public boolean disposed() {
        return disposed;
    }

    /** DrawMode of the open batch, or {@code null} when not between begin/end. */
    public DrawMode activeMode() {
        return activeMode;
    }

    public List<Command> commands() {
        return Collections.unmodifiableList(commands);
    }

    /** Active scissor X, or {@link Float#NaN} when cleared. */
    public float currentScissorX() {
        return scissorStack.isEmpty() ? Float.NaN : scissorStack.peek()[0];
    }

    /** Active scissor Y, or {@link Float#NaN} when cleared. */
    public float currentScissorY() {
        return scissorStack.isEmpty() ? Float.NaN : scissorStack.peek()[1];
    }

    /** Active scissor width, or {@link Float#NaN} when cleared. */
    public float currentScissorWidth() {
        return scissorStack.isEmpty() ? Float.NaN : scissorStack.peek()[2];
    }

    /** Active scissor height, or {@link Float#NaN} when cleared. */
    public float currentScissorHeight() {
        return scissorStack.isEmpty() ? Float.NaN : scissorStack.peek()[3];
    }

    public void clear() {
        commands.clear();
        scissorStack.clear();
        activeMode = null;
        orthoX = Float.NaN;
        orthoY = Float.NaN;
        orthoWidth = Float.NaN;
        orthoHeight = Float.NaN;
        colorR = 1f;
        colorG = 1f;
        colorB = 1f;
        colorA = 1f;
        disposed = false;
    }

    private static float[] intersect(float[] a, float[] b) {
        float x1 = Math.max(a[0], b[0]);
        float y1 = Math.max(a[1], b[1]);
        float x2 = Math.min(a[0] + a[2], b[0] + b[2]);
        float y2 = Math.min(a[1] + a[3], b[1] + b[3]);
        float w = Math.max(0f, x2 - x1);
        float h = Math.max(0f, y2 - y1);
        return new float[] {x1, y1, w, h};
    }

    /** One recorded Draw2D call. */
    public static final class Command {
        public enum Kind {
            ORTHO,
            COLOR,
            BEGIN,
            LINE,
            RECT,
            END,
            PUSH_SCISSOR,
            POP_SCISSOR,
            DISPOSE,
            TEXTURED_RECT,
            TEXTURED_REGION
        }

        public final Kind kind;
        public final DrawMode mode;
        /** LINE: x1; ORTHO/RECT/TEXTURED_RECT/TEXTURED_REGION: x. */
        public final float x1;
        /** LINE: y1; ORTHO/RECT/TEXTURED_RECT/TEXTURED_REGION: y. */
        public final float y1;
        /** LINE: x2; ORTHO/RECT/TEXTURED_RECT/TEXTURED_REGION: width. */
        public final float x2;
        /** LINE: y2; ORTHO/RECT/TEXTURED_RECT/TEXTURED_REGION: height. */
        public final float y2;
        public final float r;
        public final float g;
        public final float b;
        public final float alpha;
        /** TEXTURED_RECT / TEXTURED_REGION internal path; {@code null} for other kinds. */
        public final String path;
        /** TEXTURED_REGION source texel X; {@code 0} for other kinds. */
        public final float srcX;
        /** TEXTURED_REGION source texel Y; {@code 0} for other kinds. */
        public final float srcY;
        /** TEXTURED_REGION source texel width; {@code 0} for other kinds. */
        public final float srcWidth;
        /** TEXTURED_REGION source texel height; {@code 0} for other kinds. */
        public final float srcHeight;

        private Command(
                Kind kind,
                DrawMode mode,
                float x1,
                float y1,
                float x2,
                float y2,
                float r,
                float g,
                float b,
                float alpha,
                String path) {
            this(kind, mode, x1, y1, x2, y2, r, g, b, alpha, path, 0f, 0f, 0f, 0f);
        }

        private Command(
                Kind kind,
                DrawMode mode,
                float x1,
                float y1,
                float x2,
                float y2,
                float r,
                float g,
                float b,
                float alpha,
                String path,
                float srcX,
                float srcY,
                float srcWidth,
                float srcHeight) {
            this.kind = kind;
            this.mode = mode;
            this.x1 = x1;
            this.y1 = y1;
            this.x2 = x2;
            this.y2 = y2;
            this.r = r;
            this.g = g;
            this.b = b;
            this.alpha = alpha;
            this.path = path;
            this.srcX = srcX;
            this.srcY = srcY;
            this.srcWidth = srcWidth;
            this.srcHeight = srcHeight;
        }

        static Command ortho(float x, float y, float width, float height) {
            return new Command(Kind.ORTHO, null, x, y, width, height, 0f, 0f, 0f, 0f, null);
        }

        static Command color(float r, float g, float b, float a) {
            return new Command(Kind.COLOR, null, 0f, 0f, 0f, 0f, r, g, b, a, null);
        }

        static Command begin(DrawMode mode) {
            return new Command(Kind.BEGIN, mode, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, null);
        }

        static Command line(float x1, float y1, float x2, float y2, float r, float g, float b, float a) {
            return new Command(Kind.LINE, null, x1, y1, x2, y2, r, g, b, a, null);
        }

        static Command rect(
                float x, float y, float width, float height, float r, float g, float b, float a) {
            return new Command(Kind.RECT, null, x, y, width, height, r, g, b, a, null);
        }

        static Command texturedRect(
                String path,
                float x,
                float y,
                float width,
                float height,
                float r,
                float g,
                float b,
                float a) {
            return new Command(Kind.TEXTURED_RECT, null, x, y, width, height, r, g, b, a, path);
        }

        static Command texturedRegion(
                String path,
                float x,
                float y,
                float width,
                float height,
                float srcX,
                float srcY,
                float srcWidth,
                float srcHeight,
                float r,
                float g,
                float b,
                float a) {
            return new Command(
                    Kind.TEXTURED_REGION,
                    null,
                    x,
                    y,
                    width,
                    height,
                    r,
                    g,
                    b,
                    a,
                    path,
                    srcX,
                    srcY,
                    srcWidth,
                    srcHeight);
        }

        static Command end() {
            return new Command(Kind.END, null, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, null);
        }

        /** PUSH_SCISSOR: x1/y1 = origin, x2/y2 = width/height (requested rect). */
        static Command pushScissor(float x, float y, float width, float height) {
            return new Command(Kind.PUSH_SCISSOR, null, x, y, width, height, 0f, 0f, 0f, 0f, null);
        }

        static Command popScissor() {
            return new Command(Kind.POP_SCISSOR, null, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, null);
        }

        static Command dispose() {
            return new Command(Kind.DISPOSE, null, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, null);
        }
    }
}
