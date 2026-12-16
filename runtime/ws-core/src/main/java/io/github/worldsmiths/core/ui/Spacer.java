package io.github.worldsmiths.core.ui;

/**
 * Empty layout leaf. Occupies a fixed main-axis extent and paints nothing. Not focusable.
 *
 * <p>In a {@link VBox} the size is height and width is 0. In an {@link HBox} the size is width and
 * height is 0. {@link #size(float)} is required before {@link UiKit#layout()}.
 */
public interface Spacer extends UiNode {

  /**
   * Main-axis extent in logical px, multiplied by {@code uiScale} at layout. Negative or
   * non-finite values fail closed with {@code EngineException}.
   */
  Spacer size(float logicalPx);
}
