package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.FakeActions;
import io.github.worldsmiths.core.FakeClock;
import io.github.worldsmiths.core.FakeDraw2D;
import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.FakeInput;
import io.github.worldsmiths.core.FakeUi;
import io.github.worldsmiths.core.Font;
import io.github.worldsmiths.core.Key;
import java.util.List;
import org.junit.jupiter.api.Test;

/** P10: TextField selection, caret keys, field scroll, and hold-repeat. */
class UiKitTextFieldP10Test {

  @Test
  void publicSelectionAnchorDefaultsToCaret() {
    FakeUiKit kit = new FakeUiKit();
    kit.bindInput(new FakeInput());
    TextField name = kit.textField("name").text("café").caret(2);

    assertEquals(2, name.caret());
    assertEquals(2, name.selectionAnchor(), "collapsed selection keeps anchor on the caret");
  }

  @Test
  void clickPlacesTheCaretInCafe() {
    FakeUiKit kit = new FakeUiKit();
    FakeInput input = new FakeInput();
    kit.bindInput(input);
    kit.setTheme(Theme.defaults());
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    FakeUi ui = new FakeUi();
    ui.putFont("fonts/hud.fnt");
    Font font = ui.createFont("fonts/hud.fnt");
    kit.bindMeasure(font);
    kit.seedMeasureAdvance("café", 32f);

    TextField name = kit.textField("name").text("café").caret(4);
    kit.focusScope().add(name);
    kit.layout();

    UiBounds bounds = name.bounds();
    float pad = UiSession.BUTTON_PAD * 0.5f;
    // Fake font advance is 8 px per char; click near the start of the second glyph.
    float clickX = bounds.x + pad + 8f + 2f;
    float clickY = bounds.centerY();
    kit.hit(clickX, clickY);

    assertEquals("name", kit.focusScope().focusedId());
    assertTrue(name.caret() <= 2, "click in café must place the caret, not leave it at the end");
    assertEquals(name.caret(), name.selectionAnchor(), "plain click collapses selection");
    assertEquals(1, name.caret(), "click after the first glyph places caret at index 1");
  }

  @Test
  void shiftLeftExtendsSelectionFromTheAnchor() {
    FakeEngineServices services = new FakeEngineServices();
    FakeActions actions = services.actions();
    FakeInput input = services.input();
    FakeUiKit kit = new FakeUiKit();
    kit.bindInput(input);
    kit.setTheme(Theme.defaults());
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("café", 32f);

    TextField name = kit.textField("name").text("café").caret(4);
    kit.focusScope().add(name);
    kit.layout();

    input.setKeyDown(Key.SHIFT_LEFT, true);
    actions.setKeyDown(Key.SHIFT_LEFT, true);
    actions.setKeyDown(Key.LEFT, true);
    actions.tick();
    UiActions.poll(actions, kit.focusScope());

    assertEquals(3, name.caret(), "Shift+Left moves the caret");
    assertEquals(4, name.selectionAnchor(), "Shift+Left keeps the original anchor");
  }

  @Test
  void homeEndAndDeleteMoveTheCaretAndEditCafe() {
    FakeEngineServices services = new FakeEngineServices();
    FakeActions actions = services.actions();
    FakeInput input = services.input();
    FakeUiKit kit = new FakeUiKit();
    kit.bindInput(input);
    kit.setTheme(Theme.defaults());
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("café", 32f);
    kit.seedMeasureAdvance("caf", 24f);

    TextField name = kit.textField("name").text("café").caret(2);
    FocusScope focus = kit.focusScope();
    focus.add(name);
    kit.layout();

    input.setKeyDown(Key.HOME, true);
    UiText.poll(input, actions, focus);
    assertEquals(0, name.caret(), "Home moves the caret to the start");
    assertEquals(0, name.selectionAnchor());

    input.beginFrame();
    input.setKeyDown(Key.HOME, false);
    input.setKeyDown(Key.END, true);
    UiText.poll(input, actions, focus);
    assertEquals(4, name.caret(), "End moves the caret to the end");
    assertEquals(4, name.selectionAnchor());

    input.beginFrame();
    input.setKeyDown(Key.END, false);
    name.caret(2);
    input.setKeyDown(Key.DELETE, true);
    UiText.poll(input, actions, focus);
    assertEquals("caé", name.text(), "Delete removes the character after the caret");
    assertEquals(2, name.caret());
  }

