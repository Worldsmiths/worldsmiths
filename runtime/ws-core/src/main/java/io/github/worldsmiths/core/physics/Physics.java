package io.github.worldsmiths.core.physics;

import io.github.worldsmiths.core.Scene;
import io.github.worldsmiths.core.Transform2D;
import java.util.List;

/**
 * Bag-owned 2D physics facade. Authors create bodies bound to live {@link Transform2D}; the engine
 * steps the world once per frame after {@code update} (before particles). Create/bind fails closed
 * with {@link io.github.worldsmiths.core.EngineException}.
 */
public interface Physics {

    /**
     * Default internal meters-per-cell scale: one author cell unit = one meter. GDX converts to
     * Box2D meters with this factor; Fake keeps the author API in cells but applies the same scale
     * to force/impulse response so headless rest and non-default scale behaviour match.
     */
    float DEFAULT_METERS_PER_CELL = 1f;

    /** Fixed step size used by the service accumulator (matches ~60 Hz rest contracts). */
    float FIXED_DT = 1f / 60f;

    /**
     * Create a body bound to {@code transform}. Null transform or invalid config → {@link
     * io.github.worldsmiths.core.EngineException}; no sticky body.
     */
    Body2D createBody2D(Body2DConfig config, Transform2D transform);

    /**
     * Cast a ray from {@code (fromX, fromY)} to {@code (toX, toY)} in cell units. Hits the first
     * solid body whose layer matches {@code mask}. A miss or a length-0 ray returns {@code
     * hit=false} and does not throw.
     */
    RayHit2D raycast(float fromX, float fromY, float toX, float toY, int mask);

    /**
     * Bodies whose fixtures overlap a circle at {@code (centerX, centerY)} with the given radius
     * and whose layer matches {@code mask}. Empty world or no match returns an empty list; does
     * not throw.
     */
    List<Body2D> overlapCircle(float centerX, float centerY, float radiusCells, int mask);

    /**
     * True when two live bodies overlap, including sensors. A miss or a disposed handle returns
     * false and does not throw. Solid contact stays on {@link Body2D#inContactWith}.
     */
    boolean overlapping(Body2D first, Body2D second);

    /**
     * World gravity in cell units / s² (author space). Default {@code (0, -20)} so DYNAMIC bodies
     * fall toward −Y without per-frame author forces.
     */
    void setGravity(float gravityX, float gravityY);

    float gravityX();

    float gravityY();

    /** Optional override of {@link #DEFAULT_METERS_PER_CELL}. Must be positive. */
    void setMetersPerCell(float metersPerCell);

    float metersPerCell();

    /**
     * Engine-owned advance. Invoked once per frame after {@code update} by the shared pipeline
     * schedule — authors do not call this. Fake exposes the same method so unit tests can drive
     * collide/rest without the composite schedule.
     */
    void step(float delta);

    /**
     * Remove all live bodies and reset step accumulator. Idempotent. Cascade replace/unload end
     * hooks call this; authors may also clear between harness setups.
     */
    void clear();

    /**
     * Dispose bodies bound to {@link Transform2D} nodes under {@code leaving}. Idempotent for null
     * / unknown leaving. Does not reset the step accumulator — use {@link #clear()} on cascade end.
     */
    void clearOwnedBy(Scene leaving);
}
