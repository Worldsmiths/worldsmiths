package io.github.worldsmiths.core.pipeline;

import io.github.worldsmiths.core.animation.Animation;
import io.github.worldsmiths.core.particles.Particles;
import io.github.worldsmiths.core.physics.Physics;

/**
 * Shared after-{@code update} schedule for Fake and GDX pipelines: physics {@code step}, then
 * animation {@code tickAll}, then an optional after-animation hook (scene particle binder sync),
 * then particles {@code tickAll} (each skipped when the dependency is null).
 */
public final class PipelineAfterUpdate {
    private PipelineAfterUpdate() {}

    /**
     * Returns a runnable that advances the after-update spine, or {@code null} when every
     * dependency is null (callers can pass that through to {@link PipelineFrameSchedule}).
     */
    public static Runnable runnable(
            final Physics physics,
            final Animation animation,
            final Particles particles,
            final float delta) {
        return runnable(physics, animation, particles, delta, null);
    }

    /**
     * Same as {@link #runnable(Physics, Animation, Particles, float)} with an optional hook that
     * runs after animation and before particles (scene binder sync).
     */
    public static Runnable runnable(
            final Physics physics,
            final Animation animation,
            final Particles particles,
            final float delta,
            final Runnable afterAnimation) {
        if (physics == null
                && animation == null
                && particles == null
                && afterAnimation == null) {
            return null;
        }
        return new Runnable() {
            @Override
            public void run() {
                PipelineAfterUpdate.run(physics, animation, particles, delta, afterAnimation);
            }
        };
    }

    /** Advances physics → animation → particles when each dependency is non-null. */
    public static void run(
            Physics physics, Animation animation, Particles particles, float delta) {
        run(physics, animation, particles, delta, null);
    }

    /**
     * Advances physics → animation → {@code afterAnimation} → particles when each dependency is
     * non-null.
     */
    public static void run(
            Physics physics,
            Animation animation,
            Particles particles,
            float delta,
            Runnable afterAnimation) {
        if (physics != null) {
            physics.step(delta);
        }
        if (animation != null) {
            animation.tickAll(delta);
        }
        if (afterAnimation != null) {
            afterAnimation.run();
        }
        if (particles != null) {
            particles.tickAll(delta);
        }
    }
}
