package io.github.worldsmiths.core.physics;

/** Body participation in the 2D physics world. */
public enum BodyMode {
    /** Pose is authored; the service does not write the bound transform each step. */
    STATIC,
    /**
     * Service owns pose writeback into the bound {@link io.github.worldsmiths.core.Transform2D}.
     * GDX writes x/y and rotation in degrees; Fake writes x/y only (no angular DOF).
     */
    DYNAMIC
}
