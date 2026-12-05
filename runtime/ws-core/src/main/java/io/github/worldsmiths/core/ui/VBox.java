package io.github.worldsmiths.core.ui;

/** Vertical stack container; children laid out top-to-bottom in add order. */
public interface VBox extends UiNode {

  VBox add(UiNode child);
}
