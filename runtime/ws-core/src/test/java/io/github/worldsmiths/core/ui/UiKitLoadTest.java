package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import io.github.worldsmiths.core.Font;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Public UiKit.load of a packaged UI document. */
class UiKitLoadTest {

  static final String MENU_JSON =
      "{"
          + "\"schemaVersion\":1,"
          + "\"roots\":["
          + "{\"type\":\"Panel\",\"id\":\"hud-panel\",\"pad\":8,"
          + "\"children\":[{\"type\":\"Label\",\"id\":\"shell-title\",\"textKey\":\"shell.title\",\"role\":\"TITLE\"}]},"
          + "{\"type\":\"VBox\",\"id\":\"shell-menu\",\"children\":["
          + "{\"type\":\"Button\",\"id\":\"play\",\"labelKey\":\"shell.play\"},"
          + "{\"type\":\"Button\",\"id\":\"settings\",\"labelKey\":\"shell.settings\"}"
          + "]}"
          + "]}";

  @Test
  void fakeLoadMenuDocumentFindsPlayAndSettings() {
    FakeEngineServices services = new FakeEngineServices();
    services.files().putInternal("ui/menu.json", MENU_JSON);
    UiKit kit = services.uiKit();

    kit.load("ui/menu.json");

    assertNotNull(kit.find("play"));
    assertNotNull(kit.find("settings"));
    assertSame(kit.find("play"), kit.findButton("play"));
    assertSame(kit.find("settings"), kit.findButton("settings"));
  }

  @Test
  void loadReplacesJavaBuiltOldPlay() {
    FakeEngineServices services = new FakeEngineServices();
    services.files().putInternal("ui/menu.json", MENU_JSON);
    UiKit kit = services.uiKit();
    kit.button("old-play", "Old");

    kit.load("ui/menu.json");

    assertNull(kit.find("old-play"));
    assertNotNull(kit.find("play"));
  }

  @Test
  void reloadSamePathYieldsNewPlayInstance() {
    FakeEngineServices services = new FakeEngineServices();
    services.files().putInternal("ui/menu.json", MENU_JSON);
    UiKit kit = services.uiKit();
    kit.load("ui/menu.json");
    Button first = kit.findButton("play");

    kit.load("ui/menu.json");
    Button second = kit.findButton("play");

    assertNotNull(second);
    assertNotSame(first, second);
  }

  @Test
  void missingDocumentThrowsNamesPathAndKeepsPreviousPlay() {
    FakeEngineServices services = new FakeEngineServices();
    UiKit kit = services.uiKit();
    Button play = kit.button("play", "Play");

    EngineException thrown =
        assertThrows(EngineException.class, () -> kit.load("ui/missing.json"));

    assertTrue(thrown.getMessage().contains("ui/missing.json"), thrown.getMessage());
    assertSame(play, kit.find("play"));
  }

  @Test
  void unknownTypeDuplicateIdAndNestedModalEachThrowAndKeepPreviousPlay() {
    FakeEngineServices services = new FakeEngineServices();
    UiKit kit = services.uiKit();
    Button play = kit.button("play", "Play");

    services
        .files()
        .putInternal(
            "ui/unknown.json",
            "{\"schemaVersion\":1,\"roots\":[{\"type\":\"NotAWidget\",\"id\":\"ghost\"}]}");
    EngineException unknown =
        assertThrows(EngineException.class, () -> kit.load("ui/unknown.json"));
    assertTrue(unknown.getMessage().contains("ui/unknown.json"), unknown.getMessage());
    assertSame(play, kit.find("play"));
    assertNull(kit.find("ghost"));

    services
        .files()
        .putInternal(
            "ui/dup.json",
            "{\"schemaVersion\":1,\"roots\":["
                + "{\"type\":\"Button\",\"id\":\"play\",\"label\":\"A\"},"
                + "{\"type\":\"Button\",\"id\":\"play\",\"label\":\"B\"}"
                + "]}");
    EngineException duplicate =
        assertThrows(EngineException.class, () -> kit.load("ui/dup.json"));
    assertTrue(duplicate.getMessage().contains("ui/dup.json"), duplicate.getMessage());
    assertSame(play, kit.find("play"));

    services
        .files()
        .putInternal(
            "ui/nested-modal.json",
            "{\"schemaVersion\":1,\"roots\":["
                + "{\"type\":\"VBox\",\"id\":\"host\",\"children\":["
                + "{\"type\":\"ModalOverlay\",\"id\":\"inner-modal\"}"
                + "]}"
                + "]}");
    EngineException nested =
        assertThrows(EngineException.class, () -> kit.load("ui/nested-modal.json"));
    assertTrue(nested.getMessage().contains("ui/nested-modal.json"), nested.getMessage());
    assertSame(play, kit.find("play"));
    assertNull(kit.find("inner-modal"));
  }

