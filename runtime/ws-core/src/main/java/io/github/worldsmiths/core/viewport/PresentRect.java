package io.github.worldsmiths.core.viewport;

/**
 * Destination rectangle for world/post present blit, in logical window coordinates (origin
 * top-left, Y down). Letterbox gutters lie outside this rect under {@link ScaleMode#FIT}.
 */
public final class PresentRect {
    public final int x;
    public final int y;
    public final int width;
    public final int height;

    public PresentRect(int x, int y, int width, int height) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    public boolean contains(float px, float py) {
        return px >= x && px < x + width && py >= y && py < y + height;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof PresentRect)) {
            return false;
        }
        PresentRect other = (PresentRect) o;
        return x == other.x && y == other.y && width == other.width && height == other.height;
    }

    @Override
    public int hashCode() {
        int result = x;
        result = 31 * result + y;
        result = 31 * result + width;
        result = 31 * result + height;
        return result;
    }

    @Override
    public String toString() {
        return "PresentRect{x=" + x + ", y=" + y + ", width=" + width + ", height=" + height + '}';
    }
}
