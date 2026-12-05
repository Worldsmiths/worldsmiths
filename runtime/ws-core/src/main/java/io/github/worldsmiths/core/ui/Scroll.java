package io.github.worldsmiths.core.ui;

/**
 * Viewport container with one {@link UiNode} child, content offset, and optional follow_focus. Hit
 * testing clips to the viewport; paint uses Draw2D scissor around content.
 */
public interface Scroll extends UiNode {

  /**
   * Sets the single content child (replaces any prior child). Content may be taller than the
   * viewport.
   */
  Scroll add(UiNode child);

  /** Vertical content offset in logical px (positive reveals lower content). */
  float offset();

  /** Sets vertical content offset; clamped to content range on layout. */
  Scroll offset(float offset);

  /** When true, focus into an off-viewport descendant adjusts {@link #offset()}. Default false. */
  boolean followFocus();

  Scroll followFocus(boolean enabled);

  /**
   * Fixed viewport height in logical px. When unset ({@code <= 0}), layout uses remaining content
   * height for root Scrolls.
   */
  float viewportHeight();

  Scroll viewportHeight(float height);
}
