package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.FakeFiles;
import io.github.worldsmiths.core.FakeLocalization;
import io.github.worldsmiths.core.FakeTextures;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Public UiKit.add of a second packaged UI document onto a live tree. */
class UiKitAddTest {

  static final String MENU_JSON = UiKitLoadTest.MENU_JSON;

  static final String SETTINGS_JSON =
      "{"
          + "\"schemaVersion\":1,"
          + "\"roots\":["
          + "{\"type\":\"ModalOverlay\",\"id\":\"settings-modal\",\"visible\":false,\"children\":["
          + "{\"type\":\"VBox\",\"id\":\"settings-rows\",\"children\":["
          + "{\"type\":\"Grid\",\"id\":\"settings-grid\",\"columns\":2,\"children\":["
          + "{\"type\":\"Label\",\"id\":\"music-label\",\"textKey\":\"shell.music\"},"
          + "{\"type\":\"Toggle\",\"id\":\"music-toggle\",\"labelledBy\":\"music-label\"}"
          + "]}"
          + "]}"
          + "]}"
          + "]}";

  @Test
  void fakeAddSettingsKeepsPlayIdentityAndFindsMusicToggle() {
    FakeEngineServices services = new FakeEngineServices();
    services.files().putInternal("ui/menu.json", MENU_JSON);
    services.files().putInternal("ui/settings.json", SETTINGS_JSON);
    UiKit kit = services.uiKit();
    kit.load("ui/menu.json");
    Button play = kit.findButton("play");

    UiInstance added = kit.add("ui/settings.json");

    assertNotNull(added);
    assertSame(play, kit.find("play"));
    assertNotNull(kit.find("music-toggle"));
    assertSame(kit.find("music-toggle"), kit.findToggle("music-toggle"));
  }

  @Test
  void fakeAndDefaultAddFindPlayButtonAndMusicToggle() {
    FakeEngineServices services = new FakeEngineServices();
    services.files().putInternal("ui/menu.json", MENU_JSON);
    services.files().putInternal("ui/settings.json", SETTINGS_JSON);
    UiKit fake = services.uiKit();
    fake.load("ui/menu.json");
    fake.add("ui/settings.json");
    assertNotNull(fake.findButton("play"));
    assertNotNull(fake.findToggle("music-toggle"));

    FakeFiles files = new FakeFiles();
    files.putInternal("ui/menu.json", MENU_JSON);
    files.putInternal("ui/settings.json", SETTINGS_JSON);
    DefaultUiKit production = new DefaultUiKit(new FakeTextures(), files);
    production.load("ui/menu.json");
    production.add("ui/settings.json");
    assertNotNull(production.findButton("play"));
    assertNotNull(production.findToggle("music-toggle"));
  }

  @Test
  void missingDocumentThrowsNamesPathAndKeepsPlay() {
    FakeEngineServices services = new FakeEngineServices();
    UiKit kit = services.uiKit();
    Button play = kit.button("play", "Play");

    EngineException thrown =
        assertThrows(EngineException.class, () -> kit.add("ui/missing.json"));

    assertTrue(thrown.getMessage().contains("ui/missing.json"), thrown.getMessage());
    assertSame(play, kit.find("play"));
  }

  @Test
  void duplicateIdAgainstTheLiveTreeThrowsAndKeepsPreviousPlay() {
    FakeEngineServices services = new FakeEngineServices();
    UiKit kit = services.uiKit();
    Button play = kit.button("play", "Play");
    services
        .files()
        .putInternal(
            "ui/dup-play.json",
            "{\"schemaVersion\":1,\"roots\":[{\"type\":\"Button\",\"id\":\"play\",\"label\":\"Other\"}]}");

    EngineException thrown =
        assertThrows(EngineException.class, () -> kit.add("ui/dup-play.json"));

    assertTrue(thrown.getMessage().length() > 0, thrown.getMessage());
    assertSame(play, kit.find("play"));
    assertEquals("Play", play.label());
  }

  @Test
  void secondModalThrowsAndKeepsTheFirstModal() {
    FakeEngineServices services = new FakeEngineServices();
    UiKit kit = services.uiKit();
    kit.modalOverlay("settings-modal");
    services
        .files()
        .putInternal(
            "ui/other-modal.json",
            "{\"schemaVersion\":1,\"roots\":[{\"type\":\"ModalOverlay\",\"id\":\"other-modal\"}]}");

    EngineException thrown =
        assertThrows(EngineException.class, () -> kit.add("ui/other-modal.json"));

    assertTrue(thrown.getMessage().length() > 0, thrown.getMessage());
    assertNotNull(kit.findModal("settings-modal"));
    assertNull(kit.find("other-modal"));
  }

