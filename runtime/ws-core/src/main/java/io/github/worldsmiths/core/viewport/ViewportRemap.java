package io.github.worldsmiths.core.viewport;

/**
 * Pure window↔content coordinate remap using the present rect and active scale mode.
 *
 * <p>Letterbox gutter (point outside {@link PresentRect}) → miss ({@code false}). {@link
 * ScaleMode#FILL} maps the present window onto the visible crop of logical space (cover scale);
 * other modes stretch the present rect across the full logical size.
 */
public final class ViewportRemap {
    private ViewportRemap() {}

    /**
     * Maps a window pointer into content (logical) space. Returns {@code false} when outside the
     * present rect. On hit, writes content X/Y into {@code outXy[0]} / {@code outXy[1]}.
     */
    public static boolean windowToContent(
            ScaleMode mode,
            PresentRect present,
            int logicalWidth,
            int logicalHeight,
            float windowX,
            float windowY,
            float[] outXy) {
        requireOut(outXy);
        if (present == null || present.width <= 0 || present.height <= 0) {
            return false;
        }
        if (logicalWidth <= 0 || logicalHeight <= 0) {
            return false;
        }
        if (!present.contains(windowX, windowY)) {
            return false;
        }
        float u = (windowX - present.x) / (float) present.width;
        float v = (windowY - present.y) / (float) present.height;
        if (mode == ScaleMode.FILL) {
            float[] crop = fillCrop(present, logicalWidth, logicalHeight);
            outXy[0] = crop[0] + u * crop[2];
            outXy[1] = crop[1] + v * crop[3];
        } else {
            outXy[0] = u * logicalWidth;
            outXy[1] = v * logicalHeight;
        }
        return true;
    }

    /**
     * Inverse of {@link #windowToContent}. Returns {@code false} when the content point lies
     * outside the visible region (FILL crop) or when sizes are unset. On hit, writes window X/Y
     * into {@code outXy[0]} / {@code outXy[1]}.
     */
    public static boolean contentToWindow(
            ScaleMode mode,
            PresentRect present,
            int logicalWidth,
            int logicalHeight,
            float contentX,
            float contentY,
            float[] outXy) {
        requireOut(outXy);
        if (present == null || present.width <= 0 || present.height <= 0) {
            return false;
        }
        if (logicalWidth <= 0 || logicalHeight <= 0) {
            return false;
        }
        float u;
        float v;
        if (mode == ScaleMode.FILL) {
            float[] crop = fillCrop(present, logicalWidth, logicalHeight);
            float offsetX = crop[0];
            float offsetY = crop[1];
            float visibleW = crop[2];
            float visibleH = crop[3];
            if (contentX < offsetX
                    || contentX > offsetX + visibleW
                    || contentY < offsetY
                    || contentY > offsetY + visibleH) {
                return false;
            }
            u = (contentX - offsetX) / visibleW;
            v = (contentY - offsetY) / visibleH;
        } else {
            if (contentX < 0f
                    || contentX > logicalWidth
                    || contentY < 0f
                    || contentY > logicalHeight) {
                return false;
            }
            u = contentX / (float) logicalWidth;
            v = contentY / (float) logicalHeight;
        }
        outXy[0] = present.x + u * present.width;
        outXy[1] = present.y + v * present.height;
        return true;
    }

    /** @return float[]{offsetX, offsetY, visibleW, visibleH} in logical space */
    static float[] fillCrop(PresentRect present, int logicalWidth, int logicalHeight) {
        float scale =
                Math.max(
                        (float) present.width / (float) logicalWidth,
                        (float) present.height / (float) logicalHeight);
        float visibleW = present.width / scale;
        float visibleH = present.height / scale;
        float offsetX = (logicalWidth - visibleW) * 0.5f;
        float offsetY = (logicalHeight - visibleH) * 0.5f;
        return new float[] {offsetX, offsetY, visibleW, visibleH};
    }

    private static void requireOut(float[] outXy) {
        if (outXy == null || outXy.length < 2) {
            throw new IllegalArgumentException("outXy must hold at least 2 floats");
        }
    }
}
