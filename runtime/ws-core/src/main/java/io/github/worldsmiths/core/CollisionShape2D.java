package io.github.worldsmiths.core;

/**
 * Built-in 2D collision shape. Size must be positive to bind; box uses {@link #width}/{@link
 * #height}, circle uses {@link #radius}. Offset is stored for later slices and is not applied on
 * bind in this slice.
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
