package io.github.worldsmiths.core.ui;

/** Focusable labeled exclusive option; must live under a {@link RadioGroup}. */
public interface Radio extends Focusable {

  String label();

  boolean selected();

  Radio enabled(boolean enabled);
}
