package io.github.worldsmiths.core.ui;

import io.github.worldsmiths.core.Draw2D;
import io.github.worldsmiths.core.DrawMode;

/** Toolkit-internal glyphs over public line/rect only. */
final class UiGlyphs {

  private UiGlyphs() {}

  /**
   * Filled (or stroked) rounded panel approximated with rects + edge lines.
   *
   * <p>When {@code radius} saturates at half of min(w,h), a cross-rect arm collapses to zero size.
   * Square chrome paints a filled disk. A wide or tall pill paints the remaining body plus the two
   * end disks so chip caps stay filled.
   */
  static void roundedPanel(Draw2D draw2d, float x, float y, float w, float h, float radius) {
    if (w <= 0f || h <= 0f) {
      return;
    }
    float r = Math.min(radius, Math.min(w, h) * 0.5f);
    float crossW = w - 2f * r;
    float crossH = h - 2f * r;
    if (crossW <= 0f && crossH <= 0f) {
      filledDisk(draw2d, x + w * 0.5f, y + h * 0.5f, Math.min(w, h) * 0.5f);
      return;
    }
    if (crossH <= 0f) {
      if (crossW > 0f) {
        draw2d.rect(x + r, y, crossW, h);
      }
      filledDisk(draw2d, x + r, y + h * 0.5f, r);
      filledDisk(draw2d, x + w - r, y + h * 0.5f, r);
      return;
    }
    if (crossW <= 0f) {
      if (crossH > 0f) {
        draw2d.rect(x, y + r, w, crossH);
      }
      filledDisk(draw2d, x + w * 0.5f, y + r, r);
      filledDisk(draw2d, x + w * 0.5f, y + h - r, r);
      return;
    }
    draw2d.rect(x + r, y, crossW, h);
    draw2d.rect(x, y + r, w, crossH);
    draw2d.line(x + r, y, x + w - r, y);
    draw2d.line(x + r, y + h, x + w - r, y + h);
    draw2d.line(x, y + r, x, y + h - r);
    draw2d.line(x + w, y + r, x + w, y + h - r);
  }

  /** Filled disk approximated with horizontal strip rects (Draw2D has no circle primitive). */
  static void filledDisk(Draw2D draw2d, float cx, float cy, float radius) {
    if (radius <= 0f) {
      return;
    }
    int strips = Math.max(8, (int) Math.ceil(radius * 2f));
    float diam = radius * 2f;
    float top = cy - radius;
    for (int i = 0; i < strips; i++) {
      float ya = top + (diam * i) / strips;
      float yb = top + (diam * (i + 1)) / strips;
      float midY = (ya + yb) * 0.5f;
      float dy = (midY - cy) / radius;
      float halfW = radius * (float) Math.sqrt(Math.max(0.0, 1.0 - (double) (dy * dy)));
      float stripH = yb - ya;
      if (halfW > 0f && stripH > 0f) {
        draw2d.rect(cx - halfW, ya, halfW * 2f, stripH);
      }
    }
  }

  static void orb(Draw2D draw2d, float cx, float cy, float radius, int strips) {
    if (strips < 4) {
      strips = 4;
    }
    float step = (float) (Math.PI * 2.0 / strips);
    for (int i = 0; i < strips; i++) {
      float a0 = i * step;
      float a1 = (i + 1) * step;
      float x0 = cx + (float) Math.cos(a0) * radius;
      float y0 = cy + (float) Math.sin(a0) * radius;
      float x1 = cx + (float) Math.cos(a1) * radius;
      float y1 = cy + (float) Math.sin(a1) * radius;
      draw2d.line(cx, cy, x0, y0);
      draw2d.line(x0, y0, x1, y1);
    }
  }

  static void slash(Draw2D draw2d, float x, float y, float size) {
    draw2d.line(x, y + size, x + size, y);
    draw2d.line(x + size * 0.2f, y, x + size, y + size * 0.8f);
  }

  static void swatchFill(Draw2D draw2d, float x, float y, float size) {
    draw2d.rect(x, y, size, size);
    float inset = size * 0.15f;
    draw2d.line(x + inset, y + inset, x + size - inset, y + size - inset);
  }

  static void beginFilled(Draw2D draw2d) {
    draw2d.begin(DrawMode.FILLED);
  }

  static void beginLine(Draw2D draw2d) {
    draw2d.begin(DrawMode.LINE);
  }
}
