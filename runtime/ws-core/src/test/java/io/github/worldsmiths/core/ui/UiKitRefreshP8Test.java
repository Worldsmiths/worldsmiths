package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import io.github.worldsmiths.core.FakeDraw2D;
import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.FakeLocalization;
import io.github.worldsmiths.core.FakeUi;
import io.github.worldsmiths.core.Font;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** P8: refreshLocalized updates only key-bound strings. */
class UiKitRefreshP8Test {

  @Test
  void keyBoundLabelStillRefreshesWhenNoLiteralWriteHappened() {
    FakeUiKit kit = new FakeUiKit();
    FakeLocalization loc = loc();
    Label title = kit.labelKey("title", "shell.title");
    kit.refreshLocalized(loc);
    assertEquals("Title", title.text());

    loc.setLocale("es");
    kit.refreshLocalized(loc);
    assertEquals("Titulo", title.text());
  }

  @Test
  void dropdownItemKeysRefreshAndLiteralItemsStay() {
    FakeUiKit kit = new FakeUiKit();
    FakeLocalization loc = loc();
    Dropdown difficulty = kit.dropdown("difficulty");
    difficulty.item("easy", "Easy").itemKey("hard", "shell.hard").selected("hard");
    kit.refreshLocalized(loc);
    assertEquals("Hard", difficulty.selected());

    loc.setLocale("es");
    kit.refreshLocalized(loc);
    difficulty.selected("easy");
    assertEquals("Easy", difficulty.selected());
    difficulty.selected("hard");
    assertEquals("Dificil", difficulty.selected());
  }

  @Test
  void tooltipKeysStillRefreshAfterLiteralTooltipStays() {
    FakeEngineServices services = new FakeEngineServices();
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Mute", "Hold", "Volume", "Volumen");
    VBox menu = kit.vbox("menu");
    Button mute = kit.button("mute", "Mute");
    Button hold = kit.button("hold", "Hold");
    mute.tooltipKey("hint.volume");
    hold.tooltip("Hold");
    menu.add(mute);
    menu.add(hold);
    FakeLocalization loc = loc();
    kit.refreshLocalized(loc);
    loc.setLocale("es");
    kit.refreshLocalized(loc);
    kit.layout();
    kit.focusScope().focus("mute");
    FakeUi ui = services.ui();
    ui.putFont("fonts/hud.fnt");
    Font font = ui.createFont("fonts/hud.fnt");
    kit.draw(new FakeDraw2D(), font);
    assertEquals(true, containsDrawnText(ui, "Volumen"));

    kit.focusScope().focus("hold");
    kit.draw(new FakeDraw2D(), font);
    assertEquals(true, containsDrawnText(ui, "Hold"));
  }

  @Test
  void panelLabelFactoryStillNestsALabelAndHudBandRemains() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Worldsmiths", "Live");
    Panel hud = kit.panel("hud");
    Label title = hud.label("title", "Worldsmiths");
    kit.layout();

    assertEquals("Worldsmiths", title.text());
    assertNotNull(hud.bounds());
    assertEquals(40f, hud.bounds().height, 0.01f, "root undocked Panel keeps the HUD band");

    title.text("Live");
    kit.layout();
    assertEquals("Live", title.text());
    assertEquals(40f, hud.bounds().height, 0.01f, "HUD band stays after a literal label write");
  }

  private static FakeLocalization loc() {
    FakeLocalization loc = new FakeEngineServices().localization();
    Map<String, String> en = new HashMap<String, String>();
    en.put("shell.title", "Title");
    en.put("shell.hard", "Hard");
    en.put("hint.volume", "Volume");
    Map<String, String> es = new HashMap<String, String>();
    es.put("shell.title", "Titulo");
    es.put("shell.hard", "Dificil");
    es.put("hint.volume", "Volumen");
    loc.putTable("en", en);
    loc.putTable("es", es);
    loc.setLocale("en");
    return loc;
  }

  private static void seedAllText(FakeUiKit kit, String... texts) {
    for (String t : texts) {
      kit.seedMeasureAdvance(t, Math.max(UiSession.MIN_HIT, t.length() * 8f));
    }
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
