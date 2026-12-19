package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.FakeActions;
import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.FakeInput;
import io.github.worldsmiths.core.Key;
import io.github.worldsmiths.core.PadButton;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Optional UiKit.update: nav/pointer/text without ticking Actions or activating ordinary buttons. */
class UiKitUpdateTest {

  private static void seedAllText(FakeUiKit kit, String... texts) {
    for (String t : texts) {
      kit.seedMeasureAdvance(t, Math.max(UiSession.MIN_HIT, t.length() * 8f));
    }
  }

  private static boolean containsActivate(List<FakeUiKit.Command> commands, String id) {
    for (FakeUiKit.Command cmd : commands) {
      if (cmd.kind == FakeUiKit.Command.Kind.ACTIVATE && id.equals(cmd.id)) {
        return true;
      }
    }
    return false;
  }

  @Test
  void updateDoesNotTickActionsOrActivateOrdinaryButtons() {
    FakeEngineServices services = new FakeEngineServices();
    FakeActions actions = services.actions();
    FakeInput input = services.input();
    FakeUiKit kit = new FakeUiKit();
    kit.setTheme(Theme.defaults());
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Play");
    Button play = kit.button("play", "Play");
    FocusScope focus = kit.focusScope();
    focus.add(play);
    kit.layout();
    assertEquals("play", focus.focusedId());

    actions.setPadButtonDown(PadButton.A, true);
    assertFalse(actions.justPressed("ui_accept"), "update must not be the Actions tick");

    kit.clearCommands();
    kit.update(input, actions);

    assertFalse(
        actions.justPressed("ui_accept"),
        "kit.update must not tick Actions; pad A stays unread until the author ticks");
    assertFalse(containsActivate(kit.commands(), "play"), "update must not activate ordinary buttons");
    assertEquals("play", focus.focusedId());
  }

  @Test
  void updateMovesFocusOnDpadWithoutActivating() {
    FakeEngineServices services = new FakeEngineServices();
    FakeActions actions = services.actions();
    FakeInput input = services.input();
    FakeUiKit kit = new FakeUiKit();
    kit.setTheme(Theme.defaults());
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Play", "Settings");
    VBox menu = kit.vbox("menu");
    Button play = kit.button("play", "Play");
    Button settings = kit.button("settings", "Settings");
    menu.add(play);
    menu.add(settings);
    FocusScope focus = kit.focusScope();
    focus.add(play);
    focus.add(settings);
    kit.layout();
    assertEquals("play", focus.focusedId());

    actions.setPadButtonDown(PadButton.DPAD_DOWN, true);
    actions.tick();
    kit.clearCommands();
    kit.update(input, actions);

    assertEquals("settings", focus.focusedId(), "update maps D-pad onto focus");
    assertFalse(containsActivate(kit.commands(), "play"));
    assertFalse(containsActivate(kit.commands(), "settings"));
  }

  @Test
  void updateAppliesTypedCharsToFocusedTextFieldOnce() {
    FakeEngineServices services = new FakeEngineServices();
    FakeActions actions = services.actions();
    FakeInput input = services.input();
    FakeUiKit kit = new FakeUiKit();
    kit.bindInput(input);
    kit.setTheme(Theme.defaults());
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "a");
    TextField name = kit.textField("name").text("a").caret(1);
    FocusScope focus = kit.focusScope();
    focus.add(name);
    kit.layout();

    input.type("xy");
    kit.update(input, actions);

    assertEquals("axy", name.text());
    assertEquals(3, name.caret());
  }

  @Test
  void updateThenUiTextPollSameFrameThrowsAndAppliesCharsOnce() {
    FakeEngineServices services = new FakeEngineServices();
    FakeActions actions = services.actions();
    FakeInput input = services.input();
    FakeUiKit kit = new FakeUiKit();
    kit.bindInput(input);
    kit.setTheme(Theme.defaults());
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "a");
    TextField name = kit.textField("name").text("a").caret(1);
    FocusScope focus = kit.focusScope();
    focus.add(name);
    kit.layout();

    input.type("x");
    kit.update(input, actions);
    EngineException thrown =
        assertThrows(EngineException.class, () -> UiText.poll(input, actions, focus));
    assertTrue(
        thrown.getMessage() != null && thrown.getMessage().toLowerCase().contains("update"),
        "mixed update/UiText.poll must mention update: " + thrown.getMessage());
    assertEquals("ax", name.text(), "characters apply once");
    assertEquals(2, name.caret());
  }

  @Test
  void helperUiTextPollStillAppliesOnALaterFrameAfterUpdate() {
    FakeEngineServices services = new FakeEngineServices();
    FakeActions actions = services.actions();
    FakeInput input = services.input();
    FakeUiKit kit = new FakeUiKit();
    kit.bindInput(input);
    kit.setTheme(Theme.defaults());
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "a");
    TextField name = kit.textField("name").text("a").caret(1);
    FocusScope focus = kit.focusScope();
    focus.add(name);
    kit.layout();

    input.type("x");
    kit.update(input, actions);
    assertEquals("ax", name.text());

    input.beginFrame();
    input.type("y");
    UiText.poll(input, actions, focus);
    assertEquals("axy", name.text(), "helper poll remains valid on a later frame");
  }

  @Test
  void fakeBagTextFieldFocusWithoutBindStillThrows() {
    FakeEngineServices services = new FakeEngineServices();
    FakeUiKit kit = services.uiKit();
    kit.setTheme(Theme.defaults());
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "hi");
    TextField name = kit.textField("name").text("hi");
    EngineException thrown =
        assertThrows(EngineException.class, () -> kit.focusScope().add(name));
    assertTrue(
        thrown.getMessage() != null && thrown.getMessage().contains("bindInput"),
        "Fake bag does not auto-bind Input");
  }

  @Test
  void helpersRemainCallableBesideOptionalUpdate() {
    FakeEngineServices services = new FakeEngineServices();
    FakeActions actions = services.actions();
    FakeInput input = services.input();
    FakeUiKit kit = new FakeUiKit();
    kit.setTheme(Theme.defaults());
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Play", "Settings");
    VBox menu = kit.vbox("menu");
    Button play = kit.button("play", "Play");
    Button settings = kit.button("settings", "Settings");
    menu.add(play);
    menu.add(settings);
    FocusScope focus = kit.focusScope();
    focus.add(play);
    focus.add(settings);
    kit.layout();

    actions.setKeyDown(Key.TAB, true);
    actions.tick();
    UiActions.poll(actions, focus);
    UiPointers.poll(input, kit);
    assertEquals("settings", focus.focusedId());
  }
}
