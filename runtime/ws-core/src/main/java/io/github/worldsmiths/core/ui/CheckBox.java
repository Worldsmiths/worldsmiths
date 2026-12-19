package io.github.worldsmiths.core.ui;

/** Focusable labeled boolean leaf (checkbox chrome; distinct from unlabeled {@link Toggle} switch). */
public interface CheckBox extends Focusable {

  String label();

  /**
   * Literal label. Detaches any previous localization key so a later {@link
   * UiKit#refreshLocalized} does not restore the old key string.
   */
  CheckBox label(String label);

  /**
   * Key-bound label. Widget id stays distinct from the localization key. {@link
   * UiKit#refreshLocalized} re-resolves the label in place.
   */
  CheckBox labelKey(String key);

  boolean checked();

  CheckBox checked(boolean checked);

  CheckBox enabled(boolean enabled);
}
