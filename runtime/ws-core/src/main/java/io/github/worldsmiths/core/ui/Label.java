package io.github.worldsmiths.core.ui;

/** Read-only text leaf. */
public interface Label extends UiNode {

  String text();

  /** Sets typography role; default is {@link TextStyle.Role#BODY}. */
  Label role(TextStyle.Role role);
}
