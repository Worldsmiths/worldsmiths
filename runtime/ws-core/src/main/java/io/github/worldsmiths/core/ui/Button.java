package io.github.worldsmiths.core.ui;

/** Focusable action leaf. */
public interface Button extends Focusable {

  String label();

  /**
   * Literal label. Detaches any previous localization key so a later {@link
   * UiKit#refreshLocalized} does not restore the old key string.
   */
  Button label(String label);

  /**
   * Key-bound label. Widget id stays distinct from the localization key. {@link
   * UiKit#refreshLocalized} re-resolves the label in place.
   */
  Button labelKey(String key);

  Button enabled(boolean enabled);

  /** Sets typography role; default is {@link TextStyle.Role#BODY}. */
  Button role(TextStyle.Role role);
}
