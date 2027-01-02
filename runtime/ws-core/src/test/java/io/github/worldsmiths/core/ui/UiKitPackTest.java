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
import io.github.worldsmiths.core.FakeInput;
import io.github.worldsmiths.core.FakeTextures;
import org.junit.jupiter.api.Test;

/** Public UiKit.pack / instance of a packed UI prototype. */
class UiKitPackTest {

  static final String MENU_JSON = UiKitLoadTest.MENU_JSON;

  static final String ROW_JSON =
      "{"
          + "\"schemaVersion\":1,"
          + "\"roots\":["
          + "{\"type\":\"VBox\",\"id\":\"row\",\"children\":["
          + "{\"type\":\"Label\",\"id\":\"title\",\"text\":\"Title\"},"
          + "{\"type\":\"Toggle\",\"id\":\"on\",\"labelledBy\":\"title\"}"
          + "]}"
          + "]}";

  static final String TWO_ROOT_JSON =
      "{"
          + "\"schemaVersion\":1,"
          + "\"roots\":["
          + "{\"type\":\"Label\",\"id\":\"left\",\"text\":\"Left\"},"
          + "{\"type\":\"Label\",\"id\":\"right\",\"text\":\"Right\"}"
          + "]}";

  static final String REWRITE_JSON =
      "{"
          + "\"schemaVersion\":1,"
          + "\"roots\":["
          + "{\"type\":\"VBox\",\"id\":\"host\",\"expand\":[\"fill\"],\"children\":["
          + "{\"type\":\"Spacer\",\"id\":\"fill\",\"size\":8},"
          + "{\"type\":\"Dropdown\",\"id\":\"difficulty\",\"selected\":\"hard\",\"items\":["
          + "{\"id\":\"easy\",\"label\":\"Easy\"},{\"id\":\"hard\",\"label\":\"Hard\"}"
          + "]},"
          + "{\"type\":\"List\",\"id\":\"choices\",\"selected\":\"two\",\"items\":["
          + "{\"id\":\"one\",\"label\":\"One\"},{\"id\":\"two\",\"label\":\"Two\"}"
          + "]},"
          + "{\"type\":\"Tabs\",\"id\":\"pages\",\"selected\":\"home\",\"tabs\":["
          + "{\"id\":\"home\",\"label\":\"Home\",\"page\":{\"type\":\"Label\",\"id\":\"home-page\",\"text\":\"Home\"}}"
          + "]}"
          + "]},"
          + "{\"type\":\"ModalOverlay\",\"id\":\"dialog\",\"dismissId\":\"close\",\"dismiss\":\"Close\"}"
          + "]}";

  @Test
  void fakePackRowKeepsPlayAndLeavesTitleOffTheLiveTree() {
    FakeEngineServices services = new FakeEngineServices();
    services.files().putInternal("ui/row.json", ROW_JSON);
    UiKit kit = services.uiKit();
    Button play = kit.button("play", "Play");

    PackedUi packed = kit.pack("ui/row.json");

    assertNotNull(packed);
    assertSame(play, kit.find("play"));
    assertNull(kit.find("title"));
    assertNull(kit.find("row"));
  }

  @Test
  void packingTheSamePathTwiceYieldsTwoDistinctHandles() {
    FakeEngineServices services = new FakeEngineServices();
    services.files().putInternal("ui/row.json", ROW_JSON);
    UiKit kit = services.uiKit();

    PackedUi first = kit.pack("ui/row.json");
    PackedUi second = kit.pack("ui/row.json");

    assertNotNull(first);
    assertNotNull(second);
    assertNotSame(first, second);
  }

  @Test
  void missingPackPathThrowsNamesPathAndKeepsPlay() {
    FakeEngineServices services = new FakeEngineServices();
    UiKit kit = services.uiKit();
    Button play = kit.button("play", "Play");

    EngineException thrown =
        assertThrows(EngineException.class, () -> kit.pack("ui/missing.json"));

    assertTrue(thrown.getMessage().contains("ui/missing.json"), thrown.getMessage());
    assertSame(play, kit.find("play"));
    assertNull(kit.find("title"));
  }

