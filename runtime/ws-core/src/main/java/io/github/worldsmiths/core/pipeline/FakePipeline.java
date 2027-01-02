package io.github.worldsmiths.core.pipeline;

import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.WorldsmithsGame;
import io.github.worldsmiths.core.animation.Animation;
import io.github.worldsmiths.core.particles.Particles;
import io.github.worldsmiths.core.physics.Physics;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Recording {@link Pipeline} for headless tests. Captures ordered pass/post/resize kinds without
 * touching GL. <strong>Breaking (05d / migrate from 05b):</strong> {@link #onResize} / {@link
 * Command.Kind#RESIZE_RECREATE} dimensions are the policy <em>render</em> target size (not always
 * the window). When constructed with {@link Physics} / {@link Animation} / {@link Particles}, runs
 * the optional before-physics hook, then physics, optional after-physics writeback, animation,
 * optional after-animation hook, then particles after {@code update} via {@link
 * PipelineAfterUpdate} and {@link PipelineFrameSchedule}.
 */
public final class FakePipeline implements Pipeline {
    private final List<Command> commands = new ArrayList<Command>();
    private final List<PipelineHook> afterPostHooks = new ArrayList<PipelineHook>();
    private final Physics physics;
    private final Animation animation;
    private final Particles particles;
    private final Runnable beforePhysics;
    private final Runnable afterPhysics;
    private final Runnable afterAnimation;
    private boolean stockTintEnabled;
    private boolean forceStockTintConfigureFailure;

    public FakePipeline() {
        this(null, null, null, null);
    }

    public FakePipeline(Particles particles) {
        this(null, null, particles, null);
    }

    public FakePipeline(Physics physics, Particles particles) {
        this(physics, null, particles, null);
    }

    public FakePipeline(Physics physics, Animation animation, Particles particles) {
        this(physics, animation, particles, null);
    }

    public FakePipeline(
            Physics physics, Animation animation, Particles particles, Runnable afterAnimation) {
        this(physics, animation, particles, null, afterAnimation);
    }

    public FakePipeline(
            Physics physics,
            Animation animation,
            Particles particles,
            Runnable beforePhysics,
            Runnable afterAnimation) {
        this(physics, animation, particles, beforePhysics, null, afterAnimation);
    }

    public FakePipeline(
            Physics physics,
            Animation animation,
            Particles particles,
            Runnable beforePhysics,
            Runnable afterPhysics,
            Runnable afterAnimation) {
        this.physics = physics;
        this.animation = animation;
        this.particles = particles;
        this.beforePhysics = beforePhysics;
        this.afterPhysics = afterPhysics;
        this.afterAnimation = afterAnimation;
    }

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
    public void runFrame(WorldsmithsGame game, float delta, Runnable worldPassExtra) {
        final Particles drawTarget = particles;
        PipelineFrameSchedule.run(
                game,
                delta,
                worldPassExtra,
                stockTintEnabled,
                PipelineAfterUpdate.runnable(
                        physics,
                        animation,
                        particles,
                        delta,
                        beforePhysics,
                        afterPhysics,
                        afterAnimation),
                new Runnable() {
                    @Override
                    public void run() {
                        commands.add(Command.of(Command.Kind.PASS_WORLD));
                    }
                },
                drawTarget == null
                        ? null
                        : new Runnable() {
                            @Override
                            public void run() {
                                drawTarget.drawWorld();
                            }
                        },
                new Runnable() {
                    @Override
                    public void run() {
                        commands.add(Command.of(Command.Kind.POST_TINT));
                    }
                },
                new Runnable() {
                    @Override
                    public void run() {
                        commands.add(Command.of(Command.Kind.PASS_OVERLAY));
                    }
                },
                drawTarget == null
                        ? null
                        : new Runnable() {
                            @Override
                            public void run() {
                                drawTarget.drawOverlay();
                            }
                        },
                afterPostHooks);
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
