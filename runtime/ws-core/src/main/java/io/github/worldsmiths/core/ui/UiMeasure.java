package io.github.worldsmiths.core.ui;

/**
 * Toolkit-internal text advance. Production and Fake kits bind a Font-backed measure via {@link
 * UiKit#bindMeasure}. Fake seeds override that font for the seeded string or line height.
 */
interface UiMeasure {

  float advance(String text, TextStyle.Role role);

  float lineHeight(TextStyle.Role role);
}
