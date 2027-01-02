package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.DrawMode;
import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.FakeDraw2D;
import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.Font;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Public UiKit.loadTheme of a packaged Theme asset. */
class UiKitThemeLoadTest {

  static final String THEME_JSON =
      "{"
          + "\"schemaVersion\":1,"
          + "\"panelNine\":{\"path\":\"ui/panel.png\",\"left\":8,\"right\":8,\"top\":8,\"bottom\":8},"
          + "\"buttonVariations\":{"
          + "\"ghost\":{"
          + "\"fill\":[0.10,0.12,0.16,0.45],"
          + "\"selected\":[0.22,0.55,0.40,1.0]"
          + "}"
          + "}"
          + "}";

  @Test
  void fakeLoadThemePaintsGhostFillAndPanelNineSlice() {
    FakeEngineServices services = new FakeEngineServices();
    services.textures().putTexture("ui/panel.png", 32, 32);
    services.files().putInternal("ui/theme.json", THEME_JSON);
    FakeUiKit kit = services.uiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("Settings", 64f);
    kit.seedMeasureAdvance("Title", 40f);
    kit.seedMeasureLineHeight(16f);

    kit.loadTheme("ui/theme.json");

    Panel chrome = kit.panel("hud-panel");
    chrome.label("shell-title", "Title");
    chrome.pad(8f);
    Button settings = kit.button("settings", "Settings").variation("ghost");
    kit.vbox("shell-menu").add(settings);
    kit.layout();

    services.draw2d().clear();
    kit.draw(services.draw2d(), hudFont(services));

    assertTrue(
        containsFilledColor(services.draw2d(), 0.10f, 0.12f, 0.16f, 0.45f),
        "ghost Button must paint fill from ui/theme.json");
    List<FakeDraw2D.Command> regions = texturedRegions(services.draw2d());
    assertTrue(regions.size() >= 1, "Panel must paint nine-slice from ui/panel.png");
    for (FakeDraw2D.Command region : regions) {
      assertTrue("ui/panel.png".equals(region.path), region.path);
    }
  }

  @Test
  void documentThatNamesThemeAppliesGhostFillAfterLoad() {
    FakeEngineServices services = new FakeEngineServices();
    services.files().putInternal("ui/theme.json", THEME_JSON);
    services
        .files()
        .putInternal(
            "ui/themed.json",
            "{\"schemaVersion\":1,\"theme\":\"ui/theme.json\",\"roots\":["
                + "{\"type\":\"VBox\",\"id\":\"shell-menu\",\"children\":["
                + "{\"type\":\"Button\",\"id\":\"settings\",\"label\":\"Settings\",\"variation\":\"ghost\"}"
                + "]}"
                + "]}");
    FakeUiKit kit = services.uiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("Settings", 64f);
    kit.seedMeasureLineHeight(16f);

    kit.load("ui/themed.json");
    kit.layout();
    services.draw2d().clear();
    kit.draw(services.draw2d(), hudFont(services));

    assertTrue(
        containsFilledColor(services.draw2d(), 0.10f, 0.12f, 0.16f, 0.45f),
        "document theme must apply ghost fill from ui/theme.json");
  }

  @Test
  void missingThemePathThrowsNamesPathAndKeepsPreviousTheme() {
    FakeEngineServices services = new FakeEngineServices();
    FakeUiKit kit = services.uiKit();
    kit.setTheme(
        Theme.defaults()
            .withButtonVariation(
                "ghost", 0.01f, 0.02f, 0.03f, 0.04f, 0.22f, 0.55f, 0.40f, 1f));
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("Settings", 64f);
    kit.seedMeasureLineHeight(16f);
    kit.button("settings", "Settings").variation("ghost");
    kit.layout();

    EngineException thrown =
        assertThrows(EngineException.class, () -> kit.loadTheme("ui/missing-theme.json"));

    assertTrue(thrown.getMessage().contains("ui/missing-theme.json"), thrown.getMessage());
    services.draw2d().clear();
    kit.draw(services.draw2d(), hudFont(services));
    assertTrue(
        containsFilledColor(services.draw2d(), 0.01f, 0.02f, 0.03f, 0.04f),
        "missing Theme path must keep the previous ghost fill");
  }

