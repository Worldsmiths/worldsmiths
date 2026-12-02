package io.github.worldsmiths.core.viewport;

/**
 * Pure window × scale-mode × optional fixed logical/render → logical size, render size, and present
 * rect. No engine or GDX types.
 *
 * <p>Rules:
 *
 * <ul>
 *   <li>Raw default ({@code mode == null}): logical = render = window; present = full window.
 *   <li>Design size = fixed logical when set; else fixed render when set; else window.
 *   <li>Render size = fixed render when set; else logical (content-sized under scale modes).
 *   <li>Logical size = grown design under {@link ScaleMode#EXTEND}; fixed logical when set for
 *       other modes; else window.
 *   <li>{@link ScaleMode#FIT}: uniform scale inside window; centered present rect (letterbox).
 *   <li>{@link ScaleMode#FILL}/{@link ScaleMode#STRETCH}/{@link ScaleMode#EXTEND}: present = full
 *       window (FILL crops design; EXTEND grows logical).
 * </ul>
 */
public final class ViewportCalculator {
    private ViewportCalculator() {}

    /**
     * @param windowWidth positive window width in logical pixels
     * @param windowHeight positive window height in logical pixels
     * @param mode scale mode, or {@code null} for raw 1:1
     * @param fixedLogicalWidth fixed logical width, or {@code <=0} when unset
     * @param fixedLogicalHeight fixed logical height, or {@code <=0} when unset
     * @param fixedRenderWidth fixed render width, or {@code <=0} when unset
     * @param fixedRenderHeight fixed render height, or {@code <=0} when unset
     */
    public static ViewportPolicy calculate(
            int windowWidth,
            int windowHeight,
            ScaleMode mode,
            int fixedLogicalWidth,
            int fixedLogicalHeight,
            int fixedRenderWidth,
            int fixedRenderHeight) {
        PresentRect fullWindow = new PresentRect(0, 0, windowWidth, windowHeight);
        if (mode == null) {
            int renderW = fixedRenderWidth > 0 ? fixedRenderWidth : windowWidth;
            int renderH = fixedRenderHeight > 0 ? fixedRenderHeight : windowHeight;
            return new ViewportPolicy(windowWidth, windowHeight, renderW, renderH, fullWindow);
        }

        boolean hasLogical = fixedLogicalWidth > 0 && fixedLogicalHeight > 0;
        boolean hasRender = fixedRenderWidth > 0 && fixedRenderHeight > 0;

        int designW;
        int designH;
        if (hasLogical) {
            designW = fixedLogicalWidth;
            designH = fixedLogicalHeight;
        } else if (hasRender) {
            designW = fixedRenderWidth;
            designH = fixedRenderHeight;
        } else {
            designW = windowWidth;
            designH = windowHeight;
        }

        int logicalW;
        int logicalH;
        PresentRect present;

        switch (mode) {
            case FIT:
                present = fitPresent(designW, designH, windowWidth, windowHeight);
                logicalW = hasLogical ? fixedLogicalWidth : windowWidth;
                logicalH = hasLogical ? fixedLogicalHeight : windowHeight;
                if (!hasLogical && hasRender) {
                    logicalW = fixedRenderWidth;
                    logicalH = fixedRenderHeight;
                }
                break;
            case FILL:
            case STRETCH:
                present = fullWindow;
                logicalW = hasLogical ? fixedLogicalWidth : windowWidth;
                logicalH = hasLogical ? fixedLogicalHeight : windowHeight;
                if (!hasLogical && hasRender) {
                    logicalW = fixedRenderWidth;
                    logicalH = fixedRenderHeight;
                }
                break;
            case EXTEND:
                present = fullWindow;
                int[] grown = extendLogical(designW, designH, windowWidth, windowHeight);
                logicalW = grown[0];
                logicalH = grown[1];
                break;
            default:
                throw new IllegalArgumentException("unknown scale mode: " + mode);
        }

        int renderW = hasRender ? fixedRenderWidth : logicalW;
        int renderH = hasRender ? fixedRenderHeight : logicalH;

        return new ViewportPolicy(logicalW, logicalH, renderW, renderH, present);
    }

    static PresentRect fitPresent(int designW, int designH, int windowW, int windowH) {
        float scale =
                Math.min((float) windowW / (float) designW, (float) windowH / (float) designH);
        int presentW = Math.round(designW * scale);
        int presentH = Math.round(designH * scale);
        if (presentW > windowW) {
            presentW = windowW;
        }
        if (presentH > windowH) {
            presentH = windowH;
        }
        int presentX = (windowW - presentW) / 2;
        int presentY = (windowH - presentH) / 2;
        return new PresentRect(presentX, presentY, presentW, presentH);
    }

    static int[] extendLogical(int designW, int designH, int windowW, int windowH) {
        float windowAspect = (float) windowW / (float) windowH;
        float designAspect = (float) designW / (float) designH;
        if (windowAspect > designAspect) {
            // Window wider than design → grow width.
            int logicalW = Math.round(designH * windowAspect);
            return new int[] {logicalW, designH};
        }
        if (windowAspect < designAspect) {
            int logicalH = Math.round(designW / windowAspect);
            return new int[] {designW, logicalH};
        }
        return new int[] {designW, designH};
    }
}
