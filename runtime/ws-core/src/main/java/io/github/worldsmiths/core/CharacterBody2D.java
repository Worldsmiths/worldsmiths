package io.github.worldsmiths.core;

import io.github.worldsmiths.core.physics.Body2D;

/**
 * Built-in 2D character mover. Author owns {@link #velocityX}/{@link #velocityY}; the engine
 * applies gravity, slides against solids, writes pose, and sets {@link #grounded}. Defaults:
 * velocity 0, layer 0, mask all bits. Requires {@link Transform2D} and {@link CollisionShape2D}
 * on the same node to bind. {@link #grounded} and {@link #body} are runtime state and are not
 * serialized.
 */
@WsComponent
public final class CharacterBody2D {

    public float velocityX;
    public float velocityY;
    public int layer;
    public int mask = -1;
    public transient boolean grounded;
    public transient Body2D body;

    public CharacterBody2D() {}
}
