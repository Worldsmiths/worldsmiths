package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.FakeLocalization;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** P8: accessible names on every UiNode. */
class UiKitAccessibleNamesP8Test {

  @Test
  void labelAccessibleNameDefaultsToVisibleText() {
    FakeUiKit kit = new FakeUiKit();
    Label title = kit.label("title", "Worldsmiths");

    assertEquals("Worldsmiths", title.accessibleName());
  }

  @Test
  void accessibleNameOverridePublishesTheAuthorString() {
    FakeUiKit kit = new FakeUiKit();
    Button mute = kit.button("mute", "M");

    mute.accessibleName("Mute");

    assertEquals("Mute", mute.accessibleName());
  }

  @Test
  void emptyOrNullAccessibleNameUsesDerivedDefaultFromVisibleText() {
    FakeUiKit kit = new FakeUiKit();
    Label title = kit.label("title", "Worldsmiths");
    title.accessibleName("Title");
    assertEquals("Title", title.accessibleName());

    title.accessibleName("");
    assertEquals("Worldsmiths", title.accessibleName());

    title.accessibleName("Title");
    title.accessibleName(null);
    assertEquals("Worldsmiths", title.accessibleName());
  }

  @Test
  void buttonAccessibleNameDefaultsToVisibleLabel() {
    FakeUiKit kit = new FakeUiKit();
    Button play = kit.button("play", "Play");

    assertEquals("Play", play.accessibleName());
  }

  @Test
  void checkboxAndRadioAccessibleNamesDefaultToVisibleLabels() {
    FakeUiKit kit = new FakeUiKit();
    CheckBox hints = kit.checkbox("hints", "Hints");
    Radio easy = kit.radio("easy", "Easy");

    assertEquals("Hints", hints.accessibleName());
    assertEquals("Easy", easy.accessibleName());
  }

  @Test
  void dropdownTabsAndTextFieldDefaultNamesFollowVisibleText() {
    FakeUiKit kit = new FakeUiKit();
    Dropdown difficulty = kit.dropdown("difficulty");
    difficulty.item("easy", "Easy").item("hard", "Hard").selected("hard");
    Tabs pages = kit.tabs("pages");
    pages.tab("one", "One").tab("two", "Two").selected("two");
    TextField name = kit.textField("name");
    name.text("Ada");

    assertEquals("Hard", difficulty.accessibleName());
    assertEquals("Two", pages.accessibleName());
    assertEquals("Ada", name.accessibleName());
  }

  @Test
  void accessibleNameKeyRefreshesOnLocaleChange() {
    FakeUiKit kit = new FakeUiKit();
    FakeLocalization loc = locTables();
    Button mute = kit.button("mute", "M");
    mute.accessibleNameKey("a11y.mute");
    kit.refreshLocalized(loc);
    assertEquals("Mute", mute.accessibleName());

    loc.setLocale("es");
    kit.refreshLocalized(loc);
    assertEquals("Silencio", mute.accessibleName());
  }

  @Test
  void literalAccessibleNameSurvivesLocaleRefresh() {
    FakeUiKit kit = new FakeUiKit();
    FakeLocalization loc = locTables();
    Button mute = kit.button("mute", "M");
    mute.accessibleNameKey("a11y.mute");
    kit.refreshLocalized(loc);
    assertEquals("Mute", mute.accessibleName());

    mute.accessibleName("Quiet");
    loc.setLocale("es");
    kit.refreshLocalized(loc);

    assertEquals("Quiet", mute.accessibleName());
  }

  @Test
  void everyNodeCanPublishAnAccessibleNameOverride() {
    FakeUiKit kit = new FakeUiKit();
    Panel hud = kit.panel("hud");
    VBox box = kit.vbox("box");
    Toggle music = kit.toggle("music");
    kit.vbox("host").add(hud).add(box).add(music);

    hud.accessibleName("Heads up");
    box.accessibleName("Menu");
    music.accessibleName("Music");

    assertEquals("Heads up", hud.accessibleName());
    assertEquals("Menu", box.accessibleName());
    assertEquals("Music", music.accessibleName());
  }

  @Test
  void radioGroupKeyBoundAccessibleNameRefreshes() {
    FakeUiKit kit = new FakeUiKit();
    FakeLocalization loc = locTables();
    RadioGroup group = kit.radioGroup("difficulty");
    Radio easy = kit.radio("easy", "Easy");
    easy.accessibleNameKey("a11y.mute");
    group.add(easy);
    kit.refreshLocalized(loc);
    assertEquals("Mute", easy.accessibleName());

    loc.setLocale("es");
    kit.refreshLocalized(loc);
    assertEquals("Silencio", easy.accessibleName());
  }

  private static FakeLocalization locTables() {
    FakeLocalization loc = new FakeEngineServices().localization();
    Map<String, String> en = new HashMap<String, String>();
    en.put("a11y.mute", "Mute");
    Map<String, String> es = new HashMap<String, String>();
    es.put("a11y.mute", "Silencio");
    loc.putTable("en", en);
    loc.putTable("es", es);
    loc.setLocale("en");
    return loc;
  }
}
