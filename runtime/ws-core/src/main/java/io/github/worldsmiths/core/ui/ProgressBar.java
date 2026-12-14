package io.github.worldsmiths.core.ui;

/** Determinate progress leaf. Invalid min&gt;max or non-finite fails closed with {@code EngineException}. */
public interface ProgressBar extends UiNode {

  float value();

  ProgressBar value(float value);

  float min();

  ProgressBar min(float min);

  float max();

  ProgressBar max(float max);
}
