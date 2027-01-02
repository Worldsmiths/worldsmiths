package io.github.worldsmiths.core.physics;

/**
 * Author configuration for a 2D body. Mode and a positive box or circle size (cell units) are
 * required; create fails closed when invalid. Defaults: layer 0, mask all bits.
 */
public final class Body2DConfig {
    private BodyMode mode;
    private float boxWidth;
    private float boxHeight;
    private float circleRadius;
    private boolean circle;
    private float density = 1f;
    private int layer;
    private int mask = -1;
    private boolean character;
    private boolean sensor;

    public Body2DConfig mode(BodyMode mode) {
        this.mode = mode;
        return this;
    }

    /** Axis-aligned box size in author cell units (must be positive). */
    public Body2DConfig box(float widthCells, float heightCells) {
        this.boxWidth = widthCells;
        this.boxHeight = heightCells;
        this.circle = false;
        return this;
    }

    /** Circle radius in author cell units (must be positive). */
    public Body2DConfig circle(float radiusCells) {
        this.circleRadius = radiusCells;
        this.circle = true;
        return this;
    }

    public Body2DConfig density(float density) {
        this.density = density;
        return this;
    }

    /** Collision layer index (default 0). */
    public Body2DConfig layer(int layer) {
        this.layer = layer;
        return this;
    }

    /** Layers this body collides with (default all bits). */
    public Body2DConfig mask(int mask) {
        this.mask = mask;
        return this;
    }

    /** Character mover: author velocity, engine slide/rest, pose writeback. */
    public Body2DConfig character(boolean character) {
        this.character = character;
        return this;
    }

    /** Sensor fixture: overlaps without pushing. */
    public Body2DConfig sensor(boolean sensor) {
        this.sensor = sensor;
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

    public float circleRadius() {
        return circleRadius;
    }

    public boolean isCircle() {
        return circle;
    }

    public float density() {
        return density;
    }

    public int layer() {
        return layer;
    }

    public int mask() {
        return mask;
    }

    public boolean character() {
        return character;
    }

    public boolean sensor() {
        return sensor;
    }
}
