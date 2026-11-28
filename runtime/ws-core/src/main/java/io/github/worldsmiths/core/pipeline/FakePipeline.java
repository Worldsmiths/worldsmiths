package io.github.worldsmiths.core.pipeline;

import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.WorldsmithsGame;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Recording {@link Pipeline} for headless tests. Captures ordered pass/post/resize kinds without
 * touching GL.
 */
public final class FakePipeline implements Pipeline {
    private final List<Command> commands = new ArrayList<Command>();
    private final List<PipelineHook> afterPostHooks = new ArrayList<PipelineHook>();
    private boolean stockTintEnabled;
    private boolean forceStockTintConfigureFailure;

    @Override
    public void setStockTint(float r, float g, float b, float a) {
        if (forceStockTintConfigureFailure) {
            throw new EngineException("Fake stock tint configure forced to fail");
        }
        stockTintEnabled = true;
        commands.add(Command.stockTint(r, g, b, a));
    }

    /**
     * Test seam for later fail-closed AC: when true, the next {@link #setStockTint} throws {@link
     * EngineException} and enable does not stick.
     */
    public void forceStockTintConfigureFailure(boolean force) {
        this.forceStockTintConfigureFailure = force;
    }

    @Override
    public void addHook(PipelineStage stage, PipelineHook hook) {
        if (hook == null) {
            throw new IllegalArgumentException("hook must be non-null");
        }
        if (stage == PipelineStage.AFTER_POST) {
            afterPostHooks.add(hook);
        }
    }

    @Override
    public void runFrame(WorldsmithsGame game, float delta) {
        if (game == null) {
            throw new IllegalArgumentException("game must be non-null");
        }
        game.update(delta);
        commands.add(Command.of(Command.Kind.PASS_WORLD));
        game.render();
        if (stockTintEnabled) {
            commands.add(Command.of(Command.Kind.POST_TINT));
        }
        commands.add(Command.of(Command.Kind.PASS_OVERLAY));
        PipelineContext context = new FrameContext(delta);
        for (int i = 0; i < afterPostHooks.size(); i++) {
            afterPostHooks.get(i).invoke(context);
        }
    }

    @Override
    public void onResize(int width, int height) {
        commands.add(Command.resizeRecreate(width, height));
    }

    public List<Command> commands() {
        return Collections.unmodifiableList(commands);
    }

    public void clear() {
        commands.clear();
    }

    public boolean stockTintEnabled() {
        return stockTintEnabled;
    }

    private static final class FrameContext implements PipelineContext {
        private final float delta;

        FrameContext(float delta) {
            this.delta = delta;
        }

        @Override
        public float delta() {
            return delta;
        }
    }

    /** One recorded pipeline call. */
    public static final class Command {
        public enum Kind {
            SET_STOCK_TINT,
            PASS_WORLD,
            POST_TINT,
            PASS_OVERLAY,
            RESIZE_RECREATE
        }

        public final Kind kind;
        public final float r;
        public final float g;
        public final float b;
        public final float a;
        public final int width;
        public final int height;

        private Command(Kind kind, float r, float g, float b, float a, int width, int height) {
            this.kind = kind;
            this.r = r;
            this.g = g;
            this.b = b;
            this.a = a;
            this.width = width;
            this.height = height;
        }

        static Command of(Kind kind) {
            return new Command(kind, 0f, 0f, 0f, 0f, 0, 0);
        }

        static Command stockTint(float r, float g, float b, float a) {
            return new Command(Kind.SET_STOCK_TINT, r, g, b, a, 0, 0);
        }

        static Command resizeRecreate(int width, int height) {
            return new Command(Kind.RESIZE_RECREATE, 0f, 0f, 0f, 0f, width, height);
        }
    }
}
