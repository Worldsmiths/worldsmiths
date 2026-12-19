package io.github.worldsmiths.core.ui;

/** Text leaf. {@link #text(String)} updates the string without rebuilding the tree. */
public interface Label extends UiNode {

  String text();

  /**
   * Literal text. Detaches any previous localization key so a later {@link
   * UiKit#refreshLocalized} does not restore the old key string.
   */
  Label text(String text);

  /**
   * Key-bound text. Widget id stays distinct from the localization key. {@link
   * UiKit#refreshLocalized} re-resolves the text in place.
   */
  Label textKey(String key);

  /** Sets typography role; default is {@link TextStyle.Role#BODY}. */
  Label role(TextStyle.Role role);

  /**
   * When {@code true}, a width clamp grows this label by whole lines and paint does not ellipsize.
   * Default {@code false} keeps single-line ellipsis under a narrow {@link VBox}.
   */
  Label wrap(boolean enabled);
}
