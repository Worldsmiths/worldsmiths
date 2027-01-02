package io.github.worldsmiths.core.physics;

/**
 * Portable 2D body handle bound to a live {@link io.github.worldsmiths.core.Transform2D}. Authors
 * apply forces/impulses/velocity in {@code update}; the engine steps and writes DYNAMIC poses.
 */
public interface Body2D {

    /** Accumulate a force (cell units / s² × mass) applied on the next step(s). Cleared after use. */
    void applyForce(float forceX, float forceY);

    /** Instantaneous velocity change (cell units / s). */
    void applyImpulse(float impulseX, float impulseY);

    /** Replace linear velocity (cell units / s). */
    void setLinearVelocity(float velocityX, float velocityY);

    float linearVelocityX();

    float linearVelocityY();

    /**
     * True while this body overlaps another live body this step (AABB contact). Thin portable
     * contact probe — no listener types on the public API. Sensors do not count as solid contact.
     */
    boolean inContactWith(Body2D other);

    /**
     * True when this character is resting on a solid. Non-character bodies return false.
     */
    boolean grounded();

    /** Release the handle. Idempotent — second call is a no-op. */
    void dispose();
}