  @Test
  void fakeAndDefaultInstancePrefixRowAFindsPrefixedTitleAndKeepsPlay() {
    FakeEngineServices services = new FakeEngineServices();
    services.files().putInternal("ui/row.json", ROW_JSON);
    UiKit fake = services.uiKit();
    Button fakePlay = fake.button("play", "Play");
    PackedUi fakePack = fake.pack("ui/row.json");

    UiInstance fakeInstance = fake.instance(fakePack, "row-a", null);

    assertNotNull(fakeInstance);
    assertSame(fakePlay, fake.find("play"));
    assertNotNull(fake.find("row-a/title"));
    assertSame(fake.find("row-a/title"), fake.findLabel("row-a/title"));

    FakeFiles files = new FakeFiles();
    files.putInternal("ui/row.json", ROW_JSON);
    DefaultUiKit production = new DefaultUiKit(new FakeTextures(), files);
    Button productionPlay = production.button("play", "Play");
    PackedUi productionPack = production.pack("ui/row.json");
    production.instance(productionPack, "row-a", null);
    assertSame(productionPlay, production.find("play"));
    assertNotNull(production.findLabel("row-a/title"));
  }

  @Test
  void twoInstancesStayUniqueAndEachToggleIsLabelledByItsOwnTitle() {
    FakeEngineServices services = new FakeEngineServices();
    services.files().putInternal("ui/row.json", ROW_JSON);
    FakeUiKit kit = services.uiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("Title", 40f);
    kit.seedMeasureLineHeight(16f);
    PackedUi packed = kit.pack("ui/row.json");

    kit.instance(packed, "row-a", null);
    kit.instance(packed, "row-b", null);

    assertNotNull(kit.find("row-a/title"));
    assertNotNull(kit.find("row-b/title"));
    assertNull(kit.find("title"));
    Toggle onA = kit.findToggle("row-a/on");
    Toggle onB = kit.findToggle("row-b/on");
    assertNotNull(onA);
    assertNotNull(onB);
    assertFalse(onA.checked());
    assertFalse(onB.checked());

    kit.layout();
    tapLabel(kit, kit.findLabel("row-a/title"));
    assertTrue(onA.checked());
    assertFalse(onB.checked());

    tapLabel(kit, kit.findLabel("row-b/title"));
    assertTrue(onA.checked());
    assertTrue(onB.checked());
  }

  @Test
  void handleLookupUsesDocumentIdAndKitLookupOfTitleMisses() {
    FakeEngineServices services = new FakeEngineServices();
    services.files().putInternal("ui/row.json", ROW_JSON);
    UiKit kit = services.uiKit();
    PackedUi packed = kit.pack("ui/row.json");
    UiInstance instance = kit.instance(packed, "row-a", null);

    Label local = instance.findLabel("title");

    assertNotNull(local);
    assertSame(kit.find("row-a/title"), local);
    assertNull(kit.find("title"));
    assertNull(instance.find("row-a/title"));
  }

  @Test
  void blankPrefixThrowsAndKeepsPlay() {
    FakeEngineServices services = new FakeEngineServices();
    services.files().putInternal("ui/row.json", ROW_JSON);
    UiKit kit = services.uiKit();
    Button play = kit.button("play", "Play");
    PackedUi packed = kit.pack("ui/row.json");

    EngineException blank =
        assertThrows(EngineException.class, () -> kit.instance(packed, "", null));
    assertTrue(blank.getMessage().length() > 0, blank.getMessage());
    EngineException missing =
        assertThrows(EngineException.class, () -> kit.instance(packed, null, null));
    assertTrue(missing.getMessage().length() > 0, missing.getMessage());
    assertSame(play, kit.find("play"));
    assertNull(kit.find("title"));
    assertNull(kit.find("row-a/title"));
  }

  @Test
  void secondInstanceWithTheSamePrefixThrowsAndKeepsTheFirstCopy() {
    FakeEngineServices services = new FakeEngineServices();
    services.files().putInternal("ui/row.json", ROW_JSON);
    UiKit kit = services.uiKit();
    PackedUi packed = kit.pack("ui/row.json");
    kit.instance(packed, "row-a", null);
    Label first = kit.findLabel("row-a/title");

    EngineException thrown =
        assertThrows(EngineException.class, () -> kit.instance(packed, "row-a", null));

    assertTrue(thrown.getMessage().length() > 0, thrown.getMessage());
    assertSame(first, kit.find("row-a/title"));
    assertEquals(1, countPrefixedTitles(kit, "row-a/title"));
  }