  @Test
  void nonFiniteGhostFillThrowsAndKeepsPreviousTheme() {
    FakeEngineServices services = new FakeEngineServices();
    FakeUiKit kit = services.uiKit();
    kit.setTheme(
        Theme.defaults()
            .withButtonVariation(
                "ghost", 0.01f, 0.02f, 0.03f, 0.04f, 0.22f, 0.55f, 0.40f, 1f));
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("Settings", 64f);
    kit.seedMeasureLineHeight(16f);
    kit.button("settings", "Settings").variation("ghost");
    kit.layout();
    services
        .files()
        .putInternal(
            "ui/bad-theme.json",
            "{"
                + "\"schemaVersion\":1,"
                + "\"buttonVariations\":{"
                + "\"ghost\":{"
                + "\"fill\":[NaN,0.12,0.16,0.45],"
                + "\"selected\":[0.22,0.55,0.40,1.0]"
                + "}"
                + "}"
                + "}");

    EngineException thrown =
        assertThrows(EngineException.class, () -> kit.loadTheme("ui/bad-theme.json"));

    assertTrue(thrown.getMessage().contains("ui/bad-theme.json"), thrown.getMessage());
    services.draw2d().clear();
    kit.draw(services.draw2d(), hudFont(services));
    assertTrue(
        containsFilledColor(services.draw2d(), 0.01f, 0.02f, 0.03f, 0.04f),
        "non-finite ghost fill must keep the previous ghost fill");
  }

  @Test
  void unknownThemeKeyFailsClosedAndKeepsPreviousTheme() {
    FakeEngineServices services = new FakeEngineServices();
    FakeUiKit kit = services.uiKit();
    kit.setTheme(
        Theme.defaults()
            .withButtonVariation(
                "ghost", 0.01f, 0.02f, 0.03f, 0.04f, 0.22f, 0.55f, 0.40f, 1f));
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("Settings", 64f);
    kit.seedMeasureLineHeight(16f);
    kit.button("settings", "Settings").variation("ghost");
    kit.layout();
    services
        .files()
        .putInternal(
            "ui/unknown-theme.json",
            "{\"schemaVersion\":1,\"mystery\":true,\"buttonVariations\":{\"ghost\":{\"fill\":[0.10,0.12,0.16,0.45],\"selected\":[0.22,0.55,0.40,1.0]}}}");

    EngineException thrown =
        assertThrows(EngineException.class, () -> kit.loadTheme("ui/unknown-theme.json"));

    assertTrue(thrown.getMessage().contains("ui/unknown-theme.json"), thrown.getMessage());
    services.draw2d().clear();
    kit.draw(services.draw2d(), hudFont(services));
    assertTrue(
        containsFilledColor(services.draw2d(), 0.01f, 0.02f, 0.03f, 0.04f),
        "unknown Theme key must keep the previous ghost fill");
  }

  @Test
  void authoredButtonRolePaintsAndOmittedRolesKeepDefaults() {
    FakeEngineServices services = new FakeEngineServices();
    FakeUiKit kit = services.uiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("Play", 48f);
    kit.seedMeasureAdvance("Settings", 64f);
    kit.seedMeasureLineHeight(16f);
    services
        .files()
        .putInternal(
            "ui/roles.json",
            "{"
                + "\"schemaVersion\":1,"
                + "\"button\":[0.11,0.22,0.33,0.44],"
                + "\"buttonVariations\":{"
                + "\"ghost\":{"
                + "\"fill\":[0.10,0.12,0.16,0.45],"
                + "\"selected\":[0.22,0.55,0.40,1.0]"
                + "}"
                + "}"
                + "}");

    kit.loadTheme("ui/roles.json");
    VBox menu = kit.vbox("shell-menu");
    Button play = kit.button("play", "Play");
    Button settings = kit.button("settings", "Settings").variation("ghost");
    menu.add(play);
    menu.add(settings);
    kit.layout();
    services.draw2d().clear();
    kit.draw(services.draw2d(), hudFont(services));

    assertTrue(
        containsFilledColor(services.draw2d(), 0.11f, 0.22f, 0.33f, 0.44f),
        "authored button role must paint from the Theme asset");
    assertTrue(
        containsFilledColor(services.draw2d(), 0.10f, 0.12f, 0.16f, 0.45f),
        "ghost fill still paints beside the authored button role");
  }

