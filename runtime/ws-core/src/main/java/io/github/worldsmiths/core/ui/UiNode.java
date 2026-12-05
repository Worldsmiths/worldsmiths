package io.github.worldsmiths.core.ui;

/** Retained widget in a UiKit session tree (leaf or container). */
public interface UiNode {

  String id();

  UiBounds bounds();
}
