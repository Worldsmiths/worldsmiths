package io.github.worldsmiths.core.particles;

import io.github.worldsmiths.core.d3.Camera;

/**
 * Bag-owned particle/emitter facade. Authors create 2D/3D emitters; the engine ticks live emitters
 * once per {@code pipeline().runFrame} after {@code update}. Create/bind fails closed with {@link
 * io.github.worldsmiths.core.EngineException}; emit over cap is best-effort.
 */
public interface Particles {

    /**
     * Soft global worst-case live-particle budget across emitters. Default is {@link
     * #DEFAULT_MAX_PARTICLES}. A successful {@code emit()} reserves the emitter's {@code
     * maxParticles} (or the remaining budget); release on stop/dispose. Emit past the budget does
     * not throw.
     */
    int DEFAULT_MAX_PARTICLES = 1024;

    /** Soft global live-emitter budget. Create past the budget fails closed. */
    int DEFAULT_MAX_EMITTERS = 64;

    Emitter2D createEmitter2D(Emitter2DConfig config);

    Emitter3D createEmitter3D(Emitter3DConfig config);

    /**
     * Bag-level camera used when drawing thin 3D (billboard) emitters. Null skips 3D GPU submit.
     * Prefer this over borrowing the last author {@code ModelBatch.begin} camera.
     */
    void setActiveCamera(Camera camera);

    /** Configurable global live-particle cap (best-effort emit when exceeded). */
    void setMaxParticles(int maxParticles);

    int maxParticles();

    /** Configurable global live-emitter cap (fail-closed create when exceeded). */
    void setMaxEmitters(int maxEmitters);

    int maxEmitters();

    /**
     * Engine-owned advance of live emitters. Invoked once per frame after {@code update} by the
     * shared pipeline schedule — authors do not call this.
     */
    void tickAll(float delta);

    /**
     * Engine-owned draw of world-tagged emitters during the world pass. Authors do not call this.
     */
    void drawWorld();

    /**
     * Engine-owned draw of overlay-tagged emitters during the overlay pass. Authors do not call
     * this.
     */
    void drawOverlay();
}
