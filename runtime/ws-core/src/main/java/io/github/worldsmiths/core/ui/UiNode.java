package io.github.worldsmiths.core.ui;

/** Retained widget in a UiKit session tree (leaf or container). */
public interface UiNode {

  String id();

  UiBounds bounds();

  /**
   * Hide or show this node. Hidden nodes skip layout, hit, draw, and focus. Default is visible.
   */
  UiNode visible(boolean visible);

  boolean visible();
}
