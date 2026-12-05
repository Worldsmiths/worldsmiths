package io.github.worldsmiths.core.ui;

import io.github.worldsmiths.core.Input;

/**
 * Thin pointer helper for Slider drag (and later Scroll pan). Authors poll explicitly; the kit does
 * not auto-tick. Uses existing {@link Input#isTouched()} + coords only.
 */
public final class UiPointers {

  private UiPointers() {}

  /**
   * Applies held-touch drag onto a {@link Slider} under the pointer. Returns {@code true} when a
   * Slider consumed the interaction.
   */
  public static boolean poll(Input input, UiKit kit) {
    if (input == null || kit == null) {
      return false;
    }
    float x = input.getX();
    float y = input.getY();
    boolean touched = input.isTouched();
    if (kit instanceof FakeUiKit) {
      return ((FakeUiKit) kit).handlePointer(x, y, touched);
    }
    if (kit instanceof DefaultUiKit) {
      return ((DefaultUiKit) kit).handlePointer(x, y, touched);
    }
    return false;
  }
}
