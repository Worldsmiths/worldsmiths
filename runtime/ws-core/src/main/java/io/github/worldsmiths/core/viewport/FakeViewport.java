package io.github.worldsmiths.core.viewport;

import io.github.worldsmiths.core.EngineException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Recording {@link Viewport} for headless tests. Captures configure / window-resize kinds and
 * computed sizes without GPU.
 */
public final class FakeViewport implements Viewport {
    private final List<Command> commands = new ArrayList<Command>();

    private ScaleMode mode;
    private int fixedLogicalWidth;
    private int fixedLogicalHeight;
    private int fixedRenderWidth;
    private int fixedRenderHeight;

    private int logicalWidth;
    private int logicalHeight;
    private int renderWidth;
    private int renderHeight;
    private PresentRect presentRect = new PresentRect(0, 0, 0, 0);

    @Override
    public void setScaleMode(ScaleMode mode) {
        if (mode == null) {
            throw new IllegalArgumentException("scale mode must be non-null");
        }
        this.mode = mode;
        commands.add(Command.setScaleMode(mode));
        reapplyIfSized();
    }

    @Override
    public ScaleMode scaleMode() {
        return mode;
    }

    @Override
    public void setLogicalResolution(int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new EngineException("logical resolution must be positive: " + width + "x" + height);
        }
        this.fixedLogicalWidth = width;
        this.fixedLogicalHeight = height;
        commands.add(Command.setLogicalResolution(width, height));
        reapplyIfSized();
    }

    @Override
    public void clearLogicalResolution() {
        this.fixedLogicalWidth = 0;
        this.fixedLogicalHeight = 0;
        commands.add(Command.of(Command.Kind.CLEAR_LOGICAL_RESOLUTION));
        reapplyIfSized();
    }

    @Override
    public void setRenderResolution(int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new EngineException("render resolution must be positive: " + width + "x" + height);
        }
        this.fixedRenderWidth = width;
        this.fixedRenderHeight = height;
        commands.add(Command.setRenderResolution(width, height));
        reapplyIfSized();
    }

    @Override
    public void clearRenderResolution() {
        this.fixedRenderWidth = 0;
        this.fixedRenderHeight = 0;
        commands.add(Command.of(Command.Kind.CLEAR_RENDER_RESOLUTION));
        reapplyIfSized();
    }

    @Override
    public boolean hasFixedRenderResolution() {
        return fixedRenderWidth > 0 && fixedRenderHeight > 0;
    }

    @Override
    public void onWindowResize(int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        apply(width, height);
        commands.add(
                Command.windowResize(
                        width,
                        height,
                        logicalWidth,
                        logicalHeight,
                        renderWidth,
                        renderHeight,
                        presentRect));
    }

    @Override
    public int logicalWidth() {
        return logicalWidth;
    }

    @Override
    public int logicalHeight() {
        return logicalHeight;
    }

    @Override
    public int renderWidth() {
        return renderWidth;
    }

    @Override
    public int renderHeight() {
        return renderHeight;
    }

    @Override
    public PresentRect presentRect() {
        return presentRect;
    }

    @Override
    public boolean windowToContent(float windowX, float windowY, float[] outXy) {
        if (outXy == null || outXy.length < 2) {
            throw new IllegalArgumentException("outXy must hold at least 2 floats");
        }
        if (presentRect.width <= 0 || presentRect.height <= 0) {
            return false;
        }
        if (!presentRect.contains(windowX, windowY)) {
            return false;
        }
        float u = (windowX - presentRect.x) / (float) presentRect.width;
        float v = (windowY - presentRect.y) / (float) presentRect.height;
        outXy[0] = u * logicalWidth;
        outXy[1] = v * logicalHeight;
        return true;
    }

    public List<Command> commands() {
        return Collections.unmodifiableList(commands);
    }

    public void clear() {
        commands.clear();
    }

    private int windowWidth;
    private int windowHeight;

    private void reapplyIfSized() {
        if (windowWidth > 0 && windowHeight > 0) {
            apply(windowWidth, windowHeight);
        }
    }

    private void apply(int width, int height) {
        windowWidth = width;
        windowHeight = height;
        ViewportPolicy policy =
                ViewportCalculator.calculate(
                        width,
                        height,
                        mode,
                        fixedLogicalWidth,
                        fixedLogicalHeight,
                        fixedRenderWidth,
                        fixedRenderHeight);
        logicalWidth = policy.logicalWidth;
        logicalHeight = policy.logicalHeight;
        renderWidth = policy.renderWidth;
        renderHeight = policy.renderHeight;
        presentRect = policy.presentRect;
    }

    /** One recorded viewport call. */
    public static final class Command {
        public enum Kind {
            SET_SCALE_MODE,
            SET_LOGICAL_RESOLUTION,
            CLEAR_LOGICAL_RESOLUTION,
            SET_RENDER_RESOLUTION,
            CLEAR_RENDER_RESOLUTION,
            WINDOW_RESIZE
        }

        public final Kind kind;
        public final ScaleMode mode;
        public final int width;
        public final int height;
        public final int logicalWidth;
        public final int logicalHeight;
        public final int renderWidth;
        public final int renderHeight;
        public final PresentRect presentRect;

        private Command(
                Kind kind,
                ScaleMode mode,
                int width,
                int height,
                int logicalWidth,
                int logicalHeight,
                int renderWidth,
                int renderHeight,
                PresentRect presentRect) {
            this.kind = kind;
            this.mode = mode;
            this.width = width;
            this.height = height;
            this.logicalWidth = logicalWidth;
            this.logicalHeight = logicalHeight;
            this.renderWidth = renderWidth;
            this.renderHeight = renderHeight;
            this.presentRect = presentRect;
        }

        static Command of(Kind kind) {
            return new Command(kind, null, 0, 0, 0, 0, 0, 0, null);
        }

        static Command setScaleMode(ScaleMode mode) {
            return new Command(Kind.SET_SCALE_MODE, mode, 0, 0, 0, 0, 0, 0, null);
        }

        static Command setLogicalResolution(int width, int height) {
            return new Command(Kind.SET_LOGICAL_RESOLUTION, null, width, height, 0, 0, 0, 0, null);
        }

        static Command setRenderResolution(int width, int height) {
            return new Command(Kind.SET_RENDER_RESOLUTION, null, width, height, 0, 0, 0, 0, null);
        }

        static Command windowResize(
                int windowWidth,
                int windowHeight,
                int logicalWidth,
                int logicalHeight,
                int renderWidth,
                int renderHeight,
                PresentRect presentRect) {
            return new Command(
                    Kind.WINDOW_RESIZE,
                    null,
                    windowWidth,
                    windowHeight,
                    logicalWidth,
                    logicalHeight,
                    renderWidth,
                    renderHeight,
                    presentRect);
        }
    }
}
