package io.github.worldsmiths.core.ui;

/** Focusable labeled boolean leaf (checkbox chrome; distinct from unlabeled {@link Toggle} switch). */
public interface CheckBox extends Focusable {

  String label();

  boolean checked();

  CheckBox checked(boolean checked);

  CheckBox enabled(boolean enabled);
}
