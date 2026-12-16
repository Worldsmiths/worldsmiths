package io.github.worldsmiths.core.ui;

/**
 * Textured icon leaf. Not focusable. Paints with {@link io.github.worldsmiths.core.Draw2D#texturedRect}.
 *
 * <p>{@link #size(float, float)} is required before {@link UiKit#layout()}. Width and height are
 * logical pixels, multiplied by {@code uiScale} once at layout. A path that {@link
 * io.github.worldsmiths.core.Textures} cannot resolve fails closed with {@code EngineException}.
 */
public interface Image extends UiNode {

  /**
   * Logical width and height in pixels, multiplied by {@code uiScale} at layout. Non-finite or
   * negative values fail closed with {@code EngineException}.
   */
  Image size(float width, float height);
}
