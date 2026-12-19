package io.github.worldsmiths.core.gdx;

import com.badlogic.gdx.Input.Keys;
import com.badlogic.gdx.InputAdapter;

/**
 * Multiplexer {@link com.badlogic.gdx.InputProcessor}: records committed {@code keyTyped}
 * characters and BACKSPACE press/release into a {@link TextEdgeAccumulator}. Always returns {@code
 * false} so later processors still see the event. Missing install → Acc stays empty; {@link
 * GdxInput#requestTextFocus()} fails closed when the sink was not installed.
 */
final class TextEdgeSink extends InputAdapter {
    private final TextEdgeAccumulator edges;

    TextEdgeSink(TextEdgeAccumulator edges) {
        if (edges == null) {
            throw new IllegalArgumentException("TextEdgeAccumulator must not be null");
        }
        this.edges = edges;
    }

    @Override
    public boolean keyDown(int keycode) {
        if (keycode == Keys.BACKSPACE) {
            edges.noteBackspaceDown();
        } else if (keycode == Keys.FORWARD_DEL) {
            edges.noteDeleteDown();
        }
        return false;
    }

    @Override
    public boolean keyUp(int keycode) {
        if (keycode == Keys.BACKSPACE) {
            edges.noteBackspaceUp();
        } else if (keycode == Keys.FORWARD_DEL) {
            edges.noteDeleteUp();
        }
        return false;
    }

    @Override
    public boolean keyTyped(char character) {
        edges.appendTyped(character);
        return false;
    }
}
