package io.github.worldsmiths.core;

/**
 * Shared nine-slice expansion for {@link Draw2D#nineSlice}. Border units are texels on the source
 * texture. Emits at most nine region blits via {@link Draw2D#texturedRect} with a source rect.
 */
public final class NineSlice {
    private NineSlice() {}

    public static void paint(
            Draw2D draw2d,
            String internalPath,
            float x,
            float y,
            float width,
            float height,
            float left,
            float right,
            float top,
            float bottom,
            float textureWidth,
            float textureHeight) {
        validate(
                internalPath,
                x,
                y,
                width,
                height,
                left,
                right,
                top,
                bottom,
                textureWidth,
                textureHeight);

        float midSrcW = textureWidth - left - right;
        float midSrcH = textureHeight - top - bottom;
        float midDstW = width - left - right;
        float midDstH = height - top - bottom;

        // Bottom row (dest origin bottom-left; srcY origin top-left of texture).
        patch(draw2d, internalPath, x, y, left, bottom, 0f, textureHeight - bottom, left, bottom);
        patch(
                draw2d,
                internalPath,
                x + left,
                y,
                midDstW,
                bottom,
                left,
                textureHeight - bottom,
                midSrcW,
                bottom);
        patch(
                draw2d,
                internalPath,
                x + width - right,
                y,
                right,
                bottom,
                textureWidth - right,
                textureHeight - bottom,
                right,
                bottom);

        // Middle row.
        patch(draw2d, internalPath, x, y + bottom, left, midDstH, 0f, top, left, midSrcH);
        patch(
                draw2d,
                internalPath,
                x + left,
                y + bottom,
                midDstW,
                midDstH,
                left,
                top,
                midSrcW,
                midSrcH);
        patch(
                draw2d,
                internalPath,
                x + width - right,
                y + bottom,
                right,
                midDstH,
                textureWidth - right,
                top,
                right,
                midSrcH);

        // Top row.
        patch(draw2d, internalPath, x, y + height - top, left, top, 0f, 0f, left, top);
        patch(
                draw2d,
                internalPath,
                x + left,
                y + height - top,
                midDstW,
                top,
                left,
                0f,
                midSrcW,
                top);
        patch(
                draw2d,
                internalPath,
                x + width - right,
                y + height - top,
                right,
                top,
                textureWidth - right,
                0f,
                right,
                top);
    }

    private static void patch(
            Draw2D draw2d,
            String path,
            float x,
            float y,
            float width,
            float height,
            float srcX,
            float srcY,
            float srcWidth,
            float srcHeight) {
        if (width <= 0f || height <= 0f || srcWidth <= 0f || srcHeight <= 0f) {
            return;
        }
        draw2d.texturedRect(path, x, y, width, height, srcX, srcY, srcWidth, srcHeight);
    }

    private static void validate(
            String internalPath,
            float x,
            float y,
            float width,
            float height,
            float left,
            float right,
            float top,
            float bottom,
            float textureWidth,
            float textureHeight) {
        if (internalPath == null || internalPath.trim().isEmpty()) {
            throw new EngineException("nineSlice path is null or blank");
        }
        if (!finiteNonNegative(width)
                || !finiteNonNegative(height)
                || !finite(x)
                || !finite(y)) {
            throw new EngineException("nineSlice dest must be finite with non-negative size");
        }
        if (!finiteNonNegative(left)
                || !finiteNonNegative(right)
                || !finiteNonNegative(top)
                || !finiteNonNegative(bottom)) {
            throw new EngineException(
                    "nineSlice borders must be finite and non-negative texels: " + internalPath);
        }
        if (!finitePositive(textureWidth) || !finitePositive(textureHeight)) {
            throw new EngineException("nineSlice texture size is unknown: " + internalPath);
        }
        if (left + right > textureWidth || top + bottom > textureHeight) {
            throw new EngineException(
                    "nineSlice borders exceed texture size: " + internalPath);
        }
        if (left + right > width || top + bottom > height) {
            throw new EngineException(
                    "nineSlice borders exceed destination size: " + internalPath);
        }
    }

    private static boolean finite(float value) {
        return !Float.isNaN(value) && !Float.isInfinite(value);
    }

    private static boolean finiteNonNegative(float value) {
        return finite(value) && value >= 0f;
    }

    private static boolean finitePositive(float value) {
        return finite(value) && value > 0f;
    }
}
