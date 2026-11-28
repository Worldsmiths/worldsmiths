package io.github.worldsmiths.core.particles;

/**
 * Author configuration for a thin 3D (billboard) emitter. Texture path is required; create fails
 * closed when the path cannot bind.
 */
public final class Emitter3DConfig {
    /** Soft default per-emitter particle budget (implementer sample-scale). */
    public static final int DEFAULT_MAX_PARTICLES = 256;

    private String texture;
    private ParticlePass pass = ParticlePass.WORLD;
    private int maxParticles = DEFAULT_MAX_PARTICLES;
    private boolean billboard = true;

    public Emitter3DConfig texture(String internalPath) {
        this.texture = internalPath;
        return this;
    }

    public Emitter3DConfig pass(ParticlePass pass) {
        this.pass = pass == null ? ParticlePass.WORLD : pass;
        return this;
    }

    public Emitter3DConfig maxParticles(int maxParticles) {
        this.maxParticles = maxParticles;
        return this;
    }

    /** Marks this emitter as billboard-style (default true for the thin 3D proof). */
    public Emitter3DConfig billboard() {
        this.billboard = true;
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

    public boolean isBillboard() {
        return billboard;
    }
}
