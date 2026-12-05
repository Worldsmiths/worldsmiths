package io.github.worldsmiths.core.ui;

/** Focusable boolean leaf. */
public interface Toggle extends Focusable {

  boolean checked();

  Toggle checked(boolean checked);

  Toggle enabled(boolean enabled);
}
