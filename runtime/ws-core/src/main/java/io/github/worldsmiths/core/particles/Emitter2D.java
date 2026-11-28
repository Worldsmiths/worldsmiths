package io.github.worldsmiths.core.particles;

/** Portable 2D particle emitter handle. Engine ticks and draws; authors emit/stop/dispose. */
public interface Emitter2D {
    void setPosition(float x, float y);

    /** Start / pulse emit. Over-cap is best-effort (no throw). */
    void emit();

    /** Stop emission; Fake records {@code DIE}. */
    void stop();

    /** Release the handle. Idempotent — second call is a no-op. */
    void dispose();
}
