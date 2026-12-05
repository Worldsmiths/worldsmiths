package io.github.worldsmiths.core.ui;

/** Focusable action leaf. */
public interface Button extends Focusable {

  String label();

  Button enabled(boolean enabled);
}
