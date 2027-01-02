package io.github.worldsmiths.core.physics;

/**
 * Immutable 2D ray query result. A miss is {@code hit=false} with a null {@link #body}; queries do
 * not throw.
 */
public final class RayHit2D {
    public static final RayHit2D MISS = new RayHit2D(false, null, 0f, 0f, 0f, 0f);

    /** True when the ray hit a matching body. */
    public final boolean hit;
    /** First solid body, or null on a miss. */
    public final Body2D body;
    /** Contact point in author cell units. */
    public final float pointX;
    public final float pointY;
    /** Surface normal at the contact, pointing toward the ray origin. */
    public final float normalX;
    public final float normalY;

    public RayHit2D(
            boolean hit,
            Body2D body,
            float pointX,
            float pointY,
            float normalX,
            float normalY) {
        this.hit = hit;
        this.body = body;
        this.pointX = pointX;
        this.pointY = pointY;
        this.normalX = normalX;
        this.normalY = normalY;
    }
}
