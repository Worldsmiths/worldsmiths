package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.DrawMode;
import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.FakeDraw2D;
import io.github.worldsmiths.core.FakeUi;
import io.github.worldsmiths.core.Font;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Theme Button variations, selected chrome, and fail-closed unknown names. */
class ThemeButtonVariationTest {

  @Test
  void unsetButtonKeepsTodaysDefaultFillAndDrawButton() {
    FakeUiKit kit = new FakeUiKit();
    Theme theme = Theme.defaults();
    kit.setTheme(theme);
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("Play", 48f);
    kit.button("play", "Play");
    kit.layout();
    kit.clearCommands();

    FakeDraw2D draw2d = new FakeDraw2D();
    kit.draw(draw2d, hudFont());

    assertTrue(containsDraw(kit.commands(), FakeUiKit.Command.Kind.DRAW_BUTTON, "play"));
    assertTrue(
        containsFilledColor(draw2d, theme.buttonR, theme.buttonG, theme.buttonB, theme.buttonA),
        "unset Button must paint the session button fill");
  }

  @Test
  void ghostVariationPaintsGhostFillAndUnsetSiblingKeepsDefaultFill() {
    FakeUiKit kit = new FakeUiKit();
    Theme theme =
        Theme.defaults()
            .withButtonVariation(
                "ghost", 0.05f, 0.05f, 0.08f, 0.15f, 0.2f, 0.7f, 0.35f, 1f);
    kit.setTheme(theme);
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("Play", 48f);
    kit.seedMeasureAdvance("Cancel", 56f);
    VBox menu = kit.vbox("menu");
    Button play = kit.button("play", "Play");
    Button cancel = kit.button("cancel", "Cancel").variation("ghost");
    menu.add(play);
    menu.add(cancel);
    kit.layout();

    FakeDraw2D draw2d = new FakeDraw2D();
    kit.draw(draw2d, hudFont());

    assertTrue(containsDraw(kit.commands(), FakeUiKit.Command.Kind.DRAW_BUTTON, "cancel"));
    assertTrue(
        containsFilledColor(draw2d, 0.05f, 0.05f, 0.08f, 0.15f),
        "ghost Button must paint the Theme ghost fill");
    assertTrue(
        containsFilledColor(draw2d, theme.buttonR, theme.buttonG, theme.buttonB, theme.buttonA),
        "unset sibling must still paint the session button fill");
  }

  @Test
  void selectedButtonPaintsSelectedChromeDistinctFromFocusRing() {
    FakeUiKit kit = new FakeUiKit();
    Theme theme = Theme.defaults();
    kit.setTheme(theme);
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("Play", 48f);
    Button play = kit.button("play", "Play").selected(true);
    kit.focusScope().add(play);
    kit.layout();
    kit.focusScope().focus("play");

    FakeDraw2D draw2d = new FakeDraw2D();
    kit.clearCommands();
    kit.draw(draw2d, hudFont());

    assertTrue(play.selected());
    assertTrue(
        containsFilledColor(
            draw2d, theme.selectedR, theme.selectedG, theme.selectedB, theme.selectedA),
        "selected Button must paint Theme selected chrome");
    assertFalse(
        containsFilledColor(draw2d, theme.focusR, theme.focusG, theme.focusB, theme.focusA),
        "selected chrome must not reuse the kit focus fill");
    assertTrue(
        containsStrokedColor(draw2d, theme.focusR, theme.focusG, theme.focusB, theme.focusA),
        "focus ring stays kit-owned line chrome");

    UiHit hit = kit.focusScope().activateFocused();
    assertEquals("play", hit.id());
    assertTrue(hit.activated());
    assertTrue(containsActivate(kit.commands(), "play"));
  }

  @Test
  void unknownVariationNameFailsClosedOnLayoutAndDraw() {
    FakeUiKit kit = new FakeUiKit();
    kit.setTheme(Theme.defaults());
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("Play", 48f);
    kit.button("play", "Play").variation("ghost");

    EngineException layout =
        assertThrows(EngineException.class, kit::layout, "unknown variation must fail at layout");
    assertTrue(layout.getMessage().contains("ghost"));

    FakeUiKit drawKit = new FakeUiKit();
    drawKit.setTheme(Theme.defaults());
    drawKit.setViewport(400, 600, Insets.ZERO, 1f);
    drawKit.seedMeasureAdvance("Play", 48f);
    Button play = drawKit.button("play", "Play");
    drawKit.layout();
    play.variation("missing");
    FakeDraw2D draw2d = new FakeDraw2D();
    EngineException draw =
        assertThrows(
            EngineException.class,
            () -> drawKit.draw(draw2d, hudFont()),
            "unknown variation must fail at draw");
    assertTrue(draw.getMessage().contains("missing"));
    assertFalse(containsDraw(drawKit.commands(), FakeUiKit.Command.Kind.DRAW_BUTTON, "play"));
  }