  @Test
  void disposeRowALeavesPlayAndRowB() {
    FakeEngineServices services = new FakeEngineServices();
    services.files().putInternal("ui/row.json", ROW_JSON);
    UiKit kit = services.uiKit();
    Button play = kit.button("play", "Play");
    PackedUi packed = kit.pack("ui/row.json");
    UiInstance rowA = kit.instance(packed, "row-a", null);
    kit.instance(packed, "row-b", null);

    rowA.dispose();

    assertSame(play, kit.find("play"));
    assertNotNull(kit.find("row-b/title"));
    assertNull(kit.find("row-a/title"));
    rowA.dispose();
    assertSame(play, kit.find("play"));
    assertNotNull(kit.find("row-b/title"));
  }

  @Test
  void disposeAfterClearDoesNotThrowAndLeavesTheTreeEmpty() {
    FakeEngineServices services = new FakeEngineServices();
    services.files().putInternal("ui/row.json", ROW_JSON);
    UiKit kit = services.uiKit();
    PackedUi packed = kit.pack("ui/row.json");
    UiInstance instance = kit.instance(packed, "row-a", null);

    kit.clear();
    instance.dispose();

    assertNull(kit.find("play"));
    assertNull(kit.find("row-a/title"));
  }

  @Test
  void loadAfterInstanceDropsPrefixedTitleAndLaterDisposeDoesNotThrow() {
    FakeEngineServices services = new FakeEngineServices();
    services.files().putInternal("ui/menu.json", MENU_JSON);
    services.files().putInternal("ui/row.json", ROW_JSON);
    UiKit kit = services.uiKit();
    kit.load("ui/menu.json");
    PackedUi packed = kit.pack("ui/row.json");
    UiInstance instance = kit.instance(packed, "row-a", null);
    assertNotNull(kit.find("row-a/title"));

    kit.load("ui/menu.json");

    assertNotNull(kit.find("play"));
    assertNull(kit.find("row-a/title"));
    instance.dispose();
    assertNotNull(kit.find("play"));
  }

  @Test
  void graftUnderHostMakesPrefixedRowAChildOfHost() {
    FakeEngineServices services = new FakeEngineServices();
    services.files().putInternal("ui/row.json", ROW_JSON);
    FakeUiKit kit = services.uiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("Title", 40f);
    kit.seedMeasureLineHeight(16f);
    VBox host = kit.vbox("host");
    PackedUi packed = kit.pack("ui/row.json");

    kit.instance(packed, "row-a", host);

    assertSame(host, kit.find("host"));
    VBox grafted = kit.findVBox("row-a/row");
    assertNotNull(grafted);
    assertNotNull(kit.find("row-a/title"));
    kit.layout();
    assertNotNull(host.bounds());
    assertNotNull(grafted.bounds());
    assertTrue(
        host.bounds().contains(grafted.bounds().centerX(), grafted.bounds().centerY()),
        "grafted row must layout inside host");
    host.remove(grafted);
    assertNull(kit.find("row-a/row"));
    assertSame(host, kit.find("host"));
  }

  @Test
  void graftOfATwoRootPackThrowsAndLeavesHostUnchanged() {
    FakeEngineServices services = new FakeEngineServices();
    services.files().putInternal("ui/two-roots.json", TWO_ROOT_JSON);
    UiKit kit = services.uiKit();
    VBox host = kit.vbox("host");
    PackedUi packed = kit.pack("ui/two-roots.json");

    EngineException thrown =
        assertThrows(EngineException.class, () -> kit.instance(packed, "row-a", host));

    assertTrue(thrown.getMessage().length() > 0, thrown.getMessage());
    assertSame(host, kit.find("host"));
    assertNull(kit.find("row-a/left"));
    assertNull(kit.find("row-a/right"));
    assertNull(kit.find("left"));
    assertNull(kit.find("right"));
  }

