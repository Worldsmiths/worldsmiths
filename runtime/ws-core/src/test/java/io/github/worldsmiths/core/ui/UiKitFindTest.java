package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

/** Public UiKit find by id on the live session tree. */
class UiKitFindTest {

  @Test
  void fakeFindReturnsTheLivePlayButtonAndMissesUnknownIds() {
    FakeUiKit kit = new FakeUiKit();
    Button play = kit.button("play", "Play");

    assertSame(play, kit.find("play"));
    assertNull(kit.find("missing"));
  }

  @Test
  void defaultFindReturnsTheLivePlayButtonAndMissesUnknownIds() {
    DefaultUiKit kit = new DefaultUiKit();
    Button play = kit.button("play", "Play");

    assertSame(play, kit.find("play"));
    assertNull(kit.find("missing"));
  }

  @Test
  void findWalksNestedChildrenUnderShellMenu() {
    FakeUiKit kit = new FakeUiKit();
    VBox menu = kit.vbox("shell-menu");
    Button play = kit.button("play", "Play");
    menu.add(play);

    assertSame(play, kit.find("play"));
    assertSame(menu, kit.find("shell-menu"));
  }

  @Test
  void findStillMatchesAHiddenPlayButton() {
    FakeUiKit kit = new FakeUiKit();
    Button play = kit.button("play", "Play");
    play.visible(false);

    assertSame(play, kit.find("play"));
  }

  @Test
  void findButtonHitsPlayAndMissesAToggle() {
    FakeUiKit kit = new FakeUiKit();
    Button play = kit.button("play", "Play");
    kit.toggle("music-toggle");

    assertSame(play, kit.findButton("play"));
    assertNull(kit.findButton("music-toggle"));
  }

  @Test
  void findNullBlankAndMissingReturnNullAndLeaveTheTreeUnchanged() {
    FakeUiKit kit = new FakeUiKit();
    Button play = kit.button("play", "Play");

    assertNull(kit.find(null));
    assertNull(kit.find(""));
    assertNull(kit.find("missing"));
    assertSame(play, kit.find("play"));
  }

  @Test
  void findAfterClearReturnsNull() {
    FakeUiKit kit = new FakeUiKit();
    kit.button("play", "Play");
    kit.clear();

    assertNull(kit.find("play"));
  }

  @Test
  void typedFindersReturnMatchingWidgetTypes() {
    FakeUiKit kit = new FakeUiKit();
    Toggle music = kit.toggle("music-toggle");
    Label title = kit.label("title", "Title");
    Slider volume = kit.slider("volume-slider");
    CheckBox hints = kit.checkbox("hints-checkbox", "Hints");
    Dropdown difficulty = kit.dropdown("difficulty");
    Panel hud = kit.panel("hud-panel");
    VBox menu = kit.vbox("shell-menu");
    HBox chrome = kit.hbox("bottom-chrome");
    Grid grid = kit.grid("settings-grid");
    ModalOverlay modal = kit.modalOverlay("settings-modal");
    Image icon = kit.image("hud-icon", "ui/hud-icon.png");
    ColorRect fill = kit.colorRect("hud-fill");
    ProgressBar progress = kit.progress("load-progress");
    TextField field = kit.textField("name-field");
    RadioGroup group = kit.radioGroup("quality-group");
    Radio radio = kit.radio("quality-high", "High");
    group.add(radio);
    Scroll scroll = kit.scroll("credits-scroll");
    io.github.worldsmiths.core.ui.List list = kit.list("level-list");
    Tabs tabs = kit.tabs("main-tabs");
    Spacer spacer = kit.spacer("gap");

    assertSame(music, kit.findToggle("music-toggle"));
    assertSame(title, kit.findLabel("title"));
    assertSame(volume, kit.findSlider("volume-slider"));
    assertSame(hints, kit.findCheckBox("hints-checkbox"));
    assertSame(difficulty, kit.findDropdown("difficulty"));
    assertSame(hud, kit.findPanel("hud-panel"));
    assertSame(menu, kit.findVBox("shell-menu"));
    assertSame(chrome, kit.findHBox("bottom-chrome"));
    assertSame(grid, kit.findGrid("settings-grid"));
    assertSame(modal, kit.findModal("settings-modal"));
    assertSame(icon, kit.findImage("hud-icon"));
    assertSame(fill, kit.findColorRect("hud-fill"));
    assertSame(progress, kit.findProgress("load-progress"));
    assertSame(field, kit.findTextField("name-field"));
    assertSame(group, kit.findRadioGroup("quality-group"));
    assertSame(radio, kit.findRadio("quality-high"));
    assertSame(scroll, kit.findScroll("credits-scroll"));
    assertSame(list, kit.findList("level-list"));
    assertSame(tabs, kit.findTabs("main-tabs"));
    assertSame(spacer, kit.findSpacer("gap"));
  }

  @Test
  void typedFindersReturnNullOnMissOrWrongType() {
    FakeUiKit kit = new FakeUiKit();
    kit.button("play", "Play");
    kit.toggle("music-toggle");

    assertNull(kit.findToggle("play"));
    assertNull(kit.findButton("missing"));
    assertNull(kit.findLabel("play"));
  }

  @Test
  void dropdownListAndTabItemIdsReturnAsUiNodeAndFindButtonMissesThem() {
    FakeUiKit kit = new FakeUiKit();
    Dropdown difficulty = kit.dropdown("difficulty");
    difficulty.item("easy", "Easy").item("hard", "Hard");
    io.github.worldsmiths.core.ui.List levels = kit.list("level-list");
    levels.item("level-one", "One");
    Tabs tabs = kit.tabs("main-tabs");
    tabs.tab("audio-tab", "Audio");
    Label page = kit.label("audio-page", "Audio");
    tabs.page("audio-tab", page);

    UiNode easy = kit.find("easy");
    assertNotNull(easy);
    assertEquals("easy", easy.id());
    assertNull(kit.findButton("easy"));

    UiNode level = kit.find("level-one");
    assertEquals("level-one", level.id());
    assertNull(kit.findButton("level-one"));

    UiNode tab = kit.find("audio-tab");
    assertEquals("audio-tab", tab.id());
    assertNull(kit.findButton("audio-tab"));
    assertSame(page, kit.find("audio-page"));
  }
}
