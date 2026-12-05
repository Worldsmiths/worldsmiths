package io.github.worldsmiths.core.animation;

/**
 * Handle for one live tween or keyed play. {@link #stop()} leaves mid-value and is safe to call
 * more than once.
 */
public interface AnimationHandle {

    /** Stop writeback; leaves current mid-value. Idempotent; never throws. */
    void stop();
}
