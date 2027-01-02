package io.github.worldsmiths.core;

import io.github.worldsmiths.core.physics.Body2D;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/**
 * Built-in 2D sensor. Does not push overlapping bodies. Author polls {@link #overlapping()},
 * {@link #justEntered()}, and {@link #justExited()} after the physics step. Defaults: layer 0,
 * mask all bits. Requires {@link Transform2D} and {@link CollisionShape2D} on the same node to
 * bind. Overlap flags are runtime state and are not serialized.
 */
@WsComponent
public final class Area2D {

    public int layer;
    public int mask = -1;
    public transient Body2D body;

    transient boolean overlapping;
    transient boolean justEntered;
    transient boolean justExited;
    transient Set<Body2D> overlappingBodies =
            Collections.newSetFromMap(new IdentityHashMap<Body2D, Boolean>());
    transient Set<Body2D> enteredBodies =
            Collections.newSetFromMap(new IdentityHashMap<Body2D, Boolean>());
    transient Set<Body2D> exitedBodies =
            Collections.newSetFromMap(new IdentityHashMap<Body2D, Boolean>());

    public Area2D() {}

    /** True while any mask-matching body overlaps this area. */
    public boolean overlapping() {
        return overlapping;
    }

    /** True on the first overlapping frame after a separated frame. */
    public boolean justEntered() {
        return justEntered;
    }

    /** True on the first separated frame after an overlapping frame. */
    public boolean justExited() {
        return justExited;
    }

    /** True while {@code other} overlaps this area and passes the mask filter. */
    public boolean overlapping(Body2D other) {
        return other != null && overlappingBodies.contains(other);
    }

    /** True when {@code other} started overlapping this frame. */
    public boolean justEntered(Body2D other) {
        return other != null && enteredBodies.contains(other);
    }

    /** True when {@code other} stopped overlapping this frame. */
    public boolean justExited(Body2D other) {
        return other != null && exitedBodies.contains(other);
    }

    void applyOverlap(Set<Body2D> current, Set<Body2D> previous) {
        enteredBodies.clear();
        exitedBodies.clear();
        overlappingBodies.clear();
        overlappingBodies.addAll(current);
        for (Body2D body : current) {
            if (!previous.contains(body)) {
                enteredBodies.add(body);
            }
        }
        for (Body2D body : previous) {
            if (!current.contains(body)) {
                exitedBodies.add(body);
            }
        }
        overlapping = !overlappingBodies.isEmpty();
        justEntered = !enteredBodies.isEmpty();
        justExited = !exitedBodies.isEmpty();
    }

    void clearOverlap() {
        overlapping = false;
        justEntered = false;
        justExited = false;
        overlappingBodies.clear();
        enteredBodies.clear();
        exitedBodies.clear();
    }
}