  @Test
  void blankVariationClearsToDefaultFill() {
    FakeUiKit kit = new FakeUiKit();
    Theme theme =
        Theme.defaults()
            .withButtonVariation(
                "ghost", 0.05f, 0.05f, 0.08f, 0.15f, 0.2f, 0.7f, 0.35f, 1f);
    kit.setTheme(theme);
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("Play", 48f);
    Button play = kit.button("play", "Play").variation("ghost");
    play.variation("");
    kit.layout();

    FakeDraw2D draw2d = new FakeDraw2D();
    kit.draw(draw2d, hudFont());

    assertEquals(null, play.variation());
    assertTrue(
        containsFilledColor(draw2d, theme.buttonR, theme.buttonG, theme.buttonB, theme.buttonA),
        "blank variation must restore the session button fill");
    assertFalse(
        containsFilledColor(draw2d, 0.05f, 0.05f, 0.08f, 0.15f),
        "cleared variation must not keep the ghost fill");
  }

  @Test
  void restyleCopiersKeepAuthoredButtonVariations() {
    Theme authored =
        Theme.defaults()
            .withButtonVariation(
                "ghost", 0.05f, 0.05f, 0.08f, 0.15f, 0.2f, 0.7f, 0.35f, 1f);
    Theme copied =
        authored
            .withPanelNine("ui/panel.png", 8f, 8f, 8f, 8f)
            .withHoverPressed(0.11f, 0.22f, 0.33f, 0.44f, 0.55f, 0.66f, 0.77f, 0.88f);

    FakeUiKit kit = new FakeUiKit();
    kit.setTheme(copied);
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("Cancel", 56f);
    kit.button("cancel", "Cancel").variation("ghost");
    kit.layout();

    FakeDraw2D draw2d = new FakeDraw2D();
    kit.draw(draw2d, hudFont());

    assertTrue(
        containsFilledColor(draw2d, 0.05f, 0.05f, 0.08f, 0.15f),
        "ghost fill must survive withPanelNine and withHoverPressed");
  }

  @Test
  void titleRoleKeepsTypographyWhileGhostFillStillApplies() {
    DefaultUiKit kit = new DefaultUiKit();
    Theme theme =
        Theme.defaults()
            .withButtonVariation(
                "ghost", 0.05f, 0.05f, 0.08f, 0.15f, 0.2f, 0.7f, 0.35f, 1f);
    kit.setTheme(theme);
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    FakeUi ui = new FakeUi();
    ui.putFont("fonts/hud.fnt");
    Font font = ui.createFont("fonts/hud.fnt");
    kit.bindMeasure(font);
    Button body = kit.button("body", "Body");
    Button title = kit.button("title", "Title").role(TextStyle.Role.TITLE).variation("ghost");
    VBox box = kit.vbox("box");
    box.add(body);
    box.add(title);
    kit.layout();

    FakeDraw2D draw2d = new FakeDraw2D();
    kit.draw(draw2d, font);

    assertEquals(theme.title.size, drawSize(ui, "Title"), 0.01f, "TITLE role must paint title size");
    assertEquals(theme.body.size, drawSize(ui, "Body"), 0.01f, "BODY sibling keeps body size");
    assertTrue(
        containsFilledColor(draw2d, 0.05f, 0.05f, 0.08f, 0.15f),
        "TITLE role must not replace the ghost fill");
  }

  private static float drawSize(FakeUi ui, String text) {
    for (FakeUi.Command cmd : ui.commands()) {
      if (cmd.kind == FakeUi.Command.Kind.DRAW_STRING && text.equals(cmd.text)) {
        return cmd.sizePx;
      }
    }
    return Float.NaN;
  }

