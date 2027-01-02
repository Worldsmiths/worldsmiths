package io.github.worldsmiths.core;

/**
 * Built-in 2D collision shape. Size must be positive to bind; box uses {@link #width}/{@link
 * #height}, circle uses {@link #radius}. {@link #offsetX}/{@link #offsetY} are local to the node
 * and rotate/scale with the composed pose; the body center is that composed seat plus the offset.
 */
@WsComponent
public final class CollisionShape2D {

    public CollisionShapeKind kind = CollisionShapeKind.BOX;
    public float width;
    public float height;
    public float radius;
    public float offsetX;
    public float offsetY;

    public CollisionShape2D() {}
}
