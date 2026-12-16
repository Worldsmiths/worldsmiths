package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.FakeActions;
import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.FakeInput;
import io.github.worldsmiths.core.Key;
import java.util.List;
import org.junit.jupiter.api.Test;

/** UiText.poll: Space vs accept, Enter commit, caret L/R with FocusScope steal. */
class UiTextTest {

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

  private static boolean containsAnyActivate(List<FakeUiKit.Command> commands) {
    for (FakeUiKit.Command cmd : commands) {
      if (cmd.kind == FakeUiKit.Command.Kind.ACTIVATE) {
        return true;
      }
    }
    return false;
  }

  @Test
  void spaceInsertsIntoFocusedTextFieldAndDoesNotActivateSiblingButton() {
    FakeEngineServices services = new FakeEngineServices();
    FakeActions actions = services.actions();
    FakeInput input = services.input();
    FakeUiKit kit = new FakeUiKit();
    kit.bindInput(input);
    kit.setTheme(Theme.defaults());
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "ab", "Go");

    TextField name = kit.textField("name").text("ab").caret(2);
    Button go = kit.button("go", "Go");
    FocusScope focus = kit.focusScope();
    focus.add(name);
    focus.add(go);
    kit.layout();
    assertEquals("name", focus.focusedId());

    kit.clearCommands();
    input.typeChar(' ');
    actions.setKeyDown(Key.SPACE, true);
    actions.tick();
    assertTrue(actions.justPressed("ui_accept"), "Space seeds ui_accept");

    UiText.poll(input, actions, focus);

    assertEquals("ab ", name.text(), "Space inserts a character into the focused field");
    assertFalse(containsActivate(kit.commands(), "go"), "sibling Button must not activate");
    assertFalse(containsAnyActivate(kit.commands()), "Space must not ACTIVATE/commit the field");
    assertEquals("name", focus.focusedId());
  }

  @Test
  void enterCommitsFocusedTextFieldWithoutNewlineAndKeepsFocus() {
    FakeEngineServices services = new FakeEngineServices();
    FakeActions actions = services.actions();
    FakeInput input = services.input();
    FakeUiKit kit = new FakeUiKit();
    kit.bindInput(input);
    kit.setTheme(Theme.defaults());
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "ab", "Go");

    TextField name = kit.textField("name").text("ab").caret(2);
    Button go = kit.button("go", "Go");
    FocusScope focus = kit.focusScope();
    focus.add(name);
    focus.add(go);
    kit.layout();
    assertEquals("name", focus.focusedId());

    kit.clearCommands();
    // Hosts may emit control newline via keyTyped; seat filters ISO controls from chars().
    input.typeChar('\n');
    actions.setKeyDown(Key.ENTER, true);
    actions.tick();
    assertTrue(actions.justPressed("ui_accept"));

    UiText.poll(input, actions, focus);

    assertEquals("ab", name.text(), "Enter must not insert a newline");
    assertTrue(containsActivate(kit.commands(), "name"), "Enter records ACTIVATE/commit");
    assertFalse(containsActivate(kit.commands(), "go"));
    assertEquals("name", focus.focusedId(), "focus kept by default; author may blur");
  }

  @Test
  void leftRightMoveCaretViaFocusScopeStealWithoutLeavingField() {
    FakeEngineServices services = new FakeEngineServices();
    FakeActions actions = services.actions();
    FakeInput input = services.input();
    FakeUiKit kit = new FakeUiKit();
    kit.bindInput(input);
    kit.setTheme(Theme.defaults());
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "ab", "Go");

    TextField name = kit.textField("name").text("ab").caret(1);
    Button go = kit.button("go", "Go");
    FocusScope focus = kit.focusScope();
    focus.add(name);
    focus.add(go);
    kit.layout();
    assertEquals("name", focus.focusedId());
    assertEquals(1, name.caret());

    actions.setKeyDown(Key.RIGHT, true);
    actions.tick();
    assertTrue(actions.justPressed("ui_right"));
    UiActions.poll(actions, focus);
    UiText.poll(input, actions, focus);
    assertEquals("name", focus.focusedId(), "TextField steals right; focus stays");
    assertEquals(2, name.caret(), "right moves caret toward end");

    actions.setKeyDown(Key.RIGHT, false);
    actions.tick();
    actions.setKeyDown(Key.LEFT, true);
    actions.tick();
    assertTrue(actions.justPressed("ui_left"));
    UiActions.poll(actions, focus);
    UiText.poll(input, actions, focus);
    assertEquals("name", focus.focusedId(), "TextField steals left; focus stays");
    assertEquals(1, name.caret(), "left moves caret toward start");
  }

  @Test
  void charsDrainAtCaretAndBackspaceDeletesViaKey() {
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
    UiText.poll(input, actions, focus);
    assertEquals("axy", name.text());
    assertEquals(3, name.caret());

    input.beginFrame();
    input.setKeyDown(Key.BACKSPACE, true);
    UiText.poll(input, actions, focus);
    assertEquals("ax", name.text(), "Backspace deletes via Key, not chars control-8");
    assertEquals(2, name.caret());
  }

  @Test
  void heldBackspaceAcrossTwoPollsDeletesOnceOnly() {
    FakeEngineServices services = new FakeEngineServices();
    FakeActions actions = services.actions();
    FakeInput input = services.input();
    FakeUiKit kit = new FakeUiKit();
    kit.bindInput(input);
    kit.setTheme(Theme.defaults());
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "ab");

    TextField name = kit.textField("name").text("ab").caret(2);
    FocusScope focus = kit.focusScope();
    focus.add(name);
    kit.layout();

    input.setKeyDown(Key.BACKSPACE, true);
    assertTrue(input.isKeyJustPressed(Key.BACKSPACE));
    UiText.poll(input, actions, focus);
    assertEquals("a", name.text());
    assertEquals(1, name.caret());

    input.beginFrame();
    assertTrue(input.isKeyDown(Key.BACKSPACE), "key still held");
    assertFalse(input.isKeyJustPressed(Key.BACKSPACE), "edge cleared by beginFrame");
    UiText.poll(input, actions, focus);
    assertEquals("a", name.text(), "held Backspace must not delete again without a new justPressed");
    assertEquals(1, name.caret());
  }
}
