package io.github.worldsmiths.core;

/**
 * Built-in static 2D body. Author owns pose. Defaults: layer 0, mask all bits. Requires {@link
 * Transform2D} and {@link CollisionShape2D} on the same node to bind.
 */
@WsComponent
public final class StaticBody2D {

    public int layer;
    public int mask = -1;

    public StaticBody2D() {}
}
