package io.github.worldsmiths.core.gdx;

/**
 * Pure per-frame pointer-edge store: sums wheel deltas and latches primary-up. No LibGDX types —
 * headless unit-testable. Cleared on consume; empty consume is soft-zero (0 / false), not an error.
 */
final class PointerEdgeAccumulator {
    private float scrollX;
    private float scrollY;
    private boolean primaryUp;

    void addScroll(float amountX, float amountY) {
        scrollX += amountX;
        scrollY += amountY;
    }

    void latchPrimaryUp() {
        primaryUp = true;
    }

    /**
     * ORs a LEFT/finger poll fall into the same primary-up bit so touchUp + poll in one frame
     * publish a single {@code justReleased}.
     */
    void orPrimaryUp(boolean up) {
        if (up) {
            primaryUp = true;
        }
    }

    float consumeScrollX() {
        float value = scrollX;
        scrollX = 0f;
        return value;
    }

    float consumeScrollY() {
        float value = scrollY;
        scrollY = 0f;
        return value;
    }

    boolean consumePrimaryUp() {
        boolean value = primaryUp;
        primaryUp = false;
        return value;
    }
}
