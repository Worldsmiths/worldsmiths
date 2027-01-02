package io.github.worldsmiths.core.physics;

import java.util.List;

/**
 * Engine-owned snapshot of live {@link Body2D} handles, including bodies created with {@link
 * Physics#createBody2D} outside a scene bind. Scene Area2D poll uses this seam so overlap sees the
 * full live set. Not an author construction surface.
 */
public interface PhysicsLiveBodies {

    /** Live bodies in create order. Disposed handles are omitted. */
    List<Body2D> liveBodies();
}
