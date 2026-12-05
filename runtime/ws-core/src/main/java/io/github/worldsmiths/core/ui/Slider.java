package io.github.worldsmiths.core.ui;

/** Focusable range leaf. Invalid min&gt;max or NaN fails closed with {@code EngineException}. */
public interface Slider extends Focusable {

  float value();

  Slider value(float value);

  float min();

  Slider min(float min);

  float max();

  Slider max(float max);

  float step();

  Slider step(float step);

  Slider enabled(boolean enabled);
}
