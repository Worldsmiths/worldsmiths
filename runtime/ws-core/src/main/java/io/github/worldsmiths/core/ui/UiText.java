package io.github.worldsmiths.core.ui;

import io.github.worldsmiths.core.Actions;
import io.github.worldsmiths.core.Input;
import io.github.worldsmiths.core.Key;

/**
 * Pure helper that drains {@link Input#chars()} into a focused {@link TextField} and applies text
 * edit keys. Call <strong>once per frame</strong> — a second poll in the same frame would
 * double-apply characters and Backspace. Does not tick Actions.
 *
 * <p>When a TextField is focused: printable {@code chars()} (including Space) insert at the caret;
 * Space does <em>not</em> activate; Enter records ACTIVATE/commit and keeps focus by default;
 * Backspace deletes via {@link Input#isKeyJustPressed(Key)} on {@link Key#BACKSPACE} (held
 * Backspace does not repeat every poll; control char 8 is filtered from {@code chars()}).
 * Left/right caret motion stays on {@link UiActions} → {@link FocusScope} steal — call {@link
 * UiActions#poll} in the same update loop.
 */
public final class UiText {

  private UiText() {}

  /**
   * Applies text input for the focused enabled {@link TextField}, if any. No-op when focus is
   * elsewhere or {@code focus} is not a session scope.
   */
  public static void poll(Input input, Actions actions, FocusScope focus) {
    if (input == null || actions == null || !(focus instanceof UiSession.SessionFocusScope)) {
      return;
    }
    UiSession.SessionFocusScope scope = (UiSession.SessionFocusScope) focus;
    scope.rejectIfUpdateConsumedText(input);
    apply(input, actions, focus);
    scope.markTextConsumedByPoll(input);
  }

  /** Shared text apply for {@link #poll} and {@link UiKit#update}. */
  static void apply(Input input, Actions actions, FocusScope focus) {
    if (input == null || actions == null || !(focus instanceof UiSession.SessionFocusScope)) {
      return;
    }
    UiSession.SessionFocusScope scope = (UiSession.SessionFocusScope) focus;
    UiSession.SessionTextField field = scope.focusedTextField();
    if (field == null || !field.enabled()) {
      return;
    }

    CharSequence typed = input.chars();
    if (typed != null && typed.length() > 0) {
      field.insertAtCaret(typed.toString());
    }

    if (input.isKeyJustPressed(Key.BACKSPACE)) {
      field.deleteBeforeCaret();
    }

    if (actions.justPressed("ui_accept")) {
      if (input.isKeyDown(Key.ENTER)) {
        scope.activateFocused();
      } else if (input.isKeyDown(Key.SPACE)) {
        // Space character normally arrives via chars(); insert only when the host omitted it.
        if (typed == null || typed.toString().indexOf(' ') < 0) {
          field.insertAtCaret(" ");
        }
      }
    }
  }
}
