package io.github.worldsmiths.core.ui;

/** Read-only text leaf. */
public interface Label extends UiNode {

  String text();

  /** Sets typography role; default is {@link TextStyle.Role#BODY}. */
  Label role(TextStyle.Role role);

  /**
   * When {@code true}, a width clamp grows this label by whole lines and paint does not ellipsize.
   * Default {@code false} keeps single-line ellipsis under a narrow {@link VBox}.
   */
  Label wrap(boolean enabled);
}
