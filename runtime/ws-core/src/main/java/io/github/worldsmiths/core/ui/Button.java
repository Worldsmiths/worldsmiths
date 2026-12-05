package io.github.worldsmiths.core.ui;

/** Focusable action leaf. */
public interface Button extends Focusable {

  String label();

  Button enabled(boolean enabled);

  /** Sets typography role; default is {@link TextStyle.Role#BODY}. */
  Button role(TextStyle.Role role);
}