  @Test
  void secondRootPanelThrowsAndKeepsTheFirstPanel() {
    FakeEngineServices services = new FakeEngineServices();
    UiKit kit = services.uiKit();
    kit.panel("hud-panel");
    services
        .files()
        .putInternal(
            "ui/other-panel.json",
            "{\"schemaVersion\":1,\"roots\":[{\"type\":\"Panel\",\"id\":\"other-panel\"}]}");

    EngineException thrown =
        assertThrows(EngineException.class, () -> kit.add("ui/other-panel.json"));

    assertTrue(thrown.getMessage().length() > 0, thrown.getMessage());
    assertNotNull(kit.findPanel("hud-panel"));
    assertNull(kit.find("other-panel"));
  }

  @Test
  void nestedModalInTheAttachedDocumentThrowsAndKeepsPlay() {
    FakeEngineServices services = new FakeEngineServices();
    UiKit kit = services.uiKit();
    Button play = kit.button("play", "Play");
    services
        .files()
        .putInternal(
            "ui/nested-modal.json",
            "{\"schemaVersion\":1,\"roots\":["
                + "{\"type\":\"VBox\",\"id\":\"host\",\"children\":["
                + "{\"type\":\"ModalOverlay\",\"id\":\"inner-modal\"}"
                + "]}"
                + "]}");

    EngineException thrown =
        assertThrows(EngineException.class, () -> kit.add("ui/nested-modal.json"));

    assertTrue(thrown.getMessage().length() > 0, thrown.getMessage());
    assertSame(play, kit.find("play"));
    assertNull(kit.find("inner-modal"));
    assertNull(kit.find("host"));
  }

  @Test
  void attachedDocumentThemeIsIgnoredAndSessionThemeStays() {
    FakeEngineServices services = new FakeEngineServices();
    FakeUiKit kit = services.uiKit();
    kit.setTheme(
        Theme.defaults()
            .withButtonVariation(
                "ghost", 0.01f, 0.02f, 0.03f, 0.04f, 0.22f, 0.55f, 0.40f, 1f));
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("Settings", 64f);
    kit.seedMeasureAdvance("Play", 48f);
    kit.seedMeasureLineHeight(16f);
    services.files().putInternal("ui/theme.json", UiKitThemeLoadTest.THEME_JSON);
    services
        .files()
        .putInternal(
            "ui/menu.json",
            "{\"schemaVersion\":1,\"roots\":["
                + "{\"type\":\"Button\",\"id\":\"play\",\"label\":\"Play\"}"
                + "]}");
    services
        .files()
        .putInternal(
            "ui/themed-settings.json",
            "{\"schemaVersion\":1,\"theme\":\"ui/theme.json\",\"roots\":["
                + "{\"type\":\"VBox\",\"id\":\"settings-host\",\"children\":["
                + "{\"type\":\"Button\",\"id\":\"settings\",\"label\":\"Settings\",\"variation\":\"ghost\"}"
                + "]}"
                + "]}");
    kit.load("ui/menu.json");

    kit.add("ui/themed-settings.json");

    assertNotNull(kit.findButton("play"));
    assertNotNull(kit.findButton("settings"));
    kit.layout();
    services.draw2d().clear();
    services.ui().putFont("fonts/hud.fnt");
    kit.draw(services.draw2d(), services.ui().createFont("fonts/hud.fnt"));
    assertTrue(
        UiKitThemeLoadTest.containsFilledColor(services.draw2d(), 0.01f, 0.02f, 0.03f, 0.04f),
        "add must leave the session Theme ghost fill");
    assertFalse(
        UiKitThemeLoadTest.containsFilledColor(services.draw2d(), 0.10f, 0.12f, 0.16f, 0.45f),
        "add must ignore the attached document Theme");
  }

  @Test
  void keyBoundAttachedLabelStaysEmptyUntilRefreshLocalized() {
    FakeEngineServices services = new FakeEngineServices();
    services.files().putInternal("ui/menu.json", MENU_JSON);
    services.files().putInternal("ui/settings.json", SETTINGS_JSON);
    UiKit kit = services.uiKit();
    FakeLocalization loc = locWithMusic();
    kit.load("ui/menu.json");

    kit.add("ui/settings.json");

    Label music = kit.findLabel("music-label");
    assertNotNull(music);
    assertEquals("", music.text());

    kit.refreshLocalized(loc);
    assertEquals("Music", music.text());
    assertNotNull(kit.findToggle("music-toggle"));
  }

