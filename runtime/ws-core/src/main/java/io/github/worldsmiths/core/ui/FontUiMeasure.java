package io.github.worldsmiths.core.ui;

import io.github.worldsmiths.core.Font;
import io.github.worldsmiths.core.TextMetrics;
import java.util.Objects;

/** Production {@link UiMeasure} backed by public {@link Font#measure(String, float)}. */
final class FontUiMeasure implements UiMeasure {

  private final Font font;
  private final float sizePx;

  FontUiMeasure(Font font, float sizePx) {
    this.font = Objects.requireNonNull(font, "font");
    if (!(sizePx > 0f)) {
      throw new IllegalArgumentException("sizePx must be > 0");
    }
    this.sizePx = sizePx;
  }

  @Override
  public float advance(String text) {
    TextMetrics metrics = font.measure(text == null ? "" : text, sizePx);
    return metrics.width;
  }

  @Override
  public float lineHeight() {
    return font.measure("", sizePx).lineHeight;
  }
}
