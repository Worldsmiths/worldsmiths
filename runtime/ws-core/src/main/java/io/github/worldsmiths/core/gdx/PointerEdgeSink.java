package io.github.worldsmiths.core.gdx;

import com.badlogic.gdx.Input.Buttons;
import com.badlogic.gdx.InputAdapter;

/**
 * Multiplexer-first {@link com.badlogic.gdx.InputProcessor}: records wheel and primary-up into a
 * {@link PointerEdgeAccumulator}. Always returns {@code false} so later processors still see the
 * event. Missing install (no multiplexer / replaced processor) → Acc stays empty → soft-zero scroll
 * and event-path release on the next {@code beginFrame}.
 */
final class PointerEdgeSink extends InputAdapter {
    private final PointerEdgeAccumulator edges;

    PointerEdgeSink(PointerEdgeAccumulator edges) {
        if (edges == null) {
            throw new IllegalArgumentException("PointerEdgeAccumulator must not be null");
        }
        this.edges = edges;
    }

    @Override
    public boolean scrolled(float amountX, float amountY) {
        edges.addScroll(amountX, amountY);
        return false;
    }

    @Override
    public boolean touchUp(int screenX, int screenY, int pointer, int button) {
        if (pointer == 0 && button == Buttons.LEFT) {
            edges.latchPrimaryUp();
        }
        return false;
    }
}
