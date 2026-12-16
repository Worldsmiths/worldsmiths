package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.FakeDraw2D;
import io.github.worldsmiths.core.FakeInput;
import io.github.worldsmiths.core.FakeUi;
import io.github.worldsmiths.core.Font;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Fake honesty for TextField CREATE / TEXT / DRAW and FocusScope caret steal. */
class TextFieldHonestyTest {

  private static void seedAllText(FakeUiKit kit, String... texts) {
    for (String t : texts) {
      kit.seedMeasureAdvance(t, Math.max(UiSession.MIN_HIT, t.length() * 8f));
    }
  }

  private static Font bindHudFont(DefaultUiKit kit) {
    FakeUi ui = new FakeUi();
    ui.putFont("fonts/hud.fnt");
    Font font = ui.createFont("fonts/hud.fnt");
    kit.bindMeasure(font);
    return font;
  }

  private static boolean containsCreate(
      List<FakeUiKit.Command> commands, String id, UiLeafType type) {
    for (FakeUiKit.Command cmd : commands) {
      if (cmd.kind == FakeUiKit.Command.Kind.CREATE
          && id.equals(cmd.id)
          && cmd.leafType == type) {
        return true;
      }
    }
    return false;
  }

  private static boolean containsText(List<FakeUiKit.Command> commands, String id, String text) {
    for (FakeUiKit.Command cmd : commands) {
      if (cmd.kind == FakeUiKit.Command.Kind.TEXT
          && id.equals(cmd.id)
          && text.equals(cmd.text)) {
        return true;
      }
    }
    return false;
  }

  private static boolean containsKind(List<FakeUiKit.Command> commands, FakeUiKit.Command.Kind kind) {
    for (FakeUiKit.Command cmd : commands) {
      if (cmd.kind == kind) {
        return true;
      }
    }
    return false;
  }

  @Test
  void createTextFieldAndSetTextRecordsKindText() {
    FakeUiKit kit = new FakeUiKit();
    TextField name = kit.textField("player_name");
    name.text("café");

    assertTrue(
        containsCreate(kit.commands(), "player_name", UiLeafType.TEXTFIELD),
        "Fake CREATE must record leaf type TEXTFIELD");
    assertTrue(
        containsText(kit.commands(), "player_name", "café"),
        "text setter must record Kind.TEXT with string payload");
    assertEquals("café", name.text());
  }

  @Test
  void drawRecordsDrawTextfield() {
    FakeUiKit kit = new FakeUiKit();
    kit.setTheme(Theme.defaults());
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "hi");
    TextField name = kit.textField("player_name").text("hi");
    kit.layout();
    assertNotNull(name.bounds());
    assertTrue(name.bounds().width >= UiSession.MIN_HIT - 0.01f);
    assertTrue(name.bounds().height >= UiSession.MIN_HIT - 0.01f);

    FakeUi ui = new FakeUi();
    ui.putFont("fonts/hud.fnt");
    Font font = ui.createFont("fonts/hud.fnt");
    kit.clearCommands();
    kit.draw(new FakeDraw2D(), font);

    assertTrue(
        containsKind(kit.commands(), FakeUiKit.Command.Kind.DRAW_TEXTFIELD),
        "draw must record DRAW_TEXTFIELD");
  }

  @Test
  void focusedTextFieldStealsLeftRightForCaretWithoutLeavingFocus() {
    FakeUiKit kit = new FakeUiKit();
    kit.bindInput(new FakeInput());
    kit.setTheme(Theme.defaults());
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "A", "ab");

    Grid grid = kit.grid("row").columns(2);
    TextField name = kit.textField("name").text("ab").caret(1);
    Button next = kit.button("next", "A");
    grid.add(name).add(next);
    FocusScope focus = kit.focusScope();
    focus.add(name);
    focus.add(next);
    kit.layout();

    assertEquals("name", focus.focusedId());
    assertEquals(1, name.caret());
    focus.focusRight();
    assertEquals("name", focus.focusedId(), "TextField steals right; focus stays");
    assertEquals(2, name.caret(), "right moves caret toward end");
    focus.focusLeft();
    assertEquals("name", focus.focusedId(), "TextField steals left; focus stays");
    assertEquals(1, name.caret(), "left moves caret toward start");
  }

  @Test
  void focusingTextFieldWithoutBoundInputThrowsMentioningBindInput() {
    FakeUiKit kit = new FakeUiKit();
    kit.setTheme(Theme.defaults());
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "hi");

    TextField name = kit.textField("name").text("hi");
    EngineException thrown =
        assertThrows(EngineException.class, () -> kit.focusScope().add(name));
    assertTrue(
        thrown.getMessage() != null && thrown.getMessage().contains("bindInput"),
        "unbound TextField focus must mention bindInput");
  }

  @Test
  void focusingTextFieldRequestsAndReleasesTextFocusOnBoundInput() {
    FakeUiKit kit = new FakeUiKit();
    FakeInput input = new FakeInput();
    kit.bindInput(input);
    kit.setTheme(Theme.defaults());
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Go", "hi");

    TextField name = kit.textField("name").text("hi");
    Button go = kit.button("go", "Go");
    FocusScope focus = kit.focusScope();
    focus.add(name);
    assertTrue(input.isTextFocusRequested(), "focusing TextField requests text focus");

    focus.add(go);
    focus.focusNext();
    assertEquals("go", focus.focusedId());
    assertFalse(input.isTextFocusRequested(), "leaving TextField releases text focus");

    focus.focusPrev();
    assertEquals("name", focus.focusedId());
    assertTrue(input.isTextFocusRequested(), "returning to TextField requests again");
  }

  @ParameterizedTest
  @ValueSource(strings = {"fake", "font"})
  void textFieldLayoutHitMeasureHonestyMatchesOracle(String oracle) {
    UiBounds bounds;
    UiHit hit;
    if ("fake".equals(oracle)) {
      FakeUiKit kit = new FakeUiKit();
      kit.bindInput(new FakeInput());
      kit.setTheme(Theme.defaults());
      kit.setViewport(400, 600, Insets.ZERO, 1f);
      seedAllText(kit, "hello");
      TextField name = kit.textField("name").text("hello").placeholder("Name");
      kit.focusScope().add(name);
      kit.layout();
      bounds = name.bounds();
      hit = kit.hit(bounds.centerX(), bounds.centerY());
      FakeUi ui = new FakeUi();
      ui.putFont("fonts/hud.fnt");
      kit.clearCommands();
      kit.draw(new FakeDraw2D(), ui.createFont("fonts/hud.fnt"));
      assertTrue(containsKind(kit.commands(), FakeUiKit.Command.Kind.DRAW_TEXTFIELD));
    } else {
      DefaultUiKit kit = new DefaultUiKit();
      kit.bindInput(new FakeInput());
      kit.setTheme(Theme.defaults());
      kit.setViewport(400, 600, Insets.ZERO, 1f);
      Font font = bindHudFont(kit);
      TextField name = kit.textField("name").text("hello").placeholder("Name");
      kit.focusScope().add(name);
      kit.layout();
      bounds = name.bounds();
      hit = kit.hit(bounds.centerX(), bounds.centerY());
      kit.draw(new FakeDraw2D(), font);
    }

    assertNotNull(bounds);
    assertTrue(bounds.width >= UiSession.MIN_HIT - 0.01f, oracle + " width min-hit");
    assertTrue(bounds.height >= UiSession.MIN_HIT - 0.01f, oracle + " height min-hit");
    assertEquals("name", hit.id(), oracle + " hit id");
  }
}
