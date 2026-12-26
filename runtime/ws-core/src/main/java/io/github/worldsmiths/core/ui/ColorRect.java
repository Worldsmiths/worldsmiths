package io.github.worldsmiths.core.ui;

/**
 * Art-free color fill leaf. Not focusable. Paints with {@link io.github.worldsmiths.core.Draw2D#rect}
 * (or an internal disk for {@link Shape#CIRCLE}).
 *
 * <p>{@link #size(float, float)} is required before {@link UiKit#layout()}. Width and height are
 * logical pixels, multiplied by {@code uiScale} once at layout. Unset {@link #color} is opaque
 * white. Live color updates in place without rebuilding the tree.
 */
public interface ColorRect extends UiNode {

  /** Fill shape. Default is {@link #RECT}. {@link #CIRCLE} requires equal width and height. */
  enum Shape {
    RECT,
    CIRCLE
  }

  /**
   * Logical width and height in pixels, multiplied by {@code uiScale} at layout. Non-finite or
   * negative values fail closed with {@code EngineException}.
   */
  ColorRect size(float width, float height);

  /**
   * Live fill color. Non-finite components fail closed at set time. Unset color is opaque white
   * {@code 1, 1, 1, 1}.
   */
  ColorRect color(float r, float g, float b, float a);

  /** Default {@link Shape#RECT}. {@link Shape#CIRCLE} paints a disk inside an equal-sided square. */
  ColorRect shape(Shape shape);
}
