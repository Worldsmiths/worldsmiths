package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.FakeActions;
import io.github.worldsmiths.core.FakeDraw2D;
import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.FakeUi;
import io.github.worldsmiths.core.Font;
import io.github.worldsmiths.core.Key;
import io.github.worldsmiths.core.PadButton;
import org.junit.jupiter.api.Test;

class UiActionsTest {

  private static void seedAllText(FakeUiKit kit, String... texts) {
    for (String t : texts) {
      kit.seedMeasureAdvance(t, Math.max(UiSession.MIN_HIT, t.length() * 8f));
    }
  }

  private static FocusScope threeButtonRing(FakeUiKit kit) {
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "A", "B", "C");
    VBox menu = kit.vbox("menu");
    Button a = kit.button("a", "A");
    Button b = kit.button("b", "B");
    Button c = kit.button("c", "C");
    menu.add(a);
    menu.add(b);
    menu.add(c);
    FocusScope focus = kit.focusScope();
    focus.add(a);
    focus.add(b);
    focus.add(c);
    kit.layout();
    return focus;
  }

  @Test
  void pollMovesFocusNextViaTabDevicePathAndTick() {
    FakeEngineServices services = new FakeEngineServices();
    FakeActions actions = services.actions();
    FakeUiKit kit = new FakeUiKit();
    FocusScope focus = threeButtonRing(kit);
    assertEquals("a", focus.focusedId());

    actions.setKeyDown(Key.TAB, true);
    actions.tick();
    assertTrue(actions.justPressed("ui_focus_next"));

    UiActions.poll(actions, focus);
    assertEquals("b", focus.focusedId());
  }

  @Test
  void pollMovesFocusPrevViaShiftTabDevicePathAndTick() {
    FakeEngineServices services = new FakeEngineServices();
    FakeActions actions = services.actions();
    FakeUiKit kit = new FakeUiKit();
    FocusScope focus = threeButtonRing(kit);
    focus.focusNext(); // a → b
    assertEquals("b", focus.focusedId());

    actions.setKeyDown(Key.SHIFT_LEFT, true);
    actions.setKeyDown(Key.TAB, true);
    actions.tick();
    assertTrue(actions.justPressed("ui_focus_prev"));
    // Shift+Tab also edges ui_focus_next (TAB alone); prev must win.
    assertTrue(actions.justPressed("ui_focus_next"));

    UiActions.poll(actions, focus);
    assertEquals("a", focus.focusedId());
  }

  @Test
  void pollMovesFocusUpDownViaPadDevicePathAndTick() {
    FakeEngineServices services = new FakeEngineServices();
    FakeActions actions = services.actions();
    FakeUiKit kit = new FakeUiKit();
    FocusScope focus = threeButtonRing(kit);
    focus.focusNext(); // a → b
    assertEquals("b", focus.focusedId());

    actions.setPadButtonDown(PadButton.DPAD_DOWN, true);
    actions.tick();
    assertTrue(actions.justPressed("ui_down"));
    UiActions.poll(actions, focus);
    assertEquals("c", focus.focusedId());

    actions.setPadButtonDown(PadButton.DPAD_DOWN, false);
    actions.tick();

    actions.setPadButtonDown(PadButton.DPAD_UP, true);
    actions.tick();
    assertTrue(actions.justPressed("ui_up"));
    UiActions.poll(actions, focus);
    assertEquals("b", focus.focusedId());

    actions.setPadButtonDown(PadButton.DPAD_UP, false);
    actions.tick();
    actions.setPadButtonDown(PadButton.DPAD_UP, true);
    actions.tick();
    UiActions.poll(actions, focus);
    assertEquals("a", focus.focusedId());
  }

  @Test
  void layoutAndDrawWithoutPollLeaveFocusUnchangedWhenEdgesFire() {
    FakeEngineServices services = new FakeEngineServices();
    FakeActions actions = services.actions();
    DefaultUiKit kit = new DefaultUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    VBox menu = kit.vbox("menu");
    Button a = kit.button("a", "A");
    Button b = kit.button("b", "B");
    menu.add(a);
    menu.add(b);
    FocusScope focus = kit.focusScope();
    focus.add(a);
    focus.add(b);
    kit.layout();
    assertEquals("a", focus.focusedId());

    actions.setKeyDown(Key.TAB, true);
    actions.tick();
    assertTrue(actions.justPressed("ui_focus_next"));

    FakeDraw2D draw2d = new FakeDraw2D();
    FakeUi ui = new FakeUi();
    ui.putFont("fonts/hud.fnt");
    Font font = ui.createFont("fonts/hud.fnt");
    kit.layout();
    kit.draw(draw2d, font);

    assertEquals("a", focus.focusedId());
  }

  @Test
  void pollDoesNotActivateOnUiAccept() {
    FakeEngineServices services = new FakeEngineServices();
    FakeActions actions = services.actions();
    FakeUiKit kit = new FakeUiKit();
    FocusScope focus = threeButtonRing(kit);
    assertEquals("a", focus.focusedId());

    actions.setKeyDown(Key.ENTER, true);
    actions.tick();
    assertTrue(actions.justPressed("ui_accept"));

    kit.clearCommands();
    UiActions.poll(actions, focus);

    assertEquals("a", focus.focusedId());
    for (FakeUiKit.Command cmd : kit.commands()) {
      assertTrue(cmd.kind != FakeUiKit.Command.Kind.ACTIVATE, "poll must not activate");
    }
  }
}
