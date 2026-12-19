package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.FakeActions;
import io.github.worldsmiths.core.FakeDraw2D;
import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.FakeUi;
import io.github.worldsmiths.core.Font;
import io.github.worldsmiths.core.Key;
import io.github.worldsmiths.core.PadButton;
import java.util.List;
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
  void keyboardArrowsSeedUiUpDownAndMoveVerticalFocus() {
    FakeEngineServices services = new FakeEngineServices();
    FakeActions actions = services.actions();
    FakeUiKit kit = new FakeUiKit();
    FocusScope focus = threeButtonRing(kit);
    assertEquals("a", focus.focusedId());

    actions.setKeyDown(Key.DOWN, true);
    actions.tick();
    assertTrue(actions.justPressed("ui_down"));
    assertFalse(actions.justPressed("ui_up"));
    assertFalse(actions.justPressed("ui_left"));
    assertFalse(actions.justPressed("ui_right"));
    UiActions.poll(actions, focus);
    assertEquals("b", focus.focusedId());

    actions.setKeyDown(Key.DOWN, false);
    actions.tick();
    actions.setKeyDown(Key.UP, true);
    actions.tick();
    assertTrue(actions.justPressed("ui_up"));
    assertFalse(actions.justPressed("ui_down"));
    UiActions.poll(actions, focus);
    assertEquals("a", focus.focusedId());

    actions.setKeyDown(Key.UP, false);
    actions.tick();
    actions.setKeyDown(Key.LEFT, true);
    actions.tick();
    assertTrue(actions.justPressed("ui_left"));
    assertFalse(actions.justPressed("ui_up"));
    assertFalse(actions.justPressed("ui_down"));
    actions.setKeyDown(Key.LEFT, false);
    actions.tick();
    actions.setKeyDown(Key.RIGHT, true);
    actions.tick();
    assertTrue(actions.justPressed("ui_right"));
    assertFalse(actions.justPressed("ui_up"));
    assertFalse(actions.justPressed("ui_down"));
  }

  @Test
  void escapeSeedsUiCancelAndPollDoesNotDismiss() {
    FakeEngineServices services = new FakeEngineServices();
    FakeActions actions = services.actions();
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Play", "OK");
    Button play = kit.button("play", "Play");
    ModalOverlay modal = kit.modalOverlay("settings");
    Button dismiss = modal.dismiss("dismiss", "OK");
    FocusScope focus = kit.focusScope();
    focus.add(play);
    focus.add(dismiss);
    kit.layout();
    assertEquals("dismiss", focus.focusedId(), "modal trap keeps focus inside the dialog");
    assertNotNull(modal.bounds());
    assertNotNull(dismiss.bounds());

    actions.setKeyDown(Key.ESCAPE, true);
    actions.tick();
    assertTrue(actions.justPressed("ui_cancel"));

    kit.clearCommands();
    UiActions.poll(actions, focus);
    UiPointers.poll(services.input(), kit);

    assertEquals("dismiss", focus.focusedId());
    assertNotNull(modal.bounds());
    assertNotNull(dismiss.bounds());
    for (FakeUiKit.Command cmd : kit.commands()) {
      assertFalse(
          cmd.kind == FakeUiKit.Command.Kind.ACTIVATE, "ui_cancel must not auto-dismiss");
    }
  }

  @Test
  void androidBackSeedsUiCancel() {
    FakeEngineServices services = new FakeEngineServices();
    FakeActions actions = services.actions();

    actions.setKeyDown(Key.BACK, true);
    actions.tick();
    assertTrue(actions.justPressed("ui_cancel"));
    assertTrue(actions.isDown("ui_cancel"));
    assertFalse(actions.justPressed("ui_accept"));
  }

  @Test
  void layoutAndDrawWithoutPollLeaveFocusUnchangedWhenEdgesFire() {
    FakeEngineServices services = new FakeEngineServices();
    FakeActions actions = services.actions();
    DefaultUiKit kit = new DefaultUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    FakeUi ui = new FakeUi();
    ui.putFont("fonts/hud.fnt");
    Font font = ui.createFont("fonts/hud.fnt");
    kit.bindMeasure(font);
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

  @Test
  void pollStepsFocusedSliderViaUiRightLeftDevicePath() {
    FakeEngineServices services = new FakeEngineServices();
    FakeActions actions = services.actions();
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Volume");
    HBox row = kit.hbox("vol-row");
    row.add(kit.label("vol-label", "Volume"));
    Slider vol = kit.slider("volume").min(0f).max(1f).step(0.05f).value(0.5f);
    row.add(vol);
    FocusScope focus = kit.focusScope();
    focus.add(vol);
    kit.layout();
    kit.clearCommands();

    actions.setKeyDown(Key.RIGHT, true);
    actions.tick();
    assertTrue(actions.justPressed("ui_right"));
    UiActions.poll(actions, focus);
    assertEquals(0.55f, vol.value(), 0.0001f);
    assertTrue(containsValue(kit.commands(), "volume", 0.55f));
    assertEquals("volume", focus.focusedId());

    actions.setKeyDown(Key.RIGHT, false);
    actions.tick();
    kit.clearCommands();

    actions.setPadButtonDown(PadButton.DPAD_LEFT, true);
    actions.tick();
    assertTrue(actions.justPressed("ui_left"));
    UiActions.poll(actions, focus);
    assertEquals(0.5f, vol.value(), 0.0001f);
    assertTrue(containsValue(kit.commands(), "volume", 0.5f));
  }

  @Test
  void pollMovesHBoxFocusableSiblingsWhenNotSlider() {
    FakeEngineServices services = new FakeEngineServices();
    FakeActions actions = services.actions();
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "A", "B");
    HBox row = kit.hbox("row");
    Button a = kit.button("a", "A");
    Button b = kit.button("b", "B");
    row.add(a);
    row.add(b);
    FocusScope focus = kit.focusScope();
    focus.add(a);
    focus.add(b);
    kit.layout();
    assertEquals("a", focus.focusedId());

    actions.setKeyDown(Key.RIGHT, true);
    actions.tick();
    UiActions.poll(actions, focus);
    assertEquals("b", focus.focusedId());

    actions.setKeyDown(Key.RIGHT, false);
    actions.tick();
    actions.setKeyDown(Key.LEFT, true);
    actions.tick();
    UiActions.poll(actions, focus);
    assertEquals("a", focus.focusedId());
  }

  private static boolean containsValue(List<FakeUiKit.Command> commands, String id, float value) {
    for (FakeUiKit.Command cmd : commands) {
      if (cmd.kind == FakeUiKit.Command.Kind.VALUE
          && id.equals(cmd.id)
          && Math.abs(cmd.value - value) < 0.0001f) {
        return true;
      }
    }
    return false;
  }
}
