package io.github.worldsmiths.core.physics;

/**
 * Author configuration for a 2D body. Mode and positive box size (cell units) are required; create
 * fails closed when invalid.
 */
public final class Body2DConfig {
    private BodyMode mode;
    private float boxWidth;
    private float boxHeight;
    private float density = 1f;

    public Body2DConfig mode(BodyMode mode) {
        this.mode = mode;
        return this;
    }

    /** Axis-aligned box size in author cell units (must be positive). */
    public Body2DConfig box(float widthCells, float heightCells) {
        this.boxWidth = widthCells;
        this.boxHeight = heightCells;
        return this;
    }

    public Body2DConfig density(float density) {
        this.density = density;
        return this;
    }

    public BodyMode mode() {
        return mode;
    }

    public float boxWidth() {
        return boxWidth;
    }

    public float boxHeight() {
        return boxHeight;
    }

    public float density() {
        return density;
    }
}
