package io.github.worldsmiths.core;

/**
 * Built-in scene lighting component. Name is {@code SceneEnvironment} so it does not collide with
 * {@link io.github.worldsmiths.core.d3.Environment}. Ambient RGBA plus one directional light.
 * {@link #visible} defaults true. The first visible environment in walk / insert order wins. Host
 * replaces the bag environment instance each resolve so lights do not stack.
 */
@WsComponent
public final class SceneEnvironment {

    /** Hidden environments do not win. Default true. */
    public boolean visible = true;

    public float ambientR = 0.55f;
    public float ambientG = 0.55f;
    public float ambientB = 0.6f;
    public float ambientA = 1f;

    public float dirR = 0.9f;
    public float dirG = 0.9f;
    public float dirB = 0.85f;

    public float dirX = -0.4f;
    public float dirY = -1f;
    public float dirZ = -0.2f;

    public SceneEnvironment() {}
}