  @Test
  void loadAfterAttachDropsMusicToggleAndRebuildsPlay() {
    FakeEngineServices services = new FakeEngineServices();
    services.files().putInternal("ui/menu.json", MENU_JSON);
    services.files().putInternal("ui/settings.json", SETTINGS_JSON);
    UiKit kit = services.uiKit();
    kit.load("ui/menu.json");
    Button firstPlay = kit.findButton("play");
    kit.add("ui/settings.json");
    assertNotNull(kit.find("music-toggle"));

    kit.load("ui/menu.json");

    assertNotNull(kit.find("play"));
    assertNotSame(firstPlay, kit.find("play"));
    assertNull(kit.find("music-toggle"));
  }

  @Test
  void disposeOfAnAddDropsSettingsIdsAndKeepsPlay() {
    FakeEngineServices services = new FakeEngineServices();
    services.files().putInternal("ui/menu.json", MENU_JSON);
    services.files().putInternal("ui/settings.json", SETTINGS_JSON);
    UiKit kit = services.uiKit();
    kit.load("ui/menu.json");
    Button play = kit.findButton("play");
    UiInstance settings = kit.add("ui/settings.json");
    assertNotNull(kit.find("music-toggle"));

    settings.dispose();

    assertSame(play, kit.find("play"));
    assertNull(kit.find("music-toggle"));
    assertNull(kit.find("settings-modal"));
    settings.dispose();
    assertSame(play, kit.find("play"));
  }

  @Test
  void disposeAfterClearOrReplaceLoadDoesNotThrow() {
    FakeEngineServices services = new FakeEngineServices();
    services.files().putInternal("ui/menu.json", MENU_JSON);
    services.files().putInternal("ui/settings.json", SETTINGS_JSON);
    UiKit kit = services.uiKit();
    kit.load("ui/menu.json");
    UiInstance settings = kit.add("ui/settings.json");

    kit.clear();
    settings.dispose();
    assertNull(kit.find("play"));
    assertNull(kit.find("music-toggle"));

    kit.load("ui/menu.json");
    UiInstance again = kit.add("ui/settings.json");
    kit.load("ui/menu.json");
    again.dispose();
    assertNotNull(kit.find("play"));
    assertNull(kit.find("music-toggle"));
  }

  @Test
  void unknownTypeIllegalDockAndUnboundFilesEachThrowAndKeepPlay() {
    FakeEngineServices services = new FakeEngineServices();
    UiKit kit = services.uiKit();
    Button play = kit.button("play", "Play");
    services
        .files()
        .putInternal(
            "ui/unknown.json",
            "{\"schemaVersion\":1,\"roots\":[{\"type\":\"NotAWidget\",\"id\":\"ghost\"}]}");
    EngineException unknown =
        assertThrows(EngineException.class, () -> kit.add("ui/unknown.json"));
    assertTrue(unknown.getMessage().length() > 0, unknown.getMessage());
    assertSame(play, kit.find("play"));
    assertNull(kit.find("ghost"));

    kit.dock(play, Dock.BOTTOM);
    services
        .files()
        .putInternal(
            "ui/same-edge.json",
            "{\"schemaVersion\":1,\"roots\":["
                + "{\"type\":\"Button\",\"id\":\"chrome\",\"label\":\"Chrome\",\"dock\":\"BOTTOM\"}"
                + "]}");
    EngineException dock =
        assertThrows(EngineException.class, () -> kit.add("ui/same-edge.json"));
    assertTrue(dock.getMessage().length() > 0, dock.getMessage());
    assertSame(play, kit.find("play"));
    assertNull(kit.find("chrome"));

    FakeUiKit unbound = new FakeUiKit();
    Button unboundPlay = unbound.button("play", "Play");
    EngineException files =
        assertThrows(EngineException.class, () -> unbound.add("ui/menu.json"));
    assertTrue(files.getMessage().contains("Files"), files.getMessage());
    assertSame(unboundPlay, unbound.find("play"));
  }

  private static FakeLocalization locWithMusic() {
    FakeLocalization loc = new FakeEngineServices().localization();
    Map<String, String> en = new HashMap<String, String>();
    en.put("shell.music", "Music");
    loc.putTable("en", en);
    loc.setLocale("en");
    return loc;
  }
}