  @Test
  void packedDocumentThemeIsIgnoredAndSessionThemeStays() {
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
            "ui/themed-row.json",
            "{\"schemaVersion\":1,\"theme\":\"ui/theme.json\",\"roots\":["
                + "{\"type\":\"VBox\",\"id\":\"settings-host\",\"children\":["
                + "{\"type\":\"Button\",\"id\":\"settings\",\"label\":\"Settings\",\"variation\":\"ghost\"}"
                + "]}"
                + "]}");
    kit.load("ui/menu.json");
    PackedUi packed = kit.pack("ui/themed-row.json");

    kit.instance(packed, "row-a", null);

    assertNotNull(kit.findButton("play"));
    assertNotNull(kit.findButton("row-a/settings"));
    kit.layout();
    services.draw2d().clear();
    services.ui().putFont("fonts/hud.fnt");
    kit.draw(services.draw2d(), services.ui().createFont("fonts/hud.fnt"));
    assertTrue(
        UiKitThemeLoadTest.containsFilledColor(services.draw2d(), 0.01f, 0.02f, 0.03f, 0.04f),
        "instance must leave the session Theme ghost fill");
    assertFalse(
        UiKitThemeLoadTest.containsFilledColor(services.draw2d(), 0.10f, 0.12f, 0.16f, 0.45f),
        "instance must ignore the packed document Theme");
  }

  @Test
  void missingInstancePathThrowsNamesPathAndKeepsPlay() {
    FakeEngineServices services = new FakeEngineServices();
    UiKit kit = services.uiKit();
    Button play = kit.button("play", "Play");

    EngineException thrown =
        assertThrows(
            EngineException.class, () -> kit.instance("ui/missing.json", "row-a", null));

    assertTrue(thrown.getMessage().contains("ui/missing.json"), thrown.getMessage());
    assertSame(play, kit.find("play"));
    assertNull(kit.find("row-a/title"));
  }

  @Test
  void addPackedKeepsDocumentIdsAndPathInstanceRewrites() {
    FakeEngineServices services = new FakeEngineServices();
    services.files().putInternal("ui/menu.json", MENU_JSON);
    services.files().putInternal("ui/settings.json", UiKitAddTest.SETTINGS_JSON);
    services.files().putInternal("ui/row.json", ROW_JSON);
    UiKit kit = services.uiKit();
    kit.load("ui/menu.json");
    PackedUi settings = kit.pack("ui/settings.json");

    kit.add(settings);

    assertNotNull(kit.find("play"));
    assertNotNull(kit.findToggle("music-toggle"));

    kit.instance("ui/row.json", "row-a", null);
    assertNotNull(kit.find("row-a/title"));
    assertNull(kit.find("title"));
  }

  @Test
  void prefixRewritesExpandItemIdsAndModalDismissId() {
    FakeEngineServices services = new FakeEngineServices();
    services.files().putInternal("ui/rewrite.json", REWRITE_JSON);
    UiKit kit = services.uiKit();
    PackedUi packed = kit.pack("ui/rewrite.json");

    UiInstance instance = kit.instance(packed, "copy", null);

    assertNotNull(kit.find("copy/host"));
    assertNotNull(kit.find("copy/fill"));
    assertNotNull(kit.find("copy/easy"));
    assertNotNull(kit.find("copy/hard"));
    assertNotNull(kit.find("copy/one"));
    assertNotNull(kit.find("copy/home"));
    assertNotNull(kit.find("copy/close"));
    assertEquals("copy/hard", kit.findDropdown("copy/difficulty").selectedId());
    assertEquals("copy/two", kit.findList("copy/choices").selectedId());
    assertEquals("copy/home", kit.findTabs("copy/pages").selectedId());
    assertSame(kit.find("copy/easy"), instance.find("easy"));
    assertSame(kit.find("copy/close"), instance.find("close"));
    assertNull(kit.find("easy"));
    assertNull(kit.find("close"));
  }

  private static void tapLabel(FakeUiKit kit, Label label) {
    UiBounds labelB = label.bounds();
    FakeInput input = new FakeInput();
    input.tap((int) labelB.centerX(), (int) labelB.centerY());
    UiPointers.poll(input, kit);
    input.beginFrame();
    input.release();
    UiPointers.poll(input, kit);
  }

  private static int countPrefixedTitles(UiKit kit, String id) {
    return kit.find(id) == null ? 0 : 1;
  }
}
