package io.github.worldsmiths.core.particles;

/**
 * Author configuration for a 2D emitter. Texture path is required; create fails closed when the
 * path cannot bind.
 */
public final class Emitter2DConfig {
    /** Soft default per-emitter particle budget (implementer sample-scale). */
    public static final int DEFAULT_MAX_PARTICLES = 256;

    private String texture;
    private ParticlePass pass = ParticlePass.WORLD;
    private int maxParticles = DEFAULT_MAX_PARTICLES;

    public Emitter2DConfig texture(String internalPath) {
        this.texture = internalPath;
        return this;
    }

    public Emitter2DConfig pass(ParticlePass pass) {
        this.pass = pass == null ? ParticlePass.WORLD : pass;
        return this;
    }

    public Emitter2DConfig maxParticles(int maxParticles) {
        this.maxParticles = maxParticles;
        return this;
    }

    public String texture() {
        return texture;
    }

    public ParticlePass pass() {
        return pass;
    }

    public int maxParticles() {
        return maxParticles;
    }
}
