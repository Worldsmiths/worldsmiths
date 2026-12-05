package io.github.worldsmiths.core.ui;

import io.github.worldsmiths.core.Input;

/**
 * Thin pointer helper for Scroll pan (and later Slider drag). Authors poll each frame; when the
 * gesture is consumed by a pan past {@link #PAN_THRESHOLD}, they must not activate the child under
 * the finger.
 */
public final class UiPointers {

  /** Logical-px movement that turns a press into a pan (no child activate). */
  public static final float PAN_THRESHOLD = 8f;

  private static boolean tracking;
  private static boolean panning;
  private static float startX;
  private static float startY;
  private static float lastY;
  private static UiSession.SessionScroll activeScroll;

  private UiPointers() {}

  /**
   * Applies held-pointer pan onto a Scroll under the pointer. Returns {@code true} when the gesture
   * was consumed as a pan (past threshold) so the author must skip edged activate / {@link
   * UiKit#hit} activation for this gesture.
   */
  public static boolean poll(Input input, UiKit kit) {
    UiSession session = sessionOf(kit);
    if (input == null || session == null) {
      return false;
    }
    float x = input.getX();
    float y = input.getY();
    if (!input.isTouched()) {
      boolean wasPan = panning;
      tracking = false;
      panning = false;
      activeScroll = null;
      session.setSuppressActivate(false);
      return wasPan;
    }
    if (!tracking) {
      tracking = true;
      panning = false;
      startX = x;
      startY = y;
      lastY = y;
      activeScroll = findScrollAt(session, x, y);
      session.setSuppressActivate(false);
      return false;
    }
    float dx = x - startX;
    float dy = y - startY;
    if (!panning && (Math.abs(dx) >= PAN_THRESHOLD || Math.abs(dy) >= PAN_THRESHOLD)) {
      panning = true;
      session.setSuppressActivate(true);
    }
    if (panning && activeScroll != null) {
      float deltaY = y - lastY;
      // Drag finger down → content follows → offset decreases (reveal upper content).
      activeScroll.offsetY -= deltaY;
      session.applyScrollOffset(activeScroll);
      lastY = y;
      session.setSuppressActivate(true);
      return true;
    }
    lastY = y;
    return panning;
  }

  /** Resets gesture state (tests). */
  public static void reset() {
    tracking = false;
    panning = false;
    activeScroll = null;
    startX = 0f;
    startY = 0f;
    lastY = 0f;
  }

  private static UiSession.SessionScroll findScrollAt(UiSession session, float x, float y) {
    for (UiSession.SessionScroll scroll : session.scrolls()) {
      if (scroll.bounds != null && scroll.bounds.contains(x, y)) {
        return scroll;
      }
    }
    return null;
  }

  private static UiSession sessionOf(UiKit kit) {
    if (kit instanceof FakeUiKit) {
      return ((FakeUiKit) kit).session;
    }
    if (kit instanceof DefaultUiKit) {
      return ((DefaultUiKit) kit).session;
    }
    return null;
  }
}
