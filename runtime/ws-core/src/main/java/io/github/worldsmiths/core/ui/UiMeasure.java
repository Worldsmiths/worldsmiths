package io.github.worldsmiths.core.ui;

/**
 * Toolkit-internal text advance. Production kits bind a Font-backed adapter via {@link
 * UiKit#bindMeasure}; Fake kits seed advances instead.
 */
interface UiMeasure {

  float advance(String text, TextStyle.Role role);

  float lineHeight(TextStyle.Role role);
}
