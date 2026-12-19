package io.github.worldsmiths.core.viewport;

import io.github.worldsmiths.core.EngineServices;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Recording {@link Viewport} for headless tests. Delegates policy / apply / remap to {@link
 * DefaultViewport}; captures configure / window-resize kinds and computed sizes without GPU.
 */
public final class FakeViewport implements Viewport {
    private final DefaultViewport delegate = new DefaultViewport();
    private final List<Command> commands = new ArrayList<Command>();

    @Override
    public void setScaleMode(ScaleMode mode) {
        delegate.setScaleMode(mode);
        commands.add(Command.setScaleMode(mode));
    }

    @Override
    public ScaleMode scaleMode() {
        return delegate.scaleMode();
    }

    @Override
    public void setLogicalResolution(int width, int height) {
        delegate.setLogicalResolution(width, height);
        commands.add(Command.setLogicalResolution(width, height));
    }

    @Override
    public void clearLogicalResolution() {
        delegate.clearLogicalResolution();
        commands.add(Command.of(Command.Kind.CLEAR_LOGICAL_RESOLUTION));
    }

    @Override
    public void setRenderResolution(int width, int height) {
        delegate.setRenderResolution(width, height);
        commands.add(Command.setRenderResolution(width, height));
    }

    @Override
    public void clearRenderResolution() {
        delegate.clearRenderResolution();
        commands.add(Command.of(Command.Kind.CLEAR_RENDER_RESOLUTION));
    }

    @Override
    public boolean hasFixedRenderResolution() {
        return delegate.hasFixedRenderResolution();
    }

    @Override
    public void onWindowResize(int width, int height) {
        if (width <= 0 || height <= 0) {
            return;
        }
        delegate.onWindowResize(width, height);
        commands.add(
                Command.windowResize(
                        width,
                        height,
                        delegate.logicalWidth(),
                        delegate.logicalHeight(),
                        delegate.renderWidth(),
                        delegate.renderHeight(),
                        delegate.presentRect()));
    }

    @Override
    public int logicalWidth() {
        return delegate.logicalWidth();
    }

    @Override
    public int logicalHeight() {
        return delegate.logicalHeight();
    }

    @Override
    public int renderWidth() {
        return delegate.renderWidth();
    }

    @Override
    public int renderHeight() {
        return delegate.renderHeight();
    }

    @Override
    public PresentRect presentRect() {
        return delegate.presentRect();
    }

    @Override
    public boolean windowToContent(float windowX, float windowY, float[] outXy) {
        return delegate.windowToContent(windowX, windowY, outXy);
    }

    @Override
    public boolean contentToWindow(float contentX, float contentY, float[] outXy) {
        return delegate.contentToWindow(contentX, contentY, outXy);
    }

    public void bindCameraServices(EngineServices cameraServices) {
        delegate.bindCameraServices(cameraServices);
    }

    @Override
    public boolean windowToWorld2D(float windowX, float windowY, float[] outXy) {
        return delegate.windowToWorld2D(windowX, windowY, outXy);
    }

    public List<Command> commands() {
        return Collections.unmodifiableList(commands);
    }

    public void clear() {
        commands.clear();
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
