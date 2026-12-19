package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.FakeLocalization;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** P8: literal Label / Button / CheckBox / Radio text setters. */
class UiKitMutableTextP8Test {

  @Test
  void literalLabelTextSetterShowsTheNewString() {
    FakeUiKit kit = new FakeUiKit();
    Label title = kit.label("title", "Old");

    title.text("New");

    assertEquals("New", title.text());
  }

  @Test
  void literalLabelWriteSurvivesLocaleRefresh() {
    FakeUiKit kit = new FakeUiKit();
    FakeLocalization loc = locWith("shell.title", "Title", "Titulo");
    Label title = kit.labelKey("title", "shell.title");
    kit.refreshLocalized(loc);
    assertEquals("Title", title.text());

    title.text("Live");
    loc.setLocale("es");
    kit.refreshLocalized(loc);

    assertEquals("Live", title.text(), "literal write must survive refreshLocalized");
  }

  @Test
  void textKeyRebindsSoRefreshResolvesTheNewKey() {
    FakeUiKit kit = new FakeUiKit();
    FakeLocalization loc = locWith("shell.play", "Play", "Jugar");

    Label title = kit.label("title", "Live");
    title.textKey("shell.play");
    kit.refreshLocalized(loc);
    assertEquals("Play", title.text());

    loc.setLocale("es");
    kit.refreshLocalized(loc);
    assertEquals("Jugar", title.text());
  }

  @Test
  void literalButtonLabelSetterShowsTheNewString() {
    FakeUiKit kit = new FakeUiKit();
    Button play = kit.button("play", "Play");

    play.label("Start");

    assertEquals("Start", play.label());
  }

  @Test
  void literalButtonWriteSurvivesLocaleRefresh() {
    FakeUiKit kit = new FakeUiKit();
    FakeLocalization loc = locWith("shell.play", "Play", "Jugar");
    Button play = kit.buttonKey("play", "shell.play");
    kit.refreshLocalized(loc);
    assertEquals("Play", play.label());

    play.label("Go");
    loc.setLocale("es");
    kit.refreshLocalized(loc);

    assertEquals("Go", play.label(), "literal write must survive refreshLocalized");
  }

  @Test
  void buttonLabelKeyRebindsSoRefreshResolvesTheNewKey() {
    FakeUiKit kit = new FakeUiKit();
    FakeLocalization loc = new FakeEngineServices().localization();
    Map<String, String> en = new HashMap<String, String>();
    en.put("shell.play", "Play");
    en.put("shell.settings", "Settings");
    Map<String, String> es = new HashMap<String, String>();
    es.put("shell.play", "Jugar");
    es.put("shell.settings", "Ajustes");
    loc.putTable("en", en);
    loc.putTable("es", es);
    loc.setLocale("en");

    Button play = kit.button("play", "Go");
    play.labelKey("shell.settings");
    kit.refreshLocalized(loc);
    assertEquals("Settings", play.label());

    loc.setLocale("es");
    kit.refreshLocalized(loc);
    assertEquals("Ajustes", play.label());
  }

  @Test
  void literalCheckBoxLabelSetterShowsTheNewString() {
    FakeUiKit kit = new FakeUiKit();
    CheckBox hints = kit.checkbox("hints", "Hints");

    hints.label("Tips");

    assertEquals("Tips", hints.label());
  }

  @Test
  void literalCheckBoxWriteSurvivesLocaleRefresh() {
    FakeUiKit kit = new FakeUiKit();
    FakeLocalization loc = locWith("shell.hints", "Hints", "Pistas");
    CheckBox hints = kit.checkboxKey("hints", "shell.hints");
    kit.refreshLocalized(loc);
    assertEquals("Hints", hints.label());

    hints.label("Tips");
    loc.setLocale("es");
    kit.refreshLocalized(loc);

    assertEquals("Tips", hints.label(), "literal write must survive refreshLocalized");
  }

  @Test
  void checkboxLabelKeyRebindsSoRefreshResolvesTheNewKey() {
    FakeUiKit kit = new FakeUiKit();
    FakeLocalization loc = new FakeEngineServices().localization();
    Map<String, String> en = new HashMap<String, String>();
    en.put("shell.hints", "Hints");
    en.put("shell.music", "Music");
    Map<String, String> es = new HashMap<String, String>();
    es.put("shell.hints", "Pistas");
    es.put("shell.music", "Musica");
    loc.putTable("en", en);
    loc.putTable("es", es);
    loc.setLocale("en");

    CheckBox hints = kit.checkbox("hints", "Tips");
    hints.labelKey("shell.music");
    kit.refreshLocalized(loc);
    assertEquals("Music", hints.label());

    loc.setLocale("es");
    kit.refreshLocalized(loc);
    assertEquals("Musica", hints.label());
  }

  @Test
  void literalRadioLabelSetterShowsTheNewString() {
    FakeUiKit kit = new FakeUiKit();
    Radio easy = kit.radio("easy", "Easy");

    easy.label("Simple");

    assertEquals("Simple", easy.label());
  }

  @Test
  void literalRadioWriteSurvivesLocaleRefresh() {
    FakeUiKit kit = new FakeUiKit();
    FakeLocalization loc = locWith("shell.easy", "Easy", "Facil");
    Radio easy = kit.radioKey("easy", "shell.easy");
    kit.refreshLocalized(loc);
    assertEquals("Easy", easy.label());

    easy.label("Simple");
    loc.setLocale("es");
    kit.refreshLocalized(loc);

    assertEquals("Simple", easy.label(), "literal write must survive refreshLocalized");
  }

  @Test
  void radioLabelKeyRebindsSoRefreshResolvesTheNewKey() {
    FakeUiKit kit = new FakeUiKit();
    FakeLocalization loc = new FakeEngineServices().localization();
    Map<String, String> en = new HashMap<String, String>();
    en.put("shell.easy", "Easy");
    en.put("shell.hard", "Hard");
    Map<String, String> es = new HashMap<String, String>();
    es.put("shell.easy", "Facil");
    es.put("shell.hard", "Dificil");
    loc.putTable("en", en);
    loc.putTable("es", es);
    loc.setLocale("en");

    Radio easy = kit.radio("easy", "Simple");
    easy.labelKey("shell.hard");
    kit.refreshLocalized(loc);
    assertEquals("Hard", easy.label());

    loc.setLocale("es");
    kit.refreshLocalized(loc);
    assertEquals("Dificil", easy.label());
  }

  @Test
  void hiddenLabelStillShowsLiteralTextAfterRefresh() {
    FakeUiKit kit = new FakeUiKit();
    FakeLocalization loc = locWith("shell.title", "Title", "Titulo");
    Label title = kit.labelKey("title", "shell.title");
    kit.refreshLocalized(loc);
    title.visible(false);
    title.text("Live");
    loc.setLocale("es");
    kit.refreshLocalized(loc);

    assertEquals("Live", title.text());
    assertEquals(false, title.visible());
  }

  private static FakeLocalization locWith(String key, String en, String es) {
    FakeLocalization loc = new FakeEngineServices().localization();
    Map<String, String> enTable = new HashMap<String, String>();
    enTable.put(key, en);
    Map<String, String> esTable = new HashMap<String, String>();
    esTable.put(key, es);
    loc.putTable("en", enTable);
    loc.putTable("es", esTable);
    loc.setLocale("en");
    return loc;
  }
}
