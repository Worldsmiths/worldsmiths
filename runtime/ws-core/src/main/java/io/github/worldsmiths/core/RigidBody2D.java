package io.github.worldsmiths.core;

import io.github.worldsmiths.core.physics.BodyMode;

/**
 * Built-in rigid 2D body. {@link #mode} is {@link BodyMode#DYNAMIC} or {@link BodyMode#KINEMATIC}.
 * Defaults: DYNAMIC, layer 0, mask all bits. Requires {@link Transform2D} and {@link
 * CollisionShape2D} on the same node to bind.
 */
@WsComponent
public final class RigidBody2D {

    public BodyMode mode = BodyMode.DYNAMIC;
    public int layer;
    public int mask = -1;

    public RigidBody2D() {}
}
