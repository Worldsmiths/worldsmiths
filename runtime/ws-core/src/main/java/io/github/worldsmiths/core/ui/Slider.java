package io.github.worldsmiths.core.ui;

/** Focusable range leaf. Invalid min&gt;max or NaN fails closed with {@code EngineException}. */
public interface Slider extends Focusable, Labellable {

  float value();

  Slider value(float value);

  float min();

  Slider min(float min);

  float max();

  Slider max(float max);

  float step();

  Slider step(float step);

  Slider enabled(boolean enabled);

  /**
   * Pointer release on {@code label} focuses this slider for drag and does not change value from that
   * release alone. The label stays out of the focus ring. {@link UiKit#clear()} drops the link.
   */
  @Override
  Slider labelledBy(Label label);
}
