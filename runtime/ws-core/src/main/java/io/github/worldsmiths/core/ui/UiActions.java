package io.github.worldsmiths.core.ui;

import io.github.worldsmiths.core.Actions;

/**
 * Pure helper that maps UI action edges onto a {@link FocusScope}. Does not own the Actions bag and
 * does not call {@link FocusScope#activateFocused()} — authors poll explicitly and own accept.
 */
public final class UiActions {

  private UiActions() {}

  /**
   * Applies justPressed focus-navigation edges to {@code focus}. Does not tick Actions and does not
   * activate.
   */
  public static void poll(Actions actions, FocusScope focus) {
    // Prefer prev when Shift+Tab edges both ui_focus_prev and ui_focus_next (TAB alone).
    if (actions.justPressed("ui_focus_prev")) {
      focus.focusPrev();
    } else if (actions.justPressed("ui_focus_next")) {
      focus.focusNext();
    }
    if (actions.justPressed("ui_up")) {
      focus.focusUp();
    } else if (actions.justPressed("ui_down")) {
      focus.focusDown();
    }
    if (actions.justPressed("ui_left")) {
      focus.focusLeft();
    } else if (actions.justPressed("ui_right")) {
      focus.focusRight();
    }
  }
}