  @Test
  void missingNineSliceTextureFailsAtDrawAfterThemeLoad() {
    FakeEngineServices services = new FakeEngineServices();
    FakeUiKit kit = services.uiKit();
    services
        .files()
        .putInternal(
            "ui/missing-skin.json",
            "{\"schemaVersion\":1,\"panelNine\":{\"path\":\"ui/missing-panel.png\",\"left\":8,\"right\":8,\"top\":8,\"bottom\":8}}");
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("Title", 40f);
    kit.seedMeasureLineHeight(16f);

    kit.loadTheme("ui/missing-skin.json");
    Panel chrome = kit.panel("hud-panel");
    chrome.label("shell-title", "Title");
    kit.layout();

    EngineException thrown =
        assertThrows(
            EngineException.class, () -> kit.draw(services.draw2d(), hudFont(services)));
    assertTrue(thrown.getMessage().contains("ui/missing-panel.png"), thrown.getMessage());
  }

  @Test
  void documentNamedMissingThemeKeepsPreviousTreeAndTheme() {
    FakeEngineServices services = new FakeEngineServices();
    FakeUiKit kit = services.uiKit();
    kit.setTheme(
        Theme.defaults()
            .withButtonVariation(
                "ghost", 0.01f, 0.02f, 0.03f, 0.04f, 0.22f, 0.55f, 0.40f, 1f));
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("Settings", 64f);
    kit.seedMeasureLineHeight(16f);
    Button settings = kit.button("settings", "Settings").variation("ghost");
    kit.layout();
    services
        .files()
        .putInternal(
            "ui/themed-missing.json",
            "{\"schemaVersion\":1,\"theme\":\"ui/missing-theme.json\",\"roots\":["
                + "{\"type\":\"Button\",\"id\":\"play\",\"label\":\"Play\"}"
                + "]}");

    EngineException thrown =
        assertThrows(EngineException.class, () -> kit.load("ui/themed-missing.json"));

    assertTrue(thrown.getMessage().contains("ui/missing-theme.json"), thrown.getMessage());
    org.junit.jupiter.api.Assertions.assertSame(settings, kit.find("settings"));
    org.junit.jupiter.api.Assertions.assertNull(kit.find("play"));
    services.draw2d().clear();
    kit.draw(services.draw2d(), hudFont(services));
    assertTrue(
        containsFilledColor(services.draw2d(), 0.01f, 0.02f, 0.03f, 0.04f),
        "failed document theme apply must keep the previous Theme");
  }

  @Test
  void omittedDocumentThemeKeepsAThemeLoadedFromFile() {
    FakeEngineServices services = new FakeEngineServices();
    services.files().putInternal("ui/theme.json", THEME_JSON);
    services
        .files()
        .putInternal(
            "ui/menu.json",
            "{\"schemaVersion\":1,\"roots\":["
                + "{\"type\":\"Button\",\"id\":\"settings\",\"label\":\"Settings\",\"variation\":\"ghost\"}"
                + "]}");
    FakeUiKit kit = services.uiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("Settings", 64f);
    kit.seedMeasureLineHeight(16f);

    kit.loadTheme("ui/theme.json");
    kit.load("ui/menu.json");
    kit.layout();
    services.draw2d().clear();
    kit.draw(services.draw2d(), hudFont(services));

    assertTrue(
        containsFilledColor(services.draw2d(), 0.10f, 0.12f, 0.16f, 0.45f),
        "omitted document theme must keep the Theme loaded from file");
  }

