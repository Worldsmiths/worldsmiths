package io.github.worldsmiths.core.gdx;

/**
 * Pure per-frame committed-character store for {@code keyTyped}. No LibGDX types — headless
 * unit-testable. Cleared on consume. Filters ISO control characters (notably char 8) so they do
 * not dual-fire with {@link io.github.worldsmiths.core.Key#BACKSPACE}.
 */
final class TextEdgeAccumulator {
    private final StringBuilder pending = new StringBuilder();

    void appendTyped(char c) {
        if (Character.isISOControl(c)) {
            return;
        }
        pending.append(c);
    }

    /** Snapshot and clear pending typed characters for one author frame. */
    CharSequence consume() {
        if (pending.length() == 0) {
            return "";
        }
        String value = pending.toString();
        pending.setLength(0);
        return value;
    }
}
