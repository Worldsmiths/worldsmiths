package io.github.worldsmiths.core.ui;

/** Vertical stack container; children laid out top-to-bottom in add order. */
public interface VBox extends UiNode {

  VBox add(UiNode child);

  /** Stretch {@code child} across leftover main-axis (height) after natural packing. */
  VBox expand(UiNode child);

  /** Cross-axis (horizontal) alignment; default {@link Align#STRETCH}. */
  VBox align(Align align);
}
