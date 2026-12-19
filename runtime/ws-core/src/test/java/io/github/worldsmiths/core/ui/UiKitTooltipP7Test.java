package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.FakeActions;
import io.github.worldsmiths.core.FakeClock;
import io.github.worldsmiths.core.FakeDraw2D;
import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.FakeInput;
import io.github.worldsmiths.core.FakeLocalization;
import io.github.worldsmiths.core.FakeUi;
import io.github.worldsmiths.core.Font;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** P7: tooltip on hover after 400 ms and while focused. */
class UiKitTooltipP7Test {

  private static void seedAllText(FakeUiKit kit, String... texts) {
    for (String t : texts) {
      kit.seedMeasureAdvance(t, Math.max(UiSession.MIN_HIT, t.length() * 8f));
    }
  }

  @Test
  void focusedControlShowsItsTooltipOnFake() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Mute", "Volume");
    Button mute = kit.button("mute", "Mute");
    mute.tooltip("Volume");
    kit.layout();
    kit.focusScope().focus("mute");

    kit.clearCommands();
    FakeEngineServices services = new FakeEngineServices();
    FakeUi ui = services.ui();
    ui.putFont("fonts/hud.fnt");
    Font font = ui.createFont("fonts/hud.fnt");
    kit.draw(new FakeDraw2D(), font);

    assertTrue(containsDraw(kit.commands(), FakeUiKit.Command.Kind.DRAW_TOOLTIP, "mute"));
    assertTrue(containsDrawnText(ui, "Volume"), "focused tooltip must paint Volume");
  }

  @Test
  void hoverShowsTooltipAfterFourHundredMilliseconds() {
    FakeEngineServices services = new FakeEngineServices();
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Play", "Mute", "Volume");
    VBox menu = kit.vbox("menu");
    Button play = kit.button("play", "Play");
    Button mute = kit.button("mute", "Mute");
    mute.tooltip("Volume");
    menu.add(play);
    menu.add(mute);
    kit.layout();
    kit.focusScope().focus("play");

    FakeClock clock = services.clock();
    FakeInput input = services.input();
    FakeActions actions = services.actions();
    kit.bindClock(clock);
    kit.bindInput(input);
    input.setPointer((int) mute.bounds().centerX(), (int) mute.bounds().centerY());

    clock.setTotal(0f);
    kit.update(input, actions);
    clock.setTotal(0.39f);
    kit.update(input, actions);
    kit.clearCommands();
    FakeUi ui = services.ui();
    ui.putFont("fonts/hud.fnt");
    Font font = ui.createFont("fonts/hud.fnt");
    kit.draw(new FakeDraw2D(), font);
    assertFalse(
        containsDraw(kit.commands(), FakeUiKit.Command.Kind.DRAW_TOOLTIP, "mute"),
        "hover tooltip waits 400 ms");

    clock.setTotal(0.40f);
    kit.update(input, actions);
    kit.clearCommands();
    kit.draw(new FakeDraw2D(), font);
    assertTrue(containsDraw(kit.commands(), FakeUiKit.Command.Kind.DRAW_TOOLTIP, "mute"));
    assertTrue(containsDrawnText(ui, "Volume"));
  }

  @Test
  void tooltipBubbleDoesNotStealHit() {
    FakeEngineServices services = new FakeEngineServices();
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Mute", "Volume");
    Button mute = kit.button("mute", "Mute");
    mute.tooltip("Volume");
    kit.layout();
    kit.focusScope().focus("mute");
    FakeUi ui = services.ui();
    ui.putFont("fonts/hud.fnt");
    Font font = ui.createFont("fonts/hud.fnt");
    kit.draw(new FakeDraw2D(), font);
    assertTrue(kit.session.tooltipBounds != null, "focused tooltip lays out a bubble");
    UiBounds bubble = kit.session.tooltipBounds;
    UiHit hit = kit.hit(bubble.centerX(), bubble.centerY());
    assertFalse("tooltip".equals(hit.id()), "bubble is not a tooltip hit target");
    if (hit.activated()) {
      assertEquals("mute", hit.id(), "pointer on the bubble hits the control underneath or empty space");
    }
  }

  @Test
  void tooltipKeyRefreshesOnLocaleChange() {
    FakeEngineServices services = new FakeEngineServices();
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Mute", "Volume", "Volumen");
    Button mute = kit.button("mute", "Mute");
    mute.tooltipKey("hint.volume");
    FakeLocalization loc = services.localization();
    Map<String, String> en = new HashMap<String, String>();
    en.put("hint.volume", "Volume");
    loc.putTable("en", en);
    loc.setLocale("en");
    kit.refreshLocalized(loc);
    kit.layout();
    kit.focusScope().focus("mute");
    FakeUi ui = services.ui();
    ui.putFont("fonts/hud.fnt");
    Font font = ui.createFont("fonts/hud.fnt");
    kit.draw(new FakeDraw2D(), font);
    assertTrue(containsDrawnText(ui, "Volume"));

    Map<String, String> es = new HashMap<String, String>();
    es.put("hint.volume", "Volumen");
    loc.putTable("es", es);
    loc.setLocale("es");
    kit.refreshLocalized(loc);
    kit.layout();
    kit.focusScope().focus("mute");
    kit.draw(new FakeDraw2D(), font);
    assertTrue(containsDrawnText(ui, "Volumen"));
  }

  @Test
  void themeDefaultsExposeHoverAndPressedRoles() {
    Theme theme = Theme.defaults();
    assertTrue(theme.hoverA > 0f);
    assertTrue(theme.pressedA > 0f);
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

  private static boolean containsDrawnText(FakeUi ui, String text) {
    for (FakeUi.Command cmd : ui.commands()) {
      if (cmd.kind == FakeUi.Command.Kind.DRAW_STRING && text.equals(cmd.text)) {
        return true;
      }
    }
    return false;
  }
}
