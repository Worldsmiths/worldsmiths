package io.github.worldsmiths.samples.particles;

import io.github.worldsmiths.core.Draw2D;
import io.github.worldsmiths.core.DrawMode;
import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.Scene;
import io.github.worldsmiths.core.WorldsmithsGame;
import io.github.worldsmiths.core.d3.PerspectiveCamera;
import io.github.worldsmiths.core.particles.Emitter2D;
import io.github.worldsmiths.core.particles.Emitter2DConfig;
import io.github.worldsmiths.core.particles.Emitter3D;
import io.github.worldsmiths.core.particles.Emitter3DConfig;
import io.github.worldsmiths.core.particles.ParticlePass;
import io.github.worldsmiths.core.viewport.Viewport;

/**
 * Particle facade proof for ticket 05c: world- and overlay-tagged 2D emitters plus a thin 3D
 * billboard emitter via {@code particles()}, with stock tint so world FX grade while overlay sparks
 * stay sharp. Engine ticks and draws — no per-frame sprite spam. Game sources stay free of LibGDX.
 *
 * <p>This sample stays <strong>raw 1:1</strong> (no scale mode). World Draw2D still orthos to
 * {@code viewport().logicalWidth/Height} so the habit matches FIT content space; under raw,
 * logical equals the window. Scale-mode particle AT lives in {@code samples/postfx}.
 */
public final class ParticlesGame implements WorldsmithsGame {

    static final String SPARK_TEXTURE = "textures/spark.png";

    /** Stock tint RGBA grade (cool blue) — visible on world FX, not on overlay sparks. */
    static final float TINT_R = 0.2f;
    static final float TINT_G = 0.4f;
    static final float TINT_B = 1.0f;
    static final float TINT_A = 0.35f;

    private EngineServices services;
    private Emitter2D worldSparks;
    private Emitter2D overlaySparks;
    private Emitter3D worldSmoke;
    private PerspectiveCamera particlesCamera;

    @Override
    public void create(EngineServices services) {
        if (services == null) {
            throw new NullPointerException("services");
        }
        this.services = services;
        services.scenes().switchTo(new Scene("particles"));
        services.graphics().setTitle("Particles");
        services.pipeline().setStockTint(TINT_R, TINT_G, TINT_B, TINT_A);

        float w = services.graphics().getWidth();
        float h = services.graphics().getHeight();
        if (w <= 0f) {
            w = 800f;
        }
        if (h <= 0f) {
            h = 600f;
        }

        worldSparks =
                services
                        .particles()
                        .createEmitter2D(
                                new Emitter2DConfig()
                                        .texture(SPARK_TEXTURE)
                                        .pass(ParticlePass.WORLD)
                                        .maxParticles(64));
        worldSparks.setPosition(w * 0.35f, h * 0.45f);
        worldSparks.emit();

        overlaySparks =
                services
                        .particles()
                        .createEmitter2D(
                                new Emitter2DConfig()
                                        .texture(SPARK_TEXTURE)
                                        .pass(ParticlePass.OVERLAY)
                                        .maxParticles(64));
        overlaySparks.setPosition(w * 0.7f, h * 0.75f);
        overlaySparks.emit();

        particlesCamera = services.d3().createPerspectiveCamera(55f, w, h);
        particlesCamera.setNear(0.1f);
        particlesCamera.setFar(100f);
        particlesCamera.setPosition(0f, 1.2f, 3.5f);
        particlesCamera.setUp(0f, 1f, 0f);
        particlesCamera.lookAt(0f, 0.5f, 0f);
        particlesCamera.update();
        services.particles().setActiveCamera(particlesCamera);

        worldSmoke =
                services
                        .particles()
                        .createEmitter3D(
                                new Emitter3DConfig()
                                        .texture(SPARK_TEXTURE)
                                        .pass(ParticlePass.WORLD)
                                        .billboard()
                                        .maxParticles(64));
        worldSmoke.setPosition(0.6f, 0.4f, 0f);
        worldSmoke.emit();
    }

    @Override
    public void update(float delta) {
        // Emitters are engine-ticked inside pipeline.runFrame after update.
        if (particlesCamera != null) {
            particlesCamera.update();
            services.particles().setActiveCamera(particlesCamera);
        }
    }

    @Override
    public void render() {
        if (services == null) {
            return;
        }
        Viewport vp = services.viewport();
        float w = vp.logicalWidth();
        float h = vp.logicalHeight();
        if (w <= 0f) {
            w = services.graphics().getWidth();
        }
        if (h <= 0f) {
            h = services.graphics().getHeight();
        }
        if (w <= 0f) {
            w = 800f;
        }
        if (h <= 0f) {
            h = 600f;
        }
        Draw2D g = services.draw2d();
        g.setOrtho2D(0f, 0f, w, h);
        g.begin(DrawMode.FILLED);
        // Bright world panel — stock tint grades this and world-tagged particles.
        g.setColor(1f, 0.85f, 0.2f, 1f);
        g.rect(w * 0.15f, h * 0.2f, w * 0.45f, h * 0.45f);
        g.end();
    }

    @Override
    public void renderOverlay() {
        if (services == null) {
            return;
        }
        float w = services.graphics().getWidth();
        float h = services.graphics().getHeight();
        if (w <= 0f) {
            w = 800f;
        }
        if (h <= 0f) {
            h = 600f;
        }
        Draw2D g = services.draw2d();
        g.setOrtho2D(0f, 0f, w, h);
        g.begin(DrawMode.FILLED);
        // Sharp white HUD bar after post — stays untinted next to overlay sparks.
        g.setColor(1f, 1f, 1f, 1f);
        g.rect(16f, h - 48f, 220f, 28f);
        g.end();
    }

    @Override
    public void dispose() {
        if (worldSparks != null) {
            worldSparks.dispose();
            worldSparks = null;
        }
        if (overlaySparks != null) {
            overlaySparks.dispose();
            overlaySparks = null;
        }
        if (worldSmoke != null) {
            worldSmoke.dispose();
            worldSmoke = null;
        }
        if (services != null) {
            services.particles().setActiveCamera(null);
            services.draw2d().dispose();
        }
        particlesCamera = null;
    }

    /** Package-visible for headless tests. */
    Emitter2D worldSparks() {
        return worldSparks;
    }

    /** Package-visible for headless tests. */
    Emitter2D overlaySparks() {
        return overlaySparks;
    }

    /** Package-visible for headless tests. */
    Emitter3D worldSmoke() {
        return worldSmoke;
    }
}
