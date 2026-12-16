package io.github.worldsmiths.core.ui;

/** Focusable boolean leaf. */
public interface Toggle extends Focusable {

  boolean checked();

  Toggle checked(boolean checked);

  Toggle enabled(boolean enabled);

  /**
   * Pointer release on {@code label} flips this toggle and moves focus here. The label stays out of
   * the focus ring. {@link UiKit#clear()} drops the link.
   */
  Toggle labelledBy(Label label);
}
