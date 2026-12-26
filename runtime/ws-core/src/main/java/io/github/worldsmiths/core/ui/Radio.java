package io.github.worldsmiths.core.ui;

/** Focusable labeled exclusive option; must live under a {@link RadioGroup}. */
public interface Radio extends Focusable {

  String label();

  /**
   * Literal label. Detaches any previous localization key so a later {@link
   * UiKit#refreshLocalized} does not restore the old key string.
   */
  Radio label(String label);

  /**
   * Key-bound label. Widget id stays distinct from the localization key. {@link
   * UiKit#refreshLocalized} re-resolves the label in place.
   */
  Radio labelKey(String key);

  boolean selected();

  Radio enabled(boolean enabled);

  /**
   * Named Theme Radio variation. Blank or null clears to the default ring and label. Unknown names
   * fail closed at {@code layout()} / {@code draw()}.
   */
  Radio variation(String name);

  /** Current variation name, or {@code null} when unset. */
  String variation();
}