  @Test
  void keyBoundPlayStaysEmptyUntilRefreshLocalized() {
    FakeEngineServices services = new FakeEngineServices();
    services.files().putInternal("ui/menu.json", MENU_JSON);
    UiKit kit = services.uiKit();
    FakeLocalization loc = locWithPlay();

    kit.load("ui/menu.json");
    Button play = kit.findButton("play");
    assertEquals("", play.label());

    kit.refreshLocalized(loc);
    assertEquals("Play", play.label());
  }

  @Test
  void omittedThemeStillLayoutsWithTheSessionTheme() {
    FakeEngineServices services = new FakeEngineServices();
    services.files().putInternal("ui/menu.json", MENU_JSON);
    FakeUiKit kit = services.uiKit();
    kit.setTheme(Theme.defaults());
    kit.setViewport(360, 640, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("Play", 48f);
    kit.seedMeasureAdvance("Settings", 64f);
    kit.seedMeasureAdvance("", 8f);
    kit.seedMeasureLineHeight(16f);

    kit.load("ui/menu.json");
    kit.layout();

    Button play = kit.findButton("play");
    assertNotNull(play.bounds());
    assertTrue(play.bounds().width > 0f);
    assertTrue(play.bounds().height > 0f);
  }

  @Test
  void defaultKitWithFilesLoadsMenuDocument() {
    FakeFiles files = new FakeFiles();
    files.putInternal("ui/menu.json", MENU_JSON);
    DefaultUiKit kit = new DefaultUiKit(new FakeTextures(), files);

    kit.load("ui/menu.json");

    assertNotNull(kit.findButton("play"));
    assertNotNull(kit.findButton("settings"));
  }

  @Test
  void loadWithoutFilesFailsClosed() {
    FakeUiKit kit = new FakeUiKit();
    Button play = kit.button("play", "Play");

    EngineException thrown = assertThrows(EngineException.class, () -> kit.load("ui/menu.json"));

    assertTrue(thrown.getMessage().contains("Files"), thrown.getMessage());
    assertSame(play, kit.find("play"));
  }

  @Test
  void unknownDocumentKeyFailsClosedAndKeepsPreviousPlay() {
    FakeEngineServices services = new FakeEngineServices();
    UiKit kit = services.uiKit();
    Button play = kit.button("play", "Play");
    services
        .files()
        .putInternal(
            "ui/unknown-key.json",
            "{\"schemaVersion\":1,\"roots\":[{\"type\":\"Button\",\"id\":\"ok\",\"label\":\"Ok\",\"mystery\":true}]}");

    EngineException thrown =
        assertThrows(EngineException.class, () -> kit.load("ui/unknown-key.json"));

    assertTrue(thrown.getMessage().contains("ui/unknown-key.json"), thrown.getMessage());
    assertSame(play, kit.find("play"));
    assertNull(kit.find("ok"));
  }

  @Test
  void documentThatNamesThemeAppliesThatThemeAsset() {
    FakeEngineServices services = new FakeEngineServices();
    UiKit kit = services.uiKit();
    services.files().putInternal("ui/theme.json", UiKitThemeLoadTest.THEME_JSON);
    services
        .files()
        .putInternal(
            "ui/themed.json",
            "{\"schemaVersion\":1,\"theme\":\"ui/theme.json\",\"roots\":["
                + "{\"type\":\"Button\",\"id\":\"settings\",\"label\":\"Settings\",\"variation\":\"ghost\"}"
                + "]}");

    kit.load("ui/themed.json");

    assertNotNull(kit.findButton("settings"));
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    FakeUiKit fake = (FakeUiKit) kit;
    fake.seedMeasureAdvance("Settings", 64f);
    fake.seedMeasureLineHeight(16f);
    kit.layout();
    services.draw2d().clear();
    services.ui().putFont("fonts/hud.fnt");
    kit.draw(services.draw2d(), services.ui().createFont("fonts/hud.fnt"));
    assertTrue(
        UiKitThemeLoadTest.containsFilledColor(services.draw2d(), 0.10f, 0.12f, 0.16f, 0.45f),
        "document that names ui/theme.json must apply the ghost fill");
  }

  @Test
  void nestedPanelLoadsBesideARootHudPanel() {
    FakeEngineServices services = new FakeEngineServices();
    UiKit kit = services.uiKit();
    services
        .files()
        .putInternal(
            "ui/nested-panel.json",
            "{\"schemaVersion\":1,\"roots\":["
                + "{\"type\":\"Panel\",\"id\":\"hud-panel\",\"children\":["
                + "{\"type\":\"Panel\",\"id\":\"nested-card\",\"children\":["
                + "{\"type\":\"Label\",\"id\":\"card-title\",\"text\":\"Card\"}"
                + "]}"
                + "]},"
                + "{\"type\":\"VBox\",\"id\":\"shell-menu\",\"children\":["
                + "{\"type\":\"Button\",\"id\":\"play\",\"label\":\"Play\"}"
                + "]}"
                + "]}");

    kit.load("ui/nested-panel.json");

    assertNotNull(kit.findPanel("hud-panel"));
    assertNotNull(kit.findPanel("nested-card"));
    assertNotNull(kit.findButton("play"));
  }

  @Test
  void loadDoesNotUnbindProductionMeasure() {
    FakeFiles files = new FakeFiles();
    files.putInternal("ui/menu.json", MENU_JSON);
    FakeTextures textures = new FakeTextures();
    DefaultUiKit kit = new DefaultUiKit(textures, files);
    kit.setViewport(360, 640, Insets.ZERO, 1f);
    FakeEngineServices fonts = new FakeEngineServices();
    fonts.ui().putFont("fonts/hud.fnt");
    Font font = fonts.ui().createFont("fonts/hud.fnt");
    kit.bindMeasure(font);

    kit.load("ui/menu.json");
    kit.refreshLocalized(locWithPlay());
    kit.layout();

    assertNotNull(kit.findButton("play").bounds());
  }

  @Test
  void shellNeededPropertiesAreExpressibleInTheDocument() {
    FakeEngineServices services = new FakeEngineServices();
    services.textures().putTexture("ui/hud-icon.png", 32, 32);
    services
        .files()
        .putInternal(
            "ui/shell.json",
            "{"
                + "\"schemaVersion\":1,"
                + "\"roots\":["
                + "{\"type\":\"Panel\",\"id\":\"hud-panel\",\"pad\":8,\"children\":["
                + "{\"type\":\"Label\",\"id\":\"shell-title\",\"textKey\":\"shell.title\",\"role\":\"TITLE\"}"
                + "]},"
                + "{\"type\":\"VBox\",\"id\":\"shell-menu\",\"children\":["
                + "{\"type\":\"Button\",\"id\":\"play\",\"labelKey\":\"shell.play\",\"icon\":\"ui/hud-icon.png\"},"
                + "{\"type\":\"Button\",\"id\":\"settings\",\"labelKey\":\"shell.settings\",\"variation\":\"ghost\"}"
                + "]},"
                + "{\"type\":\"ModalOverlay\",\"id\":\"settings-modal\",\"visible\":false,\"children\":["
                + "{\"type\":\"VBox\",\"id\":\"settings-rows\",\"children\":["
                + "{\"type\":\"Grid\",\"id\":\"settings-grid\",\"columns\":2,\"gap\":8,\"pad\":4,\"children\":["
                + "{\"type\":\"Label\",\"id\":\"music-label\",\"text\":\"Music\"},"
                + "{\"type\":\"Toggle\",\"id\":\"music-toggle\",\"labelledBy\":\"music-label\"},"
                + "{\"type\":\"Label\",\"id\":\"volume-label\",\"text\":\"Volume\"},"
                + "{\"type\":\"Slider\",\"id\":\"volume-slider\",\"min\":0,\"max\":1,\"step\":0.1,\"labelledBy\":\"volume-label\"}"
                + "]},"
                + "{\"type\":\"CheckBox\",\"id\":\"hints-checkbox\",\"label\":\"Hints\"},"
                + "{\"type\":\"Dropdown\",\"id\":\"difficulty\",\"items\":["
                + "{\"id\":\"easy\",\"label\":\"Easy\"},{\"id\":\"hard\",\"label\":\"Hard\"}"
                + "]},"
                + "{\"type\":\"Button\",\"id\":\"locale-toggle\",\"label\":\"Locale\",\"selected\":true}"
                + "]}"
                + "]},"
                + "{\"type\":\"HBox\",\"id\":\"bottom-chrome\",\"dock\":\"BOTTOM\",\"expand\":[\"load-progress\"],\"children\":["
                + "{\"type\":\"Image\",\"id\":\"hud-icon\",\"path\":\"ui/hud-icon.png\",\"size\":[32,32]},"
                + "{\"type\":\"ColorRect\",\"id\":\"hud-fill\",\"size\":[16,16],\"color\":[0.90,0.28,0.24,1]},"
                + "{\"type\":\"Label\",\"id\":\"chrome-label\",\"textKey\":\"shell.chrome_label\"},"
                + "{\"type\":\"ProgressBar\",\"id\":\"load-progress\",\"min\":0,\"max\":1,\"value\":0.4}"
                + "]}"
                + "]}");
    UiKit kit = services.uiKit();

    kit.load("ui/shell.json");

    assertNotNull(kit.findPanel("hud-panel"));
    assertNotNull(kit.findButton("play"));
    assertNotNull(kit.findModal("settings-modal"));
    assertNotNull(kit.findGrid("settings-grid"));
    assertNotNull(kit.findToggle("music-toggle"));
    assertNotNull(kit.findSlider("volume-slider"));
    assertNotNull(kit.findDropdown("difficulty"));
    assertNotNull(kit.find("easy"));
    assertTrue(kit.findButton("locale-toggle").selected());
    assertNotNull(kit.findImage("hud-icon"));
    assertNotNull(kit.findProgress("load-progress"));
    assertEquals(0.4f, kit.findProgress("load-progress").value(), 0.0001f);
  }

  @Test
  void fullFactoryCatalogLoadsFromADocument() {
    FakeEngineServices services = new FakeEngineServices();
    services
        .files()
        .putInternal(
            "ui/catalog.json",
            "{"
                + "\"schemaVersion\":1,"
                + "\"roots\":["
                + "{\"type\":\"VBox\",\"id\":\"host\",\"children\":["
                + "{\"type\":\"TextField\",\"id\":\"name-field\",\"placeholder\":\"Name\"},"
                + "{\"type\":\"Spacer\",\"id\":\"gap\",\"size\":8},"
                + "{\"type\":\"RadioGroup\",\"id\":\"quality-group\",\"children\":["
                + "{\"type\":\"Radio\",\"id\":\"quality-high\",\"label\":\"High\"}"
                + "]},"
                + "{\"type\":\"Scroll\",\"id\":\"credits-scroll\",\"children\":["
                + "{\"type\":\"Label\",\"id\":\"credits\",\"text\":\"Credits\"}"
                + "]},"
                + "{\"type\":\"List\",\"id\":\"level-list\",\"items\":[{\"id\":\"level-one\",\"label\":\"One\"}]},"
                + "{\"type\":\"Tabs\",\"id\":\"main-tabs\",\"tabs\":["
                + "{\"id\":\"audio-tab\",\"label\":\"Audio\",\"page\":{\"type\":\"Label\",\"id\":\"audio-page\",\"text\":\"Audio\"}}"
                + "]}"
                + "]}"
                + "]}");
    UiKit kit = services.uiKit();

    kit.load("ui/catalog.json");

    assertNotNull(kit.findTextField("name-field"));
    assertNotNull(kit.findSpacer("gap"));
    assertNotNull(kit.findRadioGroup("quality-group"));
    assertNotNull(kit.findRadio("quality-high"));
    assertNotNull(kit.findScroll("credits-scroll"));
    assertNotNull(kit.findList("level-list"));
    assertNotNull(kit.find("level-one"));
    assertNotNull(kit.findTabs("main-tabs"));
    assertNotNull(kit.find("audio-tab"));
    assertNotNull(kit.findLabel("audio-page"));
  }

  private static FakeLocalization locWithPlay() {
    FakeLocalization loc = new FakeEngineServices().localization();
    Map<String, String> en = new HashMap<String, String>();
    en.put("shell.title", "Title");
    en.put("shell.play", "Play");
    en.put("shell.settings", "Settings");
    loc.putTable("en", en);
    loc.setLocale("en");
    return loc;
  }
}
