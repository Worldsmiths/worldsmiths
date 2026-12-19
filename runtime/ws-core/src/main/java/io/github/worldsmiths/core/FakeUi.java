package io.github.worldsmiths.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Recording {@link Ui} for headless tests. Seed available paths with {@link #putFont}, then assert
 * command kinds ({@code CREATE_FONT}, {@code SET_COLOR}, {@code DRAW_STRING}, {@code DISPOSE})
 * without a display.
 */
public final class FakeUi implements Ui {
    private final Set<String> available = new HashSet<String>();
    private final List<Command> commands = new ArrayList<Command>();

    /** Marks an internal path as loadable for later {@link #createFont} calls. */
    public void putFont(String internalPath) {
        available.add(internalPath);
    }

    @Override
    public Font createFont(String internalPath) {
        if (!available.contains(internalPath)) {
            throw new EngineException("Missing or unloadable font: " + internalPath);
        }
        commands.add(Command.createFont(internalPath));
        return new FakeFont(internalPath);
    }

    public List<Command> commands() {
        return Collections.unmodifiableList(commands);
    }

    public void clear() {
        commands.clear();
    }

    private final class FakeFont implements Font {
        private final String path;
        private boolean disposed;

        FakeFont(String path) {
            this.path = path;
        }

        @Override
        public void setColor(float r, float g, float b, float a) {
            commands.add(Command.setColor(path, r, g, b, a));
        }

        @Override
        public void drawString(String text, float x, float y) {
            commands.add(Command.drawString(path, text, x, y, Float.NaN));
        }

        @Override
        public void drawString(String text, float x, float y, float sizePx) {
            commands.add(Command.drawString(path, text, x, y, sizePx));
        }

        @Override
        public void drawString(String text, float x, float y, float sizePx, float maxWidth) {
            String painted = text == null ? "" : text;
            if (maxWidth >= 0f && !painted.isEmpty()) {
                painted = truncateToWidth(painted, sizePx, maxWidth);
            }
            commands.add(Command.drawString(path, painted, x, y, sizePx));
        }

        /**
         * ASCII {@code "..."} fallback — Fake has no glyph atlas; sample {@code hud.fnt} also lacks
         * U+2026, so tests and production share the same ellipsis policy.
         */
        private String truncateToWidth(String text, float sizePx, float maxWidth) {
            if (!(sizePx > 0f)) {
                return text;
            }
            final String ellipsis = "...";
            try {
                if (measure(text, sizePx).width <= maxWidth + 0.01f) {
                    return text;
                }
                if (measure(ellipsis, sizePx).width > maxWidth + 0.01f) {
                    return "";
                }
                int lo = 0;
                int hi = text.length();
                String best = ellipsis;
                while (lo < hi) {
                    int mid = (lo + hi + 1) / 2;
                    String candidate = text.substring(0, mid) + ellipsis;
                    if (measure(candidate, sizePx).width <= maxWidth + 0.01f) {
                        best = candidate;
                        lo = mid;
                    } else {
                        hi = mid - 1;
                    }
                }
                return best;
            } catch (RuntimeException ignored) {
                return text;
            }
        }

        @Override
        public TextMetrics measure(String text, float sizePx) {
            if (disposed) {
                throw new EngineException("Font is disposed");
            }
            if (!(sizePx > 0f)) {
                throw new EngineException("Unusable font measure size");
            }
            if (text == null || text.isEmpty()) {
                return new TextMetrics(0f, sizePx);
            }
            return new TextMetrics(text.length() * 8f, sizePx);
        }

        @Override
        public void dispose() {
            if (disposed) {
                return;
            }
            disposed = true;
            commands.add(Command.dispose(path));
        }
    }

    /** One recorded Ui / Font call. */
    public static final class Command {
        public enum Kind {
            CREATE_FONT,
            SET_COLOR,
            DRAW_STRING,
            DISPOSE
        }

        public final Kind kind;
        /** Internal path for create / color / draw / dispose. */
        public final String path;
        /** Drawn text for {@link Kind#DRAW_STRING}; null otherwise. */
        public final String text;
        public final float x;
        public final float y;
        /**
         * Absolute logical size for sized {@link Kind#DRAW_STRING}; {@link Float#NaN} when drawn at
         * default face scale.
         */
        public final float sizePx;
        /** Color channels for {@link Kind#SET_COLOR}; {@code 0} otherwise. */
        public final float r;
        public final float g;
        public final float b;
        public final float a;

        private Command(
                Kind kind,
                String path,
                String text,
                float x,
                float y,
                float sizePx,
                float r,
                float g,
                float b,
                float a) {
            this.kind = kind;
            this.path = path;
            this.text = text;
            this.x = x;
            this.y = y;
            this.sizePx = sizePx;
            this.r = r;
            this.g = g;
            this.b = b;
            this.a = a;
        }

        static Command createFont(String path) {
            return new Command(Kind.CREATE_FONT, path, null, 0f, 0f, Float.NaN, 0f, 0f, 0f, 0f);
        }

        static Command setColor(String path, float r, float g, float b, float a) {
            return new Command(Kind.SET_COLOR, path, null, 0f, 0f, Float.NaN, r, g, b, a);
        }

        static Command drawString(String path, String text, float x, float y, float sizePx) {
            return new Command(Kind.DRAW_STRING, path, text, x, y, sizePx, 0f, 0f, 0f, 0f);
        }

        static Command dispose(String path) {
            return new Command(Kind.DISPOSE, path, null, 0f, 0f, Float.NaN, 0f, 0f, 0f, 0f);
        }
    }
}
