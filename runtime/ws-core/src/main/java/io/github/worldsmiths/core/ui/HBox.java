package io.github.worldsmiths.core.ui;

/** Horizontal row container; children laid out left-to-right in add order. */
public interface HBox extends UiNode {

  HBox add(UiNode child);
}
