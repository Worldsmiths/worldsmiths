package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Theme hover/pressed RGBA must be authorable while defaults stay source-compatible. */
class ThemeHoverPressedTest {

  @Test
  void customThemeKeepsAuthoredHoverAndPressedValues() {
    Theme theme =
        Theme.defaults()
            .withHoverPressed(0.11f, 0.22f, 0.33f, 0.44f, 0.55f, 0.66f, 0.77f, 0.88f);

    assertEquals(0.11f, theme.hoverR);
    assertEquals(0.22f, theme.hoverG);
    assertEquals(0.33f, theme.hoverB);
    assertEquals(0.44f, theme.hoverA);
    assertEquals(0.55f, theme.pressedR);
    assertEquals(0.66f, theme.pressedG);
    assertEquals(0.77f, theme.pressedB);
    assertEquals(0.88f, theme.pressedA);

    Theme defaults = Theme.defaults();
    assertEquals(0.32f, defaults.hoverR);
    assertEquals(0.55f, defaults.hoverG);
    assertEquals(0.95f, defaults.hoverB);
    assertEquals(1f, defaults.hoverA);
    assertEquals(0.18f, defaults.pressedR);
    assertEquals(0.35f, defaults.pressedG);
    assertEquals(0.75f, defaults.pressedB);
    assertEquals(1f, defaults.pressedA);
  }
}
