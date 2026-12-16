package io.github.worldsmiths.core.ui;

import io.github.worldsmiths.core.Input;

/**
 * Thin pointer helper for Slider drag, Scroll pan, wheel, and same-target release activate. Authors
 * poll each frame. Gesture state lives on the {@link UiSession} behind the kit, so two kits do not
 * share a drag. A pan past {@link #PAN_THRESHOLD} suppresses child activate for that gesture;
 * drag-off (release on a different target than press) also cancels. Uses {@link Input} touch edges,
 * coords, and {@link Input#getScrollY()} / {@link Input#getScrollX()} (axis-matched per
 * {@link Scroll#axis()}); the kit does not auto-tick.
 */
public final class UiPointers {

  /** Logical-px movement that turns a press into a pan (no child activate). */
  public static final float PAN_THRESHOLD = 8f;

  /**
   * Logical px applied per unit of axis-matched wheel delta when the pointer is over a {@link
   * Scroll}. Positive wheel increases {@link Scroll#offset()} on the scroll main axis.
   */
  public static final float WHEEL_STEP = 48f;

  private UiPointers() {}

  /**
   * Applies wheel, held-pointer Scroll pan and/or Slider drag, and completes same-target release
   * activate.
   *
   * @return activated {@link UiHit} when a same-target release click completes this frame;
   *     {@link UiHit#none()} otherwise (including pan/drag frames and drag-off / pan-suppressed
   *     release)
   */
  public static UiHit poll(Input input, UiKit kit) {
    if (input == null || !(kit instanceof SessionUiKit)) {
      return UiHit.none();
    }
    UiSession session = ((SessionUiKit) kit).session;
    if (session == null) {
      return UiHit.none();
    }
    return session.pollPointers(input);
  }

  /**
   * No-op. Gesture state is stored on each session and ends when that kit is cleared or the gesture
   * finishes. Kept so existing callers can still invoke it.
   */
  public static void reset() {}
}
