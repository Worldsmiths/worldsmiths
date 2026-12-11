package io.github.worldsmiths.core;

/**
 * Built-in 3D particle emitter component for SceneCodec. Live handles remain
 * {@code io.github.worldsmiths.core.particles.Emitter3D}. WORLD-locked (no pass field).
 */
@WsComponent
public final class Emitter3D {

    public String texture;
    public int maxParticles = 256;
    public boolean emitting = true;
    public boolean billboard = true;
    public boolean visible = true;

    public Emitter3D() {}

    public Emitter3D(String texture) {
        this.texture = texture;
    }
}
