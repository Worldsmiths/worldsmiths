package io.github.worldsmiths.core.ui;

import io.github.worldsmiths.core.Font;
import io.github.worldsmiths.core.TextMetrics;
import java.util.Objects;

/**
 * Production {@link UiMeasure} backed by public {@link Font#measure(String, float)}. Applies {@code
 * themeRole.size × uiScale} once as {@code sizePx} (single glyph-scale owner).
 */
final class FontUiMeasure implements UiMeasure {

  private final Font font;
  private final UiSession session;

  FontUiMeasure(Font font, UiSession session) {
    this.font = Objects.requireNonNull(font, "font");
    this.session = Objects.requireNonNull(session, "session");
  }

  @Override
  public float advance(String text, TextStyle.Role role) {
    TextMetrics metrics = font.measure(text == null ? "" : text, sizePx(role));
    return metrics.width;
  }

  @Override
  public float lineHeight(TextStyle.Role role) {
    return font.measure("", sizePx(role)).lineHeight;
  }

  private float sizePx(TextStyle.Role role) {
    TextStyle.Role safe = role == null ? TextStyle.Role.BODY : role;
    return session.theme().styleFor(safe).size * session.uiScale();
  }
}
