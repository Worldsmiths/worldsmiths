package io.github.worldsmiths.core.physics;

/** Body participation in the 2D physics world. */
public enum BodyMode {
    /** Pose is authored; the service does not write the bound transform each step. */
    STATIC,
    /**
     * Service owns pose writeback into the bound {@link io.github.worldsmiths.core.Transform2D}.
     * GDX and Fake write x/y and rotation in degrees.
     */
    DYNAMIC,
    /**
     * Pose stays author-owned. The service re-reads the bound transform each step so the body
     * can push {@link #DYNAMIC} bodies. Writeback does not overwrite the transform.
     */
    KINEMATIC
}
