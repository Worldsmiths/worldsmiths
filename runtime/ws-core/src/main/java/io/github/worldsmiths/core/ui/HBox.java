package io.github.worldsmiths.core.ui;

/** Horizontal row container; children laid out left-to-right in add order. */
public interface HBox extends UiNode {

  HBox add(UiNode child);

  /** Unparent {@code child} and dispose that subtree. */
  HBox remove(UiNode child);

  /**
   * Inter-child spacing in logical px, multiplied by {@code uiScale} at layout. Default is 8.
   * {@code 0} packs children flush. Negative or non-finite values fail closed with {@code
   * EngineException}. Does not change the gap after this box when it is a root.
   */
  HBox gap(float logicalPx);

  /**
   * Uniform inset on all sides in logical px, multiplied by {@code uiScale} at layout. Default is
   * 0. Gap, align, and expand apply inside the padded area. Negative or non-finite values fail
   * closed with {@code EngineException}.
   */
  HBox pad(float logicalPx);

  /** Stretch {@code child} across leftover main-axis (width) after natural packing. */
  HBox expand(UiNode child);

  /** Cross-axis (vertical) alignment; default {@link Align#STRETCH}. */
  HBox align(Align align);
}
