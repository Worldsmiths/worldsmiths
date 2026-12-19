package io.github.worldsmiths.core.ui;

/** Vertical stack container; children laid out top-to-bottom in add order. */
public interface VBox extends UiNode {

  VBox add(UiNode child);

  /** Unparent {@code child} and dispose that subtree. */
  VBox remove(UiNode child);

  /**
   * Inter-child spacing in logical px, multiplied by {@code uiScale} at layout. Default is 8.
   * {@code 0} packs children flush. Negative or non-finite values fail closed with {@code
   * EngineException}. Does not change the gap after this box when it is a root.
   */
  VBox gap(float logicalPx);

  /**
   * Uniform inset on all sides in logical px, multiplied by {@code uiScale} at layout. Default is
   * 0. Gap, align, and expand apply inside the padded area. Negative or non-finite values fail
   * closed with {@code EngineException}.
   */
  VBox pad(float logicalPx);

  /** Stretch {@code child} across leftover main-axis (height) after natural packing. */
  VBox expand(UiNode child);

  /** Cross-axis (horizontal) alignment; default {@link Align#STRETCH}. */
  VBox align(Align align);
}
