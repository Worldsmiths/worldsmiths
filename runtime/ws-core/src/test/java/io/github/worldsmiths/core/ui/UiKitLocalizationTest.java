package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.FakeLocalization;
import io.github.worldsmiths.core.FakeUi;
import io.github.worldsmiths.core.Font;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class UiKitLocalizationTest {

  private static FakeLocalization locWithMenus() {
    FakeLocalization loc = new FakeEngineServices().localization();
    Map<String, String> en = new HashMap<String, String>();
    en.put("shell.title", "Title");
    en.put("shell.play", "Play");
    en.put("shell.settings", "Settings");
    Map<String, String> es = new HashMap<String, String>();
    es.put("shell.title", "Titulo");
    es.put("shell.play", "Jugar");
    es.put("shell.settings", "Ajustes");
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

  @Test
  void keyBoundLeavesRefreshInPlaceWithoutDisposeCreateAndKeepFocus() {
    FakeUiKit kit = new FakeUiKit();
    FakeLocalization loc = locWithMenus();
    kit.setTheme(Theme.defaults());
    kit.setViewport(360, 640, Insets.ZERO, 1f);
    seedAllText(kit, "Title", "Play", "Settings", "Titulo", "Jugar", "Ajustes");

    VBox menu = kit.vbox("menu");
    Label title = kit.labelKey("title", "shell.title");
    Button play = kit.buttonKey("play", "shell.play");
    Button settings = kit.buttonKey("settings", "shell.settings");
    menu.add(title);
    menu.add(play);
    menu.add(settings);
    kit.focusScope().add(play);
    kit.focusScope().add(settings);
    kit.refreshLocalized(loc);
    kit.layout();
    kit.focusScope().focusNext();
    assertEquals("settings", kit.focusScope().focusedId());

    assertEquals("Title", title.text());
    assertEquals("Play", play.label());
    assertEquals("Settings", settings.label());

    kit.clearCommands();
    loc.setLocale("es");
    kit.refreshLocalized(loc);
    kit.layout();

    assertEquals("Titulo", title.text());
    assertEquals("Jugar", play.label());
    assertEquals("Ajustes", settings.label());
    assertEquals("settings", kit.focusScope().focusedId());
    assertFalse(containsKind(kit.commands(), FakeUiKit.Command.Kind.DISPOSE));
    assertFalse(containsKind(kit.commands(), FakeUiKit.Command.Kind.CREATE));
  }

  @Test
  void activateUiHitIdIsWidgetIdNotTranslationKey() {
    FakeUiKit kit = new FakeUiKit();
    FakeLocalization loc = locWithMenus();
    kit.setTheme(Theme.defaults());
    kit.setViewport(360, 640, Insets.ZERO, 1f);
    seedAllText(kit, "Play");

    Button play = kit.buttonKey("play", "shell.play");
    kit.focusScope().add(play);
    kit.refreshLocalized(loc);
    kit.layout();

    UiHit hit = kit.focusScope().activateFocused();
    assertEquals("play", hit.id());
    assertTrue(hit.activated());
    assertFalse("shell.play".equals(hit.id()));
  }

  @Test
  void checkboxKeyRefreshInPlaceWithoutDisposeCreateAndActivateUsesWidgetId() {
    FakeUiKit kit = new FakeUiKit();
    FakeLocalization loc = locWithMenus();
    Map<String, String> en = new HashMap<String, String>();
    en.put("shell.music", "Music");
    Map<String, String> es = new HashMap<String, String>();
    es.put("shell.music", "Musica");
    loc.putTable("en", en);
    loc.putTable("es", es);
    loc.setLocale("en");
    kit.setTheme(Theme.defaults());
    kit.setViewport(360, 640, Insets.ZERO, 1f);
    seedAllText(kit, "Music", "Musica");

    CheckBox music = kit.checkboxKey("shell-music", "shell.music");
    kit.focusScope().add(music);
    kit.refreshLocalized(loc);
    kit.layout();
    assertEquals("Music", music.label());
    assertEquals("shell-music", kit.focusScope().focusedId());

    kit.clearCommands();
    loc.setLocale("es");
    kit.refreshLocalized(loc);
    kit.layout();

    assertEquals("Musica", music.label());
    assertEquals("shell-music", kit.focusScope().focusedId());
    assertFalse(containsKind(kit.commands(), FakeUiKit.Command.Kind.DISPOSE));
    assertFalse(containsKind(kit.commands(), FakeUiKit.Command.Kind.CREATE));

    kit.clearCommands();
    UiHit hit = kit.focusScope().activateFocused();
    assertEquals("shell-music", hit.id());
    assertTrue(hit.activated());
    assertFalse("shell.music".equals(hit.id()));
  }

  @Test
  void radioKeyRefreshInPlaceWithoutDisposeCreateAndActivateUsesWidgetId() {
    FakeUiKit kit = new FakeUiKit();
    FakeLocalization loc = locWithMenus();
    Map<String, String> en = new HashMap<String, String>();
    en.put("shell.diff_easy", "Easy");
    Map<String, String> es = new HashMap<String, String>();
    es.put("shell.diff_easy", "Facil");
    loc.putTable("en", en);
    loc.putTable("es", es);
    loc.setLocale("en");
    kit.setTheme(Theme.defaults());
    kit.setViewport(360, 640, Insets.ZERO, 1f);
    seedAllText(kit, "Easy", "Facil");

    RadioGroup group = kit.radioGroup("shell-diff");
    Radio easy = kit.radioKey("shell-diff-easy", "shell.diff_easy");
    group.add(easy);
    kit.focusScope().add(easy);
    kit.refreshLocalized(loc);
    kit.layout();
    assertEquals("Easy", easy.label());
    assertEquals("shell-diff-easy", kit.focusScope().focusedId());

    kit.clearCommands();
    loc.setLocale("es");
    kit.refreshLocalized(loc);
    kit.layout();

    assertEquals("Facil", easy.label());
    assertEquals("shell-diff-easy", kit.focusScope().focusedId());
    assertFalse(containsKind(kit.commands(), FakeUiKit.Command.Kind.DISPOSE));
    assertFalse(containsKind(kit.commands(), FakeUiKit.Command.Kind.CREATE));

    kit.clearCommands();
    UiHit hit = kit.focusScope().activateFocused();
    assertEquals("shell-diff-easy", hit.id());
    assertTrue(hit.activated());
    assertFalse("shell.diff_easy".equals(hit.id()));
  }

  @Test
  void missingKeyShowsSentinelAndLayoutDoesNotThrow() {
    FakeUiKit kit = new FakeUiKit();
    FakeLocalization loc = locWithMenus();
    kit.setTheme(Theme.defaults());
    kit.setViewport(360, 640, Insets.ZERO, 1f);
    String sentinel = "???shell.missing???";
    seedAllText(kit, sentinel);

    Label missing = kit.labelKey("missing", "shell.missing");
    kit.refreshLocalized(loc);
    kit.layout();

    assertEquals(sentinel, missing.text());
    assertNotNull(missing.bounds());
    // Width tracks seeded advance + pad (seed uses MIN_HIT floor); Labels have no MIN_HIT height.
    assertTrue(missing.bounds().width >= UiSession.MIN_HIT - 0.01f);
    assertTrue(missing.bounds().height > 0f);
    assertTrue(missing.bounds().height < UiSession.MIN_HIT);
  }

  @Test
  void localeRefreshUnseededNewStringsStillFailClosed() {
    FakeUiKit kit = new FakeUiKit();
    FakeLocalization loc = locWithMenus();
    kit.setTheme(Theme.defaults());
    kit.setViewport(360, 640, Insets.ZERO, 1f);
    // Seed only the EN strings — ES resolves longer/different text that must be seeded too
    seedAllText(kit, "Title", "Play", "Settings");

    VBox menu = kit.vbox("menu");
    menu.add(kit.labelKey("title", "shell.title"));
    menu.add(kit.buttonKey("play", "shell.play"));
    kit.refreshLocalized(loc);
    kit.layout();

    loc.setLocale("es");
    kit.refreshLocalized(loc);
    assertThrows(EngineException.class, kit::layout);
  }

  @Test
  void localeRefreshWithHonestNonEightSeedsGrowsLongerTitleBounds() {
    FakeUiKit kit = new FakeUiKit();
    FakeLocalization loc = locWithMenus();
    kit.setTheme(Theme.defaults());
    kit.setViewport(360, 640, Insets.ZERO, 1f);
    // Honesty seeds: unequal advances, not length×8 theatre (Title=5 → 40, Titulo=6 → 48).
    kit.seedMeasureAdvance("Title", 28f);
    kit.seedMeasureAdvance("Titulo", 70f);
    kit.seedMeasureLineHeight(14f);

    Label title = kit.labelKey("title", "shell.title");
    kit.refreshLocalized(loc);
    kit.layout();
    float enWidth = title.bounds().width;

    loc.setLocale("es");
    kit.refreshLocalized(loc);
    kit.layout();
    float esWidth = title.bounds().width;

    assertTrue(esWidth > enWidth + 1f, "longer locale seed must grow Label width");
    assertTrue(Math.abs(enWidth - ("Title".length() * 8f + 16f)) > 0.5f);
    assertTrue(Math.abs(esWidth - ("Titulo".length() * 8f + 16f)) > 0.5f);
  }

  @Test
  void literalLeavesUnchangedAfterRefreshLocaleSwitch() {
    FakeUiKit kit = new FakeUiKit();
    FakeLocalization loc = locWithMenus();
    kit.setTheme(Theme.defaults());
    kit.setViewport(360, 640, Insets.ZERO, 1f);
    seedAllText(kit, "Chrome", "Play", "Jugar");

    Label chrome = kit.label("chrome", "Chrome");
    Button play = kit.buttonKey("play", "shell.play");
    kit.refreshLocalized(loc);
    kit.layout();
    assertEquals("Chrome", chrome.text());
    assertEquals("Play", play.label());

    loc.setLocale("es");
    kit.refreshLocalized(loc);
    kit.layout();

    assertEquals("Chrome", chrome.text());
    assertEquals("Jugar", play.label());
  }

  @Test
  void wrappedLabelKeyGrowsForLongLocaleAndShrinksAfterRefresh() {
    FakeUi ui = new FakeUi();
    ui.putFont("fonts/hud.fnt");
    Font font = ui.createFont("fonts/hud.fnt");
    FakeUiKit kit = new FakeUiKit();
    kit.setTheme(Theme.defaults());
    kit.setViewport(100, 400, Insets.ZERO, 1f);
    kit.bindMeasure(font);

    FakeLocalization loc = new FakeEngineServices().localization();
    Map<String, String> en = new HashMap<String, String>();
    en.put("shell.help", "alpha beta gamma");
    Map<String, String> es = new HashMap<String, String>();
    es.put("shell.help", "hola");
    loc.putTable("en", en);
    loc.putTable("es", es);
    loc.setLocale("en");

    VBox col = kit.vbox("col");
    Label help = kit.labelKey("help", "shell.help").wrap(true);
    col.add(help);
    kit.refreshLocalized(loc);
    kit.layout();
    assertEquals("alpha beta gamma", help.text());
    assertEquals(Theme.defaults().body.size * 3f, help.bounds().height, 0.01f);

    loc.setLocale("es");
    kit.refreshLocalized(loc);
    kit.layout();
    assertEquals("hola", help.text());
    assertEquals(Theme.defaults().body.size, help.bounds().height, 0.01f);
  }

  @Test
  void dismissKeyRefreshUpdatesTextInPlaceWithoutDisposeCreate() {
    FakeUiKit kit = new FakeUiKit();
    FakeLocalization loc = locWithMenus();
    Map<String, String> en = new HashMap<String, String>();
    en.put("shell.back", "Back");
    Map<String, String> es = new HashMap<String, String>();
    es.put("shell.back", "Atras");
    loc.putTable("en", en);
    loc.putTable("es", es);
    loc.setLocale("en");
    kit.setTheme(Theme.defaults());
    kit.setViewport(360, 640, Insets.ZERO, 1f);
    seedAllText(kit, "Back", "Atras");

    ModalOverlay modal = kit.modalOverlay("settings-modal");
    Button dismiss = modal.dismissKey("settings-dismiss", "shell.back");
    kit.focusScope().add(dismiss);
    kit.refreshLocalized(loc);
    kit.layout();
    assertEquals("Back", dismiss.label());
    assertEquals("settings-dismiss", kit.focusScope().focusedId());

    kit.clearCommands();
    loc.setLocale("es");
    kit.refreshLocalized(loc);
    kit.layout();

    assertEquals("Atras", dismiss.label());
    assertEquals("settings-dismiss", kit.focusScope().focusedId());
    assertFalse(containsKind(kit.commands(), FakeUiKit.Command.Kind.DISPOSE));
    assertFalse(containsKind(kit.commands(), FakeUiKit.Command.Kind.CREATE));

    kit.clearCommands();
    UiHit hit = kit.focusScope().activateFocused();
    assertEquals("settings-dismiss", hit.id());
    assertTrue(hit.activated());
    assertFalse("shell.back".equals(hit.id()));
  }

  @Test
  void panelLabelKeyRefreshUpdatesTextInPlaceWithoutDisposeCreate() {
    FakeUiKit kit = new FakeUiKit();
    FakeLocalization loc = locWithMenus();
    kit.setTheme(Theme.defaults());
    kit.setViewport(360, 640, Insets.ZERO, 1f);
    seedAllText(kit, "Title", "Titulo");

    Panel chrome = kit.panel("chrome");
    Label title = chrome.labelKey("chrome-title", "shell.title");
    kit.refreshLocalized(loc);
    kit.layout();
    assertEquals("Title", title.text());

    kit.clearCommands();
    loc.setLocale("es");
    kit.refreshLocalized(loc);
    kit.layout();

    assertEquals("Titulo", title.text());
    assertFalse(containsKind(kit.commands(), FakeUiKit.Command.Kind.DISPOSE));
    assertFalse(containsKind(kit.commands(), FakeUiKit.Command.Kind.CREATE));
  }

  private static boolean containsKind(List<FakeUiKit.Command> commands, FakeUiKit.Command.Kind kind) {
    for (FakeUiKit.Command cmd : commands) {
      if (cmd.kind == kind) {
        return true;
      }
    }
    return false;
  }
}
