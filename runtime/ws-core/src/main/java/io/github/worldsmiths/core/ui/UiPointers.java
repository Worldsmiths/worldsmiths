package io.github.worldsmiths.core.ui;

import io.github.worldsmiths.core.Input;

/**
 * Thin pointer helper for Slider drag, Scroll pan, and same-target release activate. Authors poll
 * each frame. A pan past {@link #PAN_THRESHOLD} suppresses child activate for that gesture; drag-off
 * (release on a different target than press) also cancels. Uses {@link Input} touch edges + coords;
 * the kit does not auto-tick.
 */
public final class UiPointers {

  /** Logical-px movement that turns a press into a pan (no child activate). */
  public static final float PAN_THRESHOLD = 8f;

  /**
   * Logical px applied per unit of {@link io.github.worldsmiths.core.Input#getScrollY()} when the
   * pointer is over a {@link Scroll}. Positive scroll increases {@link Scroll#offset()}.
   */
  public static final float WHEEL_STEP = 48f;

  private static boolean tracking;
  private static boolean panning;
  private static float startX;
  private static float startY;
  private static float lastY;
  private static UiSession.SessionScroll activeScroll;
  /** Hit id latched on pointer down for same-target release activate. */
  private static String latchedId;

  private UiPointers() {}

  /**
   * Applies held-pointer Scroll pan and/or Slider drag, and completes same-target release activate.
   *
   * @return activated {@link UiHit} when a same-target release click completes this frame;
   *     {@link UiHit#none()} otherwise (including pan/drag frames and drag-off / pan-suppressed
   *     release)
   */
  public static UiHit poll(Input input, UiKit kit) {
    UiSession session = sessionOf(kit);
    if (input == null || kit == null || session == null) {
      return UiHit.none();
    }
    float x = input.getX();
    float y = input.getY();
    applyWheel(session, input, x, y);

    if (!input.isTouched()) {
      if (tracking && input.justReleased()) {
        return finishClick(session, kit, x, y);
      }
      clearGesture(session, kit, x, y);
      return UiHit.none();
    }

    if (!tracking) {
      tracking = true;
      panning = false;
      startX = x;
      startY = y;
      lastY = y;
      activeScroll = findScrollAt(session, x, y);
      session.setSuppressActivate(false);
      latchedId = session.probeId(x, y);
      // First frame: allow Slider seek immediately when not on a Scroll.
      if (activeScroll == null) {
        dragSlider(kit, x, y);
      }
      return UiHit.none();
    }

    float dx = x - startX;
    float dy = y - startY;
    if (!panning
        && activeScroll != null
        && (Math.abs(dx) >= PAN_THRESHOLD || Math.abs(dy) >= PAN_THRESHOLD)) {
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
      return UiHit.none();
    }
    lastY = y;
    // Not panning a Scroll: allow Slider drag under the pointer.
    dragSlider(kit, x, y);
    return UiHit.none();
  }

  private static UiHit finishClick(UiSession session, UiKit kit, float x, float y) {
    boolean wasPan = panning;
    String downId = latchedId;
    clearGestureState();
    session.setSuppressActivate(false);
    endSliderDrag(kit, x, y);

    if (wasPan || downId == null) {
      return UiHit.none();
    }
    String upId = session.probeId(x, y);
    if (!downId.equals(upId)) {
      return UiHit.none();
    }
    return session.hit(x, y);
  }

  private static void clearGesture(UiSession session, UiKit kit, float x, float y) {
    clearGestureState();
    session.setSuppressActivate(false);
    endSliderDrag(kit, x, y);
  }

  private static void clearGestureState() {
    tracking = false;
    panning = false;
    activeScroll = null;
    latchedId = null;
  }

  private static void endSliderDrag(UiKit kit, float x, float y) {
    if (kit instanceof FakeUiKit) {
      ((FakeUiKit) kit).handlePointer(x, y, false);
    } else if (kit instanceof DefaultUiKit) {
      ((DefaultUiKit) kit).handlePointer(x, y, false);
    }
  }

  private static boolean dragSlider(UiKit kit, float x, float y) {
    if (kit instanceof FakeUiKit) {
      return ((FakeUiKit) kit).handlePointer(x, y, true);
    }
    if (kit instanceof DefaultUiKit) {
      return ((DefaultUiKit) kit).handlePointer(x, y, true);
    }
    return false;
  }

  /** Resets gesture state (tests). */
  public static void reset() {
    clearGestureState();
    startX = 0f;
    startY = 0f;
    lastY = 0f;
  }

  private static void applyWheel(UiSession session, Input input, float x, float y) {
    float scrollY = input.getScrollY();
    if (scrollY == 0f) {
      return;
    }
    UiSession.SessionScroll scroll = findScrollAt(session, x, y);
    if (scroll == null) {
      return;
    }
    scroll.offsetY += scrollY * WHEEL_STEP;
    session.applyScrollOffset(scroll);
  }

  /** Innermost Scroll whose viewport contains the point, if any. */
  private static UiSession.SessionScroll findScrollAt(UiSession session, float x, float y) {
    UiSession.SessionScroll found = null;
    for (UiSession.SessionScroll scroll : session.scrolls()) {
      if (scroll.bounds != null && scroll.bounds.contains(x, y)) {
        found = scroll;
      }
    }
    return found;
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
