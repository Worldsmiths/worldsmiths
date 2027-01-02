package io.github.worldsmiths.core.pipeline;

import io.github.worldsmiths.core.animation.Animation;
import io.github.worldsmiths.core.particles.Particles;
import io.github.worldsmiths.core.physics.Physics;

/**
 * Shared after-{@code update} schedule for Fake and GDX pipelines: optional before-physics hook
 * (scene physics binder sync), physics {@code step}, optional after-physics hook (DYNAMIC pose
 * writeback onto local transforms), animation {@code tickAll}, optional after-animation hook
 * (scene particle binder sync), then particles {@code tickAll} (each skipped when the dependency
 * is null).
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
        return runnable(physics, animation, particles, delta, null, null);
    }

    /**
     * Same as {@link #runnable(Physics, Animation, Particles, float)} with an optional hook that
     * runs after animation and before particles (scene particle binder sync).
     */
    public static Runnable runnable(
            final Physics physics,
            final Animation animation,
            final Particles particles,
            final float delta,
            final Runnable afterAnimation) {
        return runnable(physics, animation, particles, delta, null, afterAnimation);
    }

    /**
     * Same as {@link #runnable(Physics, Animation, Particles, float, Runnable)} with an optional
     * hook that runs after {@code update} and before physics {@code step} (scene physics binder
     * sync).
     */
    public static Runnable runnable(
            final Physics physics,
            final Animation animation,
            final Particles particles,
            final float delta,
            final Runnable beforePhysics,
            final Runnable afterAnimation) {
        return runnable(
                physics, animation, particles, delta, beforePhysics, null, afterAnimation);
    }

    /**
     * Same as {@link #runnable(Physics, Animation, Particles, float, Runnable, Runnable)} with an
     * optional hook that runs after physics {@code step} (DYNAMIC local writeback).
     */
    public static Runnable runnable(
            final Physics physics,
            final Animation animation,
            final Particles particles,
            final float delta,
            final Runnable beforePhysics,
            final Runnable afterPhysics,
            final Runnable afterAnimation) {
        if (physics == null
                && animation == null
                && particles == null
                && beforePhysics == null
                && afterPhysics == null
                && afterAnimation == null) {
            return null;
        }
        return new Runnable() {
            @Override
            public void run() {
                PipelineAfterUpdate.run(
                        physics,
                        animation,
                        particles,
                        delta,
                        beforePhysics,
                        afterPhysics,
                        afterAnimation);
            }
        };
    }

    /** Advances physics → animation → particles when each dependency is non-null. */
    public static void run(
            Physics physics, Animation animation, Particles particles, float delta) {
        run(physics, animation, particles, delta, null, null);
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
        run(physics, animation, particles, delta, null, afterAnimation);
    }

    /**
     * Advances {@code beforePhysics} → physics → animation → {@code afterAnimation} → particles
     * when each dependency is non-null.
     */
    public static void run(
            Physics physics,
            Animation animation,
            Particles particles,
            float delta,
            Runnable beforePhysics,
            Runnable afterAnimation) {
        run(physics, animation, particles, delta, beforePhysics, null, afterAnimation);
    }

    /**
     * Advances {@code beforePhysics} → physics → {@code afterPhysics} → animation → {@code
     * afterAnimation} → particles when each dependency is non-null.
     */
    public static void run(
            Physics physics,
            Animation animation,
            Particles particles,
            float delta,
            Runnable beforePhysics,
            Runnable afterPhysics,
            Runnable afterAnimation) {
        if (beforePhysics != null) {
            beforePhysics.run();
        }
        if (physics != null) {
            physics.step(delta);
        }
        if (afterPhysics != null) {
            afterPhysics.run();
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
