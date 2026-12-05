package io.github.worldsmiths.core.ui;

/**
 * Fixed per-glyph advances retained for Fake line-height fallback constants only — not the
 * production {@link DefaultUiKit} layout path (use {@link FontUiMeasure} via {@code bindMeasure}).
 */
final class DefaultUiMeasure implements UiMeasure {

  static final float CHAR_ADVANCE = 8f;
  static final float LINE_HEIGHT = 16f;

  @Override
  public float advance(String text, TextStyle.Role role) {
    if (text == null || text.isEmpty()) {
      return 0f;
    }
    return text.length() * CHAR_ADVANCE;
  }

  @Override
  public float lineHeight(TextStyle.Role role) {
    return LINE_HEIGHT;
  }
}
