package io.github.worldsmiths.core;

import io.github.worldsmiths.core.physics.Body2D;

/**
 * Built-in 2D character mover. Author owns {@link #velocityX}/{@link #velocityY}; the engine
 * applies gravity, slides against solids, writes pose, and sets {@link #grounded}. A non-zero
 * {@link #velocityY} replaces vertical velocity that bind frame; {@code velocityY == 0} keeps
 * the current vertical velocity so gravity can run. Jump is a one-frame write; clear
 * {@link #velocityY} on later frames or the jump velocity is re-applied. Defaults: velocity 0,
 * layer 0, mask all bits. Requires {@link Transform2D} and {@link CollisionShape2D} on the same
 * node to bind. {@link #grounded} and {@link #body} are runtime state and are not serialized.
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
