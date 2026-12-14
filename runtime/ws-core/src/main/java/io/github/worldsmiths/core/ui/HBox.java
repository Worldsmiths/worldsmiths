package io.github.worldsmiths.core.ui;

/** Horizontal row container; children laid out left-to-right in add order. */
public interface HBox extends UiNode {

  HBox add(UiNode child);

  /** Stretch {@code child} across leftover main-axis (width) after natural packing. */
  HBox expand(UiNode child);

  /** Cross-axis (vertical) alignment; default {@link Align#STRETCH}. */
  HBox align(Align align);
}
