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

  /**
   * Explicit text color. Unset color stays white {@code 1, 1, 1, 1}.
   */
  Label color(float r, float g, float b, float a);

  /**
   * Fill painted behind the text. Unset fill paints no rectangle.
   */
  Label fill(float r, float g, float b, float a);

  /**
   * Named Theme Label variation. Blank or null clears. Unknown names fail closed at {@code
   * layout()} / {@code draw()}. {@link #role} stays typography.
   */
  Label variation(String name);

  /** Current variation name, or {@code null} when unset. */
  String variation();
}