  @Test
  void heldBackspaceRepeatsAfterFourHundredMsThenEveryFiftyMs() {
    FakeEngineServices services = new FakeEngineServices();
    FakeActions actions = services.actions();
    FakeInput input = services.input();
    FakeClock clock = services.clock();
    FakeUiKit kit = new FakeUiKit();
    kit.bindInput(input);
    kit.bindClock(clock);
    kit.setTheme(Theme.defaults());
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("abcd", 32f);
    kit.seedMeasureAdvance("abc", 24f);
    kit.seedMeasureAdvance("ab", 16f);
    kit.seedMeasureAdvance("a", 8f);

    TextField name = kit.textField("name").text("abcd").caret(4);
    FocusScope focus = kit.focusScope();
    focus.add(name);
    kit.layout();

    clock.setTotal(0f);
    input.setKeyDown(Key.BACKSPACE, true);
    UiText.poll(input, actions, focus);
    assertEquals("abc", name.text(), "first Backspace deletes immediately");

    input.beginFrame();
    clock.setTotal(0.39f);
    UiText.poll(input, actions, focus);
    assertEquals("abc", name.text(), "hold-repeat waits 400 ms");

    input.beginFrame();
    clock.setTotal(0.40f);
    UiText.poll(input, actions, focus);
    assertEquals("ab", name.text(), "hold-repeat fires at 400 ms");

    input.beginFrame();
    clock.setTotal(0.44f);
    UiText.poll(input, actions, focus);
    assertEquals("ab", name.text(), "repeat interval is 50 ms");

    input.beginFrame();
    clock.setTotal(0.45f);
    UiText.poll(input, actions, focus);
    assertEquals("a", name.text(), "hold-repeat fires again after 50 ms");
  }

  @Test
  void longValueScrollsSoCaretStaysVisibleAndUnfocusedMayEllipsize() {
    FakeEngineServices services = new FakeEngineServices();
    FakeInput input = services.input();
    FakeClock clock = services.clock();
    FakeUiKit kit = new FakeUiKit();
    kit.bindInput(input);
    kit.bindClock(clock);
    kit.setTheme(Theme.defaults());
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    FakeUi ui = services.ui();
    ui.putFont("fonts/hud.fnt");
    Font font = ui.createFont("fonts/hud.fnt");
    kit.bindMeasure(font);

    String longValue = "abcdefghijklmnopqrstuvwxyz0123456789ABCD";
    TextField name = kit.textField("name").text(longValue).caret(longValue.length());
    Button next = kit.button("next", "Go");
    kit.seedMeasureAdvance("Go", 48f);
    kit.focusScope().add(name);
    kit.focusScope().add(next);
    kit.layout();
    clock.setTotal(0f);

    FakeDraw2D draw = new FakeDraw2D();
    kit.draw(draw, font);
    String focusedPaint = lastDrawnString(ui);
    assertEquals(
        longValue,
        focusedPaint,
        "focused long value must paint the full string and scroll, not ellipsize");
    float caretX = lastCaretX(draw);
    UiBounds bounds = name.bounds();
    assertTrue(caretX >= bounds.x, "caret stays inside the field after End");
    assertTrue(caretX <= bounds.x + bounds.width, "caret stays inside the field after End");

    kit.focusScope().focus("next");
    ui.clear();
    kit.draw(draw, font);
    String unfocusedPaint = lastDrawnString(ui);
    assertTrue(
        unfocusedPaint != null && unfocusedPaint.endsWith("..."),
        "unfocused long value may ellipsize");
  }

  private static String lastDrawnString(FakeUi ui) {
    String found = null;
    for (FakeUi.Command command : ui.commands()) {
      if (command.kind == FakeUi.Command.Kind.DRAW_STRING
          && command.text != null
          && (command.text.startsWith("abcdef") || command.text.contains("..."))) {
        found = command.text;
      }
    }
    return found;
  }

  private static float lastCaretX(FakeDraw2D draw) {
    float found = Float.NaN;
    List<FakeDraw2D.Command> commands = draw.commands();
    for (FakeDraw2D.Command command : commands) {
      if (command.kind == FakeDraw2D.Command.Kind.RECT && command.x2 <= 4f && command.y2 >= 12f) {
        found = command.x1;
      }
    }
    return found;
  }
}
