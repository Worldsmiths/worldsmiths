package io.github.worldsmiths.core.ui;

/**
 * Fixed-column grid container; children pack row-major in add order.
 *
 * <p>When {@link #cellSize(float)} is unset, each column width is the max natural width of children
 * in that column and each row height is the max natural height in that row (ragged inventories).
 * When set, every cell is that equal logical size (× {@code uiScale} at layout).
 */
public interface Grid extends UiNode {

  Grid add(UiNode child);

  /** Unparent {@code child} and dispose that subtree. */
  Grid remove(UiNode child);

  /**
   * Column count for row-major packing. Required before {@code layout}; unset or {@code n < 1}
   * fails closed with {@code EngineException} ({@code n < 1} at set, unset at layout).
   */
  Grid columns(int n);

  /**
   * Inter-cell spacing in logical px, multiplied by {@code uiScale} at layout. Default is 8.
   * Negative or non-finite values fail closed with {@code EngineException}.
   */
  Grid gap(float logicalPx);

  /**
   * Uniform inset on all sides in logical px, multiplied by {@code uiScale} at layout. Default is
   * 0. Negative or non-finite values fail closed with {@code EngineException}.
   */
  Grid pad(float logicalPx);

  /**
   * Optional equal cell size in logical px (width and height), multiplied by {@code uiScale} at
   * layout. When unset, uses max-natural per track. Negative or non-finite values fail closed with
   * {@code EngineException}.
   */
  Grid cellSize(float logicalPx);
}
