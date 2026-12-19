package io.github.worldsmiths.core.ui;

/**
 * Viewport container with one {@link UiNode} child, content offset, and optional follow_focus. Hit
 * testing clips to the viewport; paint uses Draw2D scissor around content.
 */
public interface Scroll extends UiNode {

  /** Scroll axis; default {@link Axis#VERTICAL}. */
  enum Axis {
    VERTICAL,
    HORIZONTAL
  }

  /**
   * Sets the single content child. Re-adding the same child is idempotent. A second distinct child
   * throws {@link io.github.worldsmiths.core.EngineException} and leaves the first child in place.
   * On {@link Axis#VERTICAL}, content may be taller than the viewport; on {@link Axis#HORIZONTAL},
   * wider than the viewport.
   */
  Scroll add(UiNode child);

  /** Unparent the content child and dispose that subtree. */
  Scroll remove(UiNode child);

  Axis axis();

  Scroll axis(Axis axis);

  /** Main-axis content offset in logical px (vertical: positive reveals lower content; horizontal: positive reveals content to the right). */
  float offset();

  /** Sets main-axis content offset; clamped to content range on layout. */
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

  /**
   * Fixed viewport width in logical px for {@link Axis#HORIZONTAL}. When unset ({@code <= 0}),
   * layout uses remaining content width for root Scrolls.
   */
  float viewportWidth();

  Scroll viewportWidth(float width);
}