  @Test
  void authoredTitleSizeAndRadioLabelVariationsLoad() {
    FakeEngineServices services = new FakeEngineServices();
    FakeUiKit kit = services.uiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("Title", 40f);
    kit.seedMeasureAdvance("High", 32f);
    kit.seedMeasureAdvance("Caption", 48f);
    kit.seedMeasureLineHeight(16f);
    services
        .files()
        .putInternal(
            "ui/look.json",
            "{"
                + "\"schemaVersion\":1,"
                + "\"title\":28,"
                + "\"radioVariations\":{\"chip\":{\"fill\":[0.15,0.16,0.17,0.18]}},"
                + "\"labelVariations\":{\"caption\":{\"color\":[0.9,0.8,0.7,1.0],\"fill\":[0.1,0.1,0.1,0.2]}}"
                + "}");

    kit.loadTheme("ui/look.json");
    Label title = kit.label("shell-title", "Title").role(TextStyle.Role.TITLE).variation("caption");
    RadioGroup group = kit.radioGroup("quality");
    Radio high = kit.radio("quality-high", "High").variation("chip");
    group.add(high);
    kit.layout();
    services.ui().putFont("fonts/hud.fnt");
    Font font = services.ui().createFont("fonts/hud.fnt");
    services.ui().clear();
    kit.draw(services.draw2d(), font);

    org.junit.jupiter.api.Assertions.assertEquals(28f, drawSize(services, "Title"), 0.01f);
    org.junit.jupiter.api.Assertions.assertNotNull(title);
  }

  @Test
  void defaultKitWithFilesLoadsThemeAsset() {
    io.github.worldsmiths.core.FakeFiles files = new io.github.worldsmiths.core.FakeFiles();
    files.putInternal("ui/theme.json", THEME_JSON);
    io.github.worldsmiths.core.FakeTextures textures = new io.github.worldsmiths.core.FakeTextures();
    textures.putTexture("ui/panel.png", 32, 32);
    DefaultUiKit kit = new DefaultUiKit(textures, files);
    FakeEngineServices fonts = new FakeEngineServices();
    fonts.ui().putFont("fonts/hud.fnt");
    Font font = fonts.ui().createFont("fonts/hud.fnt");
    kit.bindMeasure(font);
    kit.setViewport(400, 600, Insets.ZERO, 1f);

    kit.loadTheme("ui/theme.json");
    kit.panel("hud-panel").pad(8f);
    kit.button("settings", "Settings").variation("ghost");
    kit.layout();
    FakeDraw2D draw2d = new FakeDraw2D();
    draw2d.bindTextures(textures);
    kit.draw(draw2d, font);

    assertTrue(
        containsFilledColor(draw2d, 0.10f, 0.12f, 0.16f, 0.45f),
        "Default kit must paint ghost fill from the Theme asset");
  }

  private static float drawSize(FakeEngineServices services, String text) {
    for (io.github.worldsmiths.core.FakeUi.Command cmd : services.ui().commands()) {
      if (cmd.kind == io.github.worldsmiths.core.FakeUi.Command.Kind.DRAW_STRING
          && text.equals(cmd.text)) {
        return cmd.sizePx;
      }
    }
    return Float.NaN;
  }

  private static Font hudFont(FakeEngineServices services) {
    services.ui().putFont("fonts/hud.fnt");
    return services.ui().createFont("fonts/hud.fnt");
  }

  private static List<FakeDraw2D.Command> texturedRegions(FakeDraw2D draw2d) {
    List<FakeDraw2D.Command> regions = new ArrayList<FakeDraw2D.Command>();
    for (FakeDraw2D.Command command : draw2d.commands()) {
      if (command.kind == FakeDraw2D.Command.Kind.TEXTURED_REGION) {
        regions.add(command);
      }
    }
    return regions;
  }

  static boolean containsFilledColor(FakeDraw2D draw2d, float r, float g, float b, float a) {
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
