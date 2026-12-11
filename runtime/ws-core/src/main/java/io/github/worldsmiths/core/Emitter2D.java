package io.github.worldsmiths.core;

/**
 * Built-in 2D particle emitter component for SceneCodec. Live handles remain
 * {@code io.github.worldsmiths.core.particles.Emitter2D}.
 */
@WsComponent
public final class Emitter2D {

    public String texture;
    public String pass = "WORLD";
    public int maxParticles = 256;
    public boolean emitting = true;
    public boolean visible = true;

    public Emitter2D() {}

    public Emitter2D(String texture) {
        this.texture = texture;
    }
}