  @Test
  void selectedGhostButtonPaintsTheVariationSelectedChrome() {
    FakeUiKit kit = new FakeUiKit();
    Theme theme =
        Theme.defaults()
            .withButtonVariation(
                "ghost", 0.05f, 0.05f, 0.08f, 0.15f, 0.2f, 0.7f, 0.35f, 1f);
    kit.setTheme(theme);
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("Ghost", 48f);
    Button ghost = kit.button("ghost", "Ghost").variation("ghost").selected(true);
    kit.layout();

    FakeDraw2D draw2d = new FakeDraw2D();
    kit.draw(draw2d, hudFont());

    assertTrue(ghost.selected());
    assertTrue(
        containsFilledColor(draw2d, 0.2f, 0.7f, 0.35f, 1f),
        "selected ghost Button must paint the variation selected chrome");
    assertFalse(
        containsFilledColor(draw2d, 0.05f, 0.05f, 0.08f, 0.15f),
        "selected ghost must not keep the unselected ghost fill");
    assertFalse(
        containsFilledColor(
            draw2d, theme.selectedR, theme.selectedG, theme.selectedB, theme.selectedA),
        "named variation selected chrome must not fall back to Theme selected*");
  }

  @Test
  void disabledGhostButtonPaintsAtPointFourAlphaAndDoesNotActivate() {
    FakeUiKit kit = new FakeUiKit();
    Theme theme =
        Theme.defaults()
            .withButtonVariation(
                "ghost", 0.05f, 0.05f, 0.08f, 0.5f, 0.2f, 0.7f, 0.35f, 1f);
    kit.setTheme(theme);
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("Off", 48f);
    Button off = kit.button("off", "Off").variation("ghost").enabled(false);
    kit.focusScope().add(off);
    kit.layout();

    FakeDraw2D draw2d = new FakeDraw2D();
    kit.clearCommands();
    kit.draw(draw2d, hudFont());

    assertTrue(
        containsFilledColor(draw2d, 0.05f, 0.05f, 0.08f, 0.5f * 0.4f),
        "disabled ghost fill alpha must be 0.4 of the enabled ghost alpha");

    UiHit focused = kit.focusScope().activateFocused();
    assertEquals("off", focused.id());
    assertFalse(focused.activated());
    assertFalse(containsActivate(kit.commands(), "off"));
  }

  private static Font hudFont() {
    FakeUi ui = new FakeUi();
    ui.putFont("fonts/hud.fnt");
    return ui.createFont("fonts/hud.fnt");
  }

  private static boolean containsDraw(
      List<FakeUiKit.Command> commands, FakeUiKit.Command.Kind kind, String id) {
    for (FakeUiKit.Command cmd : commands) {
      if (cmd.kind == kind && id.equals(cmd.id)) {
        return true;
      }
    }
    return false;
  }

  private static boolean containsActivate(List<FakeUiKit.Command> commands, String id) {
    for (FakeUiKit.Command cmd : commands) {
      if (cmd.kind == FakeUiKit.Command.Kind.ACTIVATE && id.equals(cmd.id)) {
        return true;
      }
    }
    return false;
  }

  static boolean containsStrokedColor(FakeDraw2D draw2d, float r, float g, float b, float a) {
    DrawMode mode = null;
    for (FakeDraw2D.Command cmd : draw2d.commands()) {
      if (cmd.kind == FakeDraw2D.Command.Kind.BEGIN) {
        mode = cmd.mode;
      } else if (cmd.kind == FakeDraw2D.Command.Kind.END) {
        mode = null;
      } else if ((cmd.kind == FakeDraw2D.Command.Kind.RECT
              || cmd.kind == FakeDraw2D.Command.Kind.LINE)
          && mode == DrawMode.LINE
          && close(cmd.r, r)
          && close(cmd.g, g)
          && close(cmd.b, b)
          && close(cmd.alpha, a)) {
        return true;
      }
    }
    return false;
  }

  static boolean containsFilledColor(
      FakeDraw2D draw2d, float r, float g, float b, float a) {
    DrawMode mode = null;
    float cr = Float.NaN;
    float cg = Float.NaN;
    float cb = Float.NaN;
    float ca = Float.NaN;
    for (FakeDraw2D.Command cmd : draw2d.commands()) {
      if (cmd.kind == FakeDraw2D.Command.Kind.COLOR) {
        cr = cmd.r;
        cg = cmd.g;
        cb = cmd.b;
        ca = cmd.alpha;
      } else if (cmd.kind == FakeDraw2D.Command.Kind.BEGIN) {
        mode = cmd.mode;
      } else if (cmd.kind == FakeDraw2D.Command.Kind.END) {
        mode = null;
      } else if (cmd.kind == FakeDraw2D.Command.Kind.RECT
          && mode == DrawMode.FILLED
          && close(cr, r)
          && close(cg, g)
          && close(cb, b)
          && close(ca, a)) {
        return true;
      }
    }
    return false;
  }

  private static boolean close(float a, float b) {
    return Math.abs(a - b) < 0.0001f;
  }
}
