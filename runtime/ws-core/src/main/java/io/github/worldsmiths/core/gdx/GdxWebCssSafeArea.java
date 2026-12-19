package io.github.worldsmiths.core.gdx;

import com.badlogic.gdx.Gdx;
import io.github.worldsmiths.core.ui.Insets;

/**
 * Web-only CSS safe-area reader. The TeaVM backend installs this before the first frame. Desktop
 * and Android never consult it. A missing reader, a throw, or a {@code null} read stays {@link
 * Insets#ZERO}. Values are cached until graphics width or height changes.
 */
public final class GdxWebCssSafeArea {

    /** Supplies insets already mapped into graphics width/height pixels. */
    public interface Reader {
        Insets read();
    }

    private static Reader reader;
    private static Insets cached = Insets.ZERO;
    private static int cachedWidth = Integer.MIN_VALUE;
    private static int cachedHeight = Integer.MIN_VALUE;
    private static boolean hasCache;

    private GdxWebCssSafeArea() {}

    public static void install(Reader next) {
        reader = next;
        hasCache = false;
    }

    public static void clear() {
        reader = null;
        cached = Insets.ZERO;
        cachedWidth = Integer.MIN_VALUE;
        cachedHeight = Integer.MIN_VALUE;
        hasCache = false;
    }

    static Insets current() {
        int width = 0;
        int height = 0;
        try {
            if (Gdx.graphics != null) {
                width = Gdx.graphics.getWidth();
                height = Gdx.graphics.getHeight();
            }
        } catch (Throwable ignored) {
            return Insets.ZERO;
        }
        if (hasCache && cachedWidth == width && cachedHeight == height) {
            return cached;
        }
        Insets next = Insets.ZERO;
        if (reader != null) {
            try {
                Insets read = reader.read();
                if (read != null) {
                    next = read;
                }
            } catch (Throwable ignored) {
                next = Insets.ZERO;
            }
        }
        cached = next;
        cachedWidth = width;
        cachedHeight = height;
        hasCache = true;
        return cached;
    }
}
