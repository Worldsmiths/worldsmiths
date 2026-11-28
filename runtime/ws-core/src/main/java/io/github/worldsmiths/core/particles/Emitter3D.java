package io.github.worldsmiths.core.particles;

/** Portable thin-3D (billboard) particle emitter handle. */
public interface Emitter3D {
    void setPosition(float x, float y, float z);

    /** Start / pulse emit. Over-cap is best-effort (no throw). */
    void emit();

    /** Stop emission; Fake records {@code DIE}. */
    void stop();

    /** Release the handle. Idempotent — second call is a no-op. */
    void dispose();
}
