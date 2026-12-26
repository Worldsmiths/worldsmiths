package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.DrawMode;
import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.FakeDraw2D;
import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.FakeInput;
import io.github.worldsmiths.core.FakeTextures;
import io.github.worldsmiths.core.FakeUi;
import io.github.worldsmiths.core.Font;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class UiKitTest {

  private static void seedAllText(FakeUiKit kit, String... texts) {
    for (String t : texts) {
      kit.seedMeasureAdvance(t, Math.max(UiSession.MIN_HIT, t.length() * 8f));
    }
  }

  private static Font bindHudFont(DefaultUiKit kit) {
    FakeUi ui = new FakeUi();
    ui.putFont("fonts/hud.fnt");
    Font font = ui.createFont("fonts/hud.fnt");
    kit.bindMeasure(font);
    return font;
  }

  private static void assertOnScreen(UiBounds b, int viewportW, int viewportH) {
    assertTrue(b.x >= 0f && b.y >= 0f, "top-left on screen");
    assertTrue(b.x + b.width <= viewportW + 1f, "width on screen");
    assertTrue(b.y + b.height <= viewportH + 1f, "height on screen");
  }

  private static void assertMinHit(UiBounds b) {
    assertTrue(b.width >= UiSession.MIN_HIT - 0.01f);
    assertTrue(b.height >= UiSession.MIN_HIT - 0.01f);
  }

  private static void assertNoOverlap(UiBounds a, UiBounds b) {
    assertFalse(a.overlaps(b), a + " vs " + b);
  }

  private static final class MenuTree {
    final Button play;
    final Button settings;
    final VBox menu;

    MenuTree(Button play, Button settings, VBox menu) {
      this.play = play;
      this.settings = settings;
      this.menu = menu;
    }
  }

  private static MenuTree buildVBoxMenu(FakeUiKit kit, int w, int h) {
    kit.setTheme(Theme.defaults());
    kit.setViewport(w, h, Insets.ZERO, 1f);
    seedAllText(kit, "Play", "Settings");
    VBox menu = kit.vbox("menu");
    Button play = kit.button("play", "Play");
    Button settings = kit.button("settings", "Settings");
    menu.add(play);
    menu.add(settings);
    kit.focusScope().add(play);
    kit.focusScope().add(settings);
    kit.layout();
    return new MenuTree(play, settings, menu);
  }

  @ParameterizedTest
  @CsvSource({"360,640", "1280,720"})
  void vboxPlaySettingsNonOverlappingMinHitAndHittableCenters(int w, int h) {
    FakeUiKit kit = new FakeUiKit();
    MenuTree tree = buildVBoxMenu(kit, w, h);

    UiBounds playB = tree.play.bounds();
    UiBounds settingsB = tree.settings.bounds();
    assertNotNull(playB);
    assertNotNull(settingsB);
    assertOnScreen(playB, w, h);
    assertOnScreen(settingsB, w, h);
    assertMinHit(playB);
    assertMinHit(settingsB);
    assertNoOverlap(playB, settingsB);

    kit.clearCommands();
    UiHit hitPlay = kit.hit(playB.centerX(), playB.centerY());
    assertEquals("play", hitPlay.id());
    assertTrue(hitPlay.activated());
    assertEquals("play", kit.focusScope().focusedId());

    UiHit hitSettings = kit.hit(settingsB.centerX(), settingsB.centerY());
    assertEquals("settings", hitSettings.id());
    assertTrue(hitSettings.activated());
    assertEquals("settings", kit.focusScope().focusedId());
  }

  @Test
  void twoBareRootButtonsFailClosedNotLastWinsOnly() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Play", "Settings");
    Button play = kit.button("play", "Play");
    Button settings = kit.button("settings", "Settings");

    EngineException thrown = assertThrows(EngineException.class, kit::layout);
    assertTrue(
        thrown.getMessage() != null && thrown.getMessage().toLowerCase().contains("container"),
        "author error should mention container: " + thrown.getMessage());

    // Never silent last-wins: earlier root must not be the only laid-out leaf while the other is
    // null, and layout must not succeed with only the last button placed.
    assertNull(play.bounds());
    assertNull(settings.bounds());
  }

  @Test
  void smallLabelButtonInVBoxExpandsToMinHit() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("Hi", 8f);
    VBox menu = kit.vbox("menu");
    Button tiny = kit.button("tiny", "Hi");
    menu.add(tiny);
    kit.layout();

    assertMinHit(tiny.bounds());
    assertEquals(UiSession.MIN_HIT, tiny.bounds().width, 0.01f);
    assertEquals(UiSession.MIN_HIT, tiny.bounds().height, 0.01f);
  }

  @Test
  void focusScopeAcceptsFocusableAndButtonStillActivates() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Play");
    Button play = kit.button("play", "Play");
    Focusable focusable = play;
    FocusScope focus = kit.focusScope();
    focus.add(focusable);
    kit.layout();
    kit.clearCommands();

    assertEquals("play", focus.focusedId());
    UiHit hit = focus.activateFocused();
    assertEquals("play", hit.id());
    assertTrue(hit.activated());
    assertTrue(containsActivate(kit.commands(), "play"));
  }

  @Test
  void nestedVBoxHBoxLabelButtonNonOverlappingMinHit() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Mute", "Toggle");
    VBox list = kit.vbox("settings-list");
    HBox row = kit.hbox("mute-row");
    Label muteLabel = kit.label("mute-label", "Mute");
    Button toggle = kit.button("mute-toggle", "Toggle");
    row.add(muteLabel);
    row.add(toggle);
    list.add(row);
    kit.focusScope().add(toggle);
    kit.layout();

    UiBounds labelB = muteLabel.bounds();
    UiBounds buttonB = toggle.bounds();
    assertNotNull(labelB);
    assertNotNull(buttonB);
    assertMinHit(labelB);
    assertMinHit(buttonB);
    assertNoOverlap(labelB, buttonB);
    assertOnScreen(labelB, 400, 600);
    assertOnScreen(buttonB, 400, 600);

    kit.clearCommands();
    UiHit hit = kit.hit(buttonB.centerX(), buttonB.centerY());
    assertEquals("mute-toggle", hit.id());
    assertTrue(hit.activated());
  }

  @Test
  void nestedSettingsRowLabelToggleCreateLayoutNonOverlapMinHit() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Mute");
    VBox list = kit.vbox("settings-list");
    HBox row = kit.hbox("mute-row");
    Label muteLabel = kit.label("mute-label", "Mute");
    Toggle mute = kit.toggle("mute");
    row.add(muteLabel);
    row.add(mute);
    list.add(row);
    kit.focusScope().add(mute);
    kit.layout();

    UiBounds labelB = muteLabel.bounds();
    UiBounds toggleB = mute.bounds();
    assertNotNull(labelB);
    assertNotNull(toggleB);
    assertMinHit(labelB);
    assertMinHit(toggleB);
    assertNoOverlap(labelB, toggleB);
    assertOnScreen(labelB, 400, 600);
    assertOnScreen(toggleB, 400, 600);

    assertTrue(containsCreate(kit.commands(), "mute", UiLeafType.TOGGLE));
    assertTrue(containsLayout(kit.commands(), "mute"));
  }

  @Test
  void toggleActivateFlipsCheckedAndRecordsValue() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    Toggle mute = kit.toggle("mute").checked(false);
    kit.focusScope().add(mute);
    kit.layout();
    kit.clearCommands();

    UiHit hit = kit.focusScope().activateFocused();

    assertTrue(hit.activated());
    assertTrue(mute.checked());
    assertTrue(containsActivate(kit.commands(), "mute"));
    assertTrue(containsValue(kit.commands(), "mute", 1f));
  }

  @Test
  void toggleEdgedHitFlipsCheckedAndRecordsValue() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    Toggle mute = kit.toggle("mute").checked(false);
    kit.focusScope().add(mute);
    kit.layout();
    kit.clearCommands();

    UiHit hit = kit.hit(mute.bounds().centerX(), mute.bounds().centerY());

    assertEquals("mute", hit.id());
    assertTrue(hit.activated());
    assertTrue(mute.checked());
    assertTrue(containsActivate(kit.commands(), "mute"));
    assertTrue(containsValue(kit.commands(), "mute", 1f));
  }

  @Test
  void pointerReleaseOnLabelFlipsToggleAndLeavesLabelOutOfFocusRing() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Play", "Music");
    VBox settings = kit.vbox("settings");
    Button play = kit.button("play", "Play");
    HBox row = kit.hbox("music-row");
    Label musicLabel = kit.label("music-lbl", "Music");
    Toggle music = kit.toggle("music").checked(false);
    music.labelledBy(musicLabel);
    row.add(musicLabel);
    row.add(music);
    settings.add(play);
    settings.add(row);
    FocusScope focus = kit.focusScope();
    focus.add(play);
    focus.add(music);
    kit.layout();
    kit.clearCommands();

    assertFalse(musicLabel instanceof Focusable);
    assertEquals("play", focus.focusedId());

    UiBounds labelB = musicLabel.bounds();
    FakeInput input = new FakeInput();
    input.tap((int) labelB.centerX(), (int) labelB.centerY());
    UiHit pressed = UiPointers.poll(input, kit);
    assertFalse(pressed.activated());
    assertFalse(music.checked());

    input.beginFrame();
    input.release();
    UiHit released = UiPointers.poll(input, kit);

    assertEquals("music", released.id());
    assertTrue(released.activated());
    assertTrue(music.checked());
    assertTrue(containsActivate(kit.commands(), "music"));
    assertTrue(containsValue(kit.commands(), "music", 1f));
    assertEquals("music", focus.focusedId());
    focus.focusNext();
    assertEquals("play", focus.focusedId());
    focus.focusNext();
    assertEquals("music", focus.focusedId());
  }

  @Test
  void labelHitAfterClearWithoutRelinkDoesNotFlipToggle() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Music");
    HBox row = kit.hbox("music-row");
    Label musicLabel = kit.label("music-lbl", "Music");
    Toggle music = kit.toggle("music").checked(false);
    music.labelledBy(musicLabel);
    row.add(musicLabel);
    row.add(music);
    kit.layout();

    kit.clear();
    HBox rebuilt = kit.hbox("music-row-2");
    Label rebuiltLabel = kit.label("music-lbl", "Music");
    Toggle rebuiltMusic = kit.toggle("music").checked(false);
    rebuilt.add(rebuiltLabel);
    rebuilt.add(rebuiltMusic);
    kit.layout();
    kit.clearCommands();

    UiBounds labelB = rebuiltLabel.bounds();
    FakeInput input = new FakeInput();
    input.tap((int) labelB.centerX(), (int) labelB.centerY());
    UiPointers.poll(input, kit);
    input.beginFrame();
    input.release();
    UiHit released = UiPointers.poll(input, kit);

    assertFalse(rebuiltMusic.checked());
    assertFalse(released.activated());
    assertFalse(containsActivate(kit.commands(), "music"));
    assertFalse(containsKind(kit.commands(), FakeUiKit.Command.Kind.VALUE));
  }

  @Test
  void labelledByRejectsLabelFromAnotherKit() {
    FakeUiKit kitA = new FakeUiKit();
    FakeUiKit kitB = new FakeUiKit();
    Toggle music = kitA.toggle("music");
    Label foreign = kitB.label("music-lbl", "Music");

    assertThrows(EngineException.class, () -> music.labelledBy(foreign));
  }

  @Test
  void pointerReleaseOnLabelFocusesSliderWithoutChangingValue() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Play", "Volume");
    VBox settings = kit.vbox("settings");
    Button play = kit.button("play", "Play");
    HBox row = kit.hbox("volume-row");
    Label volumeLabel = kit.label("volume-lbl", "Volume");
    Slider volume = kit.slider("volume").min(0f).max(1f).step(0.1f).value(0.5f);
    volume.labelledBy(volumeLabel);
    row.add(volumeLabel);
    row.add(volume);
    settings.add(play);
    settings.add(row);
    FocusScope focus = kit.focusScope();
    focus.add(play);
    focus.add(volume);
    kit.layout();
    kit.clearCommands();

    assertFalse(volumeLabel instanceof Focusable);
    assertEquals("play", focus.focusedId());
    assertEquals(0.5f, volume.value(), 0.0001f);

    UiBounds labelB = volumeLabel.bounds();
    FakeInput input = new FakeInput();
    input.tap((int) labelB.centerX(), (int) labelB.centerY());
    UiHit pressed = UiPointers.poll(input, kit);
    assertFalse(pressed.activated());
    assertEquals(0.5f, volume.value(), 0.0001f);

    input.beginFrame();
    input.release();
    UiHit released = UiPointers.poll(input, kit);

    assertEquals("volume", released.id());
    assertFalse(released.activated());
    assertEquals(0.5f, volume.value(), 0.0001f);
    assertEquals("volume", focus.focusedId());
    assertTrue(containsKind(kit.commands(), FakeUiKit.Command.Kind.FOCUS));
    assertTrue(containsFocus(kit.commands(), "volume"));
    assertFalse(containsActivate(kit.commands(), "volume"));
    assertFalse(containsKind(kit.commands(), FakeUiKit.Command.Kind.VALUE));
  }

  @Test
  void labelHitAfterClearWithoutRelinkDoesNotFocusSlider() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Play", "Volume");
    Button play = kit.button("play", "Play");
    HBox row = kit.hbox("volume-row");
    Label volumeLabel = kit.label("volume-lbl", "Volume");
    Slider volume = kit.slider("volume").min(0f).max(1f).step(0.1f).value(0.5f);
    volume.labelledBy(volumeLabel);
    row.add(volumeLabel);
    row.add(volume);
    FocusScope focus = kit.focusScope();
    focus.add(play);
    focus.add(volume);
    kit.layout();

    kit.clear();
    Button play2 = kit.button("play", "Play");
    HBox rebuilt = kit.hbox("volume-row-2");
    Label rebuiltLabel = kit.label("volume-lbl", "Volume");
    Slider rebuiltVolume = kit.slider("volume").min(0f).max(1f).step(0.1f).value(0.5f);
    rebuilt.add(rebuiltLabel);
    rebuilt.add(rebuiltVolume);
    FocusScope focus2 = kit.focusScope();
    focus2.add(play2);
    focus2.add(rebuiltVolume);
    kit.layout();
    kit.clearCommands();

    assertEquals("play", focus2.focusedId());
    UiBounds labelB = rebuiltLabel.bounds();
    FakeInput input = new FakeInput();
    input.tap((int) labelB.centerX(), (int) labelB.centerY());
    UiPointers.poll(input, kit);
    input.beginFrame();
    input.release();
    UiHit released = UiPointers.poll(input, kit);

    assertEquals(0.5f, rebuiltVolume.value(), 0.0001f);
    assertFalse(released.activated());
    assertEquals("play", focus2.focusedId());
    assertFalse(containsFocus(kit.commands(), "volume"));
    assertFalse(containsActivate(kit.commands(), "volume"));
    assertFalse(containsKind(kit.commands(), FakeUiKit.Command.Kind.VALUE));
  }

  @Test
  void stockUiKitHasNoTraySlotOrSwatch() {
    assertThrows(
        ClassNotFoundException.class, () -> Class.forName("io.github.worldsmiths.core.ui.TraySlot"));
    assertThrows(
        ClassNotFoundException.class, () -> Class.forName("io.github.worldsmiths.core.ui.Swatch"));
    for (FakeUiKit.Command.Kind kind : FakeUiKit.Command.Kind.values()) {
      assertFalse(kind.name().contains("TRAY"), kind.name());
      assertFalse(kind.name().contains("SWATCH"), kind.name());
    }
    for (UiLeafType type : UiLeafType.values()) {
      assertFalse(type.name().contains("TRAY"), type.name());
      assertFalse(type.name().contains("SWATCH"), type.name());
    }
  }

  @Test
  void disabledToggleSkipsActivateAndValue() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    Toggle mute = kit.toggle("mute").checked(false).enabled(false);
    kit.focusScope().add(mute);
    kit.layout();
    kit.clearCommands();

    UiHit focused = kit.focusScope().activateFocused();
    assertEquals("mute", focused.id());
    assertFalse(focused.activated());
    assertFalse(mute.checked());
    assertFalse(containsKind(kit.commands(), FakeUiKit.Command.Kind.ACTIVATE));
    assertFalse(containsKind(kit.commands(), FakeUiKit.Command.Kind.VALUE));

    UiHit hit = kit.hit(mute.bounds().centerX(), mute.bounds().centerY());
    assertEquals("mute", hit.id());
    assertFalse(hit.activated());
    assertFalse(mute.checked());
    assertFalse(containsKind(kit.commands(), FakeUiKit.Command.Kind.ACTIVATE));
    assertFalse(containsKind(kit.commands(), FakeUiKit.Command.Kind.VALUE));
  }

  @Test
  void nestedSettingsRowLabelSliderCreateLayoutFocusableMinHit() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Volume");
    VBox list = kit.vbox("settings-list");
    HBox row = kit.hbox("vol-row");
    Label volLabel = kit.label("vol-label", "Volume");
    Slider vol = kit.slider("volume").min(0f).max(1f).step(0.05f).value(0.5f);
    row.add(volLabel);
    row.add(vol);
    list.add(row);
    kit.focusScope().add(vol);
    kit.layout();

    UiBounds labelB = volLabel.bounds();
    UiBounds sliderB = vol.bounds();
    assertNotNull(labelB);
    assertNotNull(sliderB);
    assertMinHit(labelB);
    assertMinHit(sliderB);
    assertTrue(sliderB.height >= UiSession.MIN_HIT - 0.01f);
    assertNoOverlap(labelB, sliderB);
    assertEquals("volume", kit.focusScope().focusedId());
    assertTrue(containsCreate(kit.commands(), "volume", UiLeafType.SLIDER));
    assertTrue(containsLayout(kit.commands(), "volume"));
  }

  @Test
  void sliderRejectsMinGreaterThanMax() {
    FakeUiKit kit = new FakeUiKit();
    assertThrows(EngineException.class, () -> kit.slider("bad").min(1f).max(0f));
  }

  @Test
  void sliderRejectsNaNBound() {
    FakeUiKit kit = new FakeUiKit();
    assertThrows(EngineException.class, () -> kit.slider("bad").min(Float.NaN));
  }

  @Test
  void progressBarCreateLayoutDrawProgressAndValueGetter() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    ProgressBar load = kit.progress("shell-load").min(0f).max(1f);
    assertTrue(containsCreate(kit.commands(), "shell-load", UiLeafType.PROGRESS));

    kit.clearCommands();
    load.value(0.4f);
    assertFalse(
        containsKind(kit.commands(), FakeUiKit.Command.Kind.VALUE),
        "ProgressBar value setter must not record VALUE (DRAW + getters only)");

    kit.layout();

    assertEquals(0.4f, load.value(), 0.0001f);
    assertNotNull(load.bounds());
    assertTrue(containsLayout(kit.commands(), "shell-load"));

    kit.clearCommands();
    FakeDraw2D draw2d = new FakeDraw2D();
    FakeUi ui = new FakeUi();
    ui.putFont("fonts/hud.fnt");
    Font font = ui.createFont("fonts/hud.fnt");
    kit.draw(draw2d, font);

    assertTrue(containsKind(kit.commands(), FakeUiKit.Command.Kind.DRAW_PROGRESS));
    assertFalse(containsKind(kit.commands(), FakeUiKit.Command.Kind.VALUE));
  }

  @Test
  void progressBarRejectsMinGreaterThanMax() {
    FakeUiKit kit = new FakeUiKit();
    assertThrows(EngineException.class, () -> kit.progress("bad").min(1f).max(0f));
  }

  @Test
  void progressBarRejectsNonFiniteBound() {
    FakeUiKit kit = new FakeUiKit();
    assertThrows(EngineException.class, () -> kit.progress("bad").min(Float.NaN));
    assertThrows(EngineException.class, () -> kit.progress("bad-inf").max(Float.POSITIVE_INFINITY));
  }

  @Test
  void progressBarNotFocusableButtonStillFocuses() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Play");
    ProgressBar load = kit.progress("shell-load").min(0f).max(1f).value(0.4f);
    Button play = kit.button("play", "Play");
    assertFalse(load instanceof Focusable, "ProgressBar must not implement Focusable");

    FocusScope focus = kit.focusScope();
    focus.add(play);
    kit.layout();

    assertEquals("play", focus.focusedId());
    kit.clearCommands();
    UiHit hit = focus.activateFocused();
    assertEquals("play", hit.id());
    assertTrue(hit.activated());
    assertTrue(containsActivate(kit.commands(), "play"));
  }

  @Test
  void labeledCheckBoxCreateLayoutFocusableMinHit() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Music");
    CheckBox music = kit.checkbox("shell-music", "Music");
    kit.focusScope().add(music);
    kit.layout();

    assertEquals("Music", music.label());
    assertTrue(music instanceof Focusable);
    assertEquals("shell-music", kit.focusScope().focusedId());
    assertNotNull(music.bounds());
    assertMinHit(music.bounds());
    assertTrue(containsCreate(kit.commands(), "shell-music", UiLeafType.CHECKBOX));
    assertTrue(containsLayout(kit.commands(), "shell-music"));
  }

  @Test
  void checkBoxActivateFlipsCheckedAndRecordsValue() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Music");
    CheckBox music = kit.checkbox("shell-music", "Music").checked(false);
    kit.focusScope().add(music);
    kit.layout();
    kit.clearCommands();

    UiHit hit = kit.focusScope().activateFocused();

    assertTrue(hit.activated());
    assertTrue(music.checked());
    assertTrue(containsActivate(kit.commands(), "shell-music"));
    assertTrue(containsValue(kit.commands(), "shell-music", 1f));
  }

  @Test
  void checkBoxPointerHitFlipsCheckedAndRecordsValue() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Music");
    CheckBox music = kit.checkbox("shell-music", "Music").checked(false);
    kit.focusScope().add(music);
    kit.layout();
    kit.clearCommands();

    UiHit hit = kit.hit(music.bounds().centerX(), music.bounds().centerY());

    assertEquals("shell-music", hit.id());
    assertTrue(hit.activated());
    assertTrue(music.checked());
    assertTrue(containsActivate(kit.commands(), "shell-music"));
    assertTrue(containsValue(kit.commands(), "shell-music", 1f));
  }

  @Test
  void disabledCheckBoxSkipsActivateAndValue() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Music");
    CheckBox music = kit.checkbox("shell-music", "Music").checked(false).enabled(false);
    kit.focusScope().add(music);
    kit.layout();
    kit.clearCommands();

    UiHit focused = kit.focusScope().activateFocused();
    assertEquals("shell-music", focused.id());
    assertFalse(focused.activated());
    assertFalse(music.checked());
    assertFalse(containsKind(kit.commands(), FakeUiKit.Command.Kind.ACTIVATE));
    assertFalse(containsKind(kit.commands(), FakeUiKit.Command.Kind.VALUE));

    UiHit hit = kit.hit(music.bounds().centerX(), music.bounds().centerY());
    assertEquals("shell-music", hit.id());
    assertFalse(hit.activated());
    assertFalse(music.checked());
    assertFalse(containsKind(kit.commands(), FakeUiKit.Command.Kind.ACTIVATE));
    assertFalse(containsKind(kit.commands(), FakeUiKit.Command.Kind.VALUE));
  }

  @Test
  void checkBoxIsSeparateLeafFromToggle() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Music");
    CheckBox music = kit.checkbox("shell-music", "Music");
    Toggle mute = kit.toggle("mute");
    assertFalse(music instanceof Toggle);
    assertFalse(mute instanceof CheckBox);
    assertTrue(containsCreate(kit.commands(), "shell-music", UiLeafType.CHECKBOX));
    assertTrue(containsCreate(kit.commands(), "mute", UiLeafType.TOGGLE));
  }

  @Test
  void radioGroupCreateSelectedIdAndFocusableMinHit() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Novice", "Tactician");
    RadioGroup tier = kit.radioGroup("shell-tier");
    Radio novice = kit.radio("tier-novice", "Novice");
    Radio tact = kit.radio("tier-tact", "Tactician");
    tier.add(novice);
    tier.add(tact);
    tier.selected("tier-novice");
    kit.focusScope().add(novice);
    kit.focusScope().add(tact);
    kit.layout();

    assertEquals("tier-novice", tier.selectedId());
    assertTrue(novice.selected());
    assertFalse(tact.selected());
    assertTrue(novice instanceof Focusable);
    assertTrue(tact instanceof Focusable);
    assertNotNull(novice.bounds());
    assertNotNull(tact.bounds());
    assertMinHit(novice.bounds());
    assertMinHit(tact.bounds());
    assertTrue(containsCreate(kit.commands(), "shell-tier", UiLeafType.RADIO_GROUP));
    assertTrue(containsCreate(kit.commands(), "tier-novice", UiLeafType.RADIO));
    assertTrue(containsCreate(kit.commands(), "tier-tact", UiLeafType.RADIO));
    assertTrue(containsLayout(kit.commands(), "tier-novice"));
    assertTrue(containsLayout(kit.commands(), "tier-tact"));
  }

  @Test
  void radioDrawRecordsDrawRadioAndFilledDiskChrome() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Easy", "Hard");
    RadioGroup tier = kit.radioGroup("shell-tier");
    Radio easy = kit.radio("tier-easy", "Easy");
    Radio hard = kit.radio("tier-hard", "Hard");
    tier.add(easy);
    tier.add(hard);
    tier.selected("tier-easy");
    kit.layout();
    kit.clearCommands();

    FakeDraw2D draw2d = new FakeDraw2D();
    FakeUi ui = new FakeUi();
    ui.putFont("fonts/hud.fnt");
    Font font = ui.createFont("fonts/hud.fnt");
    kit.draw(draw2d, font);

    assertTrue(containsKind(kit.commands(), FakeUiKit.Command.Kind.DRAW_RADIO));
    // Half-radius roundedPanel used to emit zero-area rects; chrome must paint filled area.
    int positiveFilledRects = 0;
    DrawMode mode = null;
    for (FakeDraw2D.Command cmd : draw2d.commands()) {
      if (cmd.kind == FakeDraw2D.Command.Kind.BEGIN) {
        mode = cmd.mode;
      } else if (cmd.kind == FakeDraw2D.Command.Kind.END) {
        mode = null;
      } else if (cmd.kind == FakeDraw2D.Command.Kind.RECT
          && mode == DrawMode.FILLED
          && cmd.x2 > 0.5f
          && cmd.y2 > 0.5f) {
        positiveFilledRects++;
      }
    }
    assertTrue(
        positiveFilledRects > 0,
        "radio outer disk / selected dot must emit filled rect geometry with positive area");
  }

  @Test
  void activatingRadioClearsSiblingAndRecordsValuePerLeaf() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Novice", "Tactician");
    RadioGroup tier = kit.radioGroup("shell-tier");
    Radio novice = kit.radio("tier-novice", "Novice");
    Radio tact = kit.radio("tier-tact", "Tactician");
    tier.add(novice);
    tier.add(tact);
    tier.selected("tier-novice");
    kit.focusScope().add(novice);
    kit.focusScope().add(tact);
    kit.layout();
    kit.focusScope().focusNext();
    assertEquals("tier-tact", kit.focusScope().focusedId());
    kit.clearCommands();

    UiHit hit = kit.focusScope().activateFocused();

    assertTrue(hit.activated());
    assertEquals("tier-tact", tier.selectedId());
    assertFalse(novice.selected());
    assertTrue(tact.selected());
    assertTrue(containsActivate(kit.commands(), "tier-tact"));
    assertTrue(containsValue(kit.commands(), "tier-novice", 0f));
    assertTrue(containsValue(kit.commands(), "tier-tact", 1f));
  }

  @Test
  void orphanRadioFailsClosedOnAddOrLayout() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Novice");
    Radio orphan = kit.radio("tier-novice", "Novice");
    VBox menu = kit.vbox("menu");
    assertThrows(EngineException.class, () -> menu.add(orphan));
    assertThrows(EngineException.class, kit::layout);
  }

  @Test
  void clearingOnlySelectedRadioIsRefused() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Novice", "Tactician");
    RadioGroup tier = kit.radioGroup("shell-tier");
    Radio novice = kit.radio("tier-novice", "Novice");
    Radio tact = kit.radio("tier-tact", "Tactician");
    tier.add(novice);
    tier.add(tact);
    tier.selected("tier-novice");
    kit.focusScope().add(novice);
    kit.layout();

    tier.selected(null);
    tier.selected("");
    kit.focusScope().activateFocused();

    assertEquals("tier-novice", tier.selectedId());
    assertTrue(novice.selected());
    assertFalse(tact.selected());
  }

  @Test
  void uiPointersDragSeeksSliderValueWithinRange() {
    FakeEngineServices services = new FakeEngineServices();
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    Slider vol = kit.slider("volume").min(0f).max(1f).step(0.25f).value(0f);
    kit.focusScope().add(vol);
    kit.layout();
    kit.clearCommands();

    UiBounds b = vol.bounds();
    services.input().setPointer((int) (b.x + b.width - 1f), (int) b.centerY());
    services.input().setTouched(true);
    UiPointers.poll(services.input(), kit);
    assertEquals(1f, vol.value(), 0.0001f);
    assertTrue(containsValue(kit.commands(), "volume", 1f));

    services.input().setTouched(false);
    UiPointers.poll(services.input(), kit);
  }

  private static boolean containsCreate(
      List<FakeUiKit.Command> commands, String id, UiLeafType type) {
    for (FakeUiKit.Command cmd : commands) {
      if (cmd.kind == FakeUiKit.Command.Kind.CREATE
          && id.equals(cmd.id)
          && cmd.leafType == type) {
        return true;
      }
    }
    return false;
  }

  private static boolean containsLayout(List<FakeUiKit.Command> commands, String id) {
    for (FakeUiKit.Command cmd : commands) {
      if (cmd.kind == FakeUiKit.Command.Kind.LAYOUT && id.equals(cmd.id)) {
        return true;
      }
    }
    return false;
  }

  private static boolean containsValue(List<FakeUiKit.Command> commands, String id, float value) {
    for (FakeUiKit.Command cmd : commands) {
      if (cmd.kind == FakeUiKit.Command.Kind.VALUE
          && id.equals(cmd.id)
          && Math.abs(cmd.value - value) < 0.0001f) {
        return true;
      }
    }
    return false;
  }

  @Test
  void modalOpenBlocksHitThroughToUnderlyingPlay() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "spacer", "Play", "Settings", "OK");
    VBox menu = kit.vbox("menu");
    // Push Play into the centered modal band so the hit point is under the shell.
    // Labels no longer floor to MIN_HIT, so more spacers are needed than the old 4×48 stack.
    for (int i = 0; i < 14; i++) {
      menu.add(kit.label("sp-" + i, "spacer"));
    }
    Button play = kit.button("play", "Play");
    Button settings = kit.button("settings", "Settings");
    menu.add(play);
    menu.add(settings);
    kit.focusScope().add(play);
    ModalOverlay modal = kit.modalOverlay("settings-modal");
    modal.dismiss("dismiss", "OK");
    kit.layout();

    UiBounds modalB = modal.bounds();
    UiBounds playB = play.bounds();
    assertNotNull(modalB);
    assertNotNull(playB);
    assertTrue(
        modalB.contains(playB.centerX(), playB.centerY()),
        "test requires Play center under modal shell for hit-stack proof");

    kit.clearCommands();
    UiHit hit = kit.hit(playB.centerX(), playB.centerY());
    assertFalse(hit.activated() && "play".equals(hit.id()), "Play must not activate through modal");
    assertEquals("settings-modal", hit.id());
    assertFalse(hit.activated());
  }

  @Test
  void focusUpDownFollowVBoxChildOrder() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "A", "B", "C");
    VBox menu = kit.vbox("menu");
    Button a = kit.button("a", "A");
    Button b = kit.button("b", "B");
    Button c = kit.button("c", "C");
    // Child order A, B, C — focus ring add order deliberately different (C, A, B)
    menu.add(a);
    menu.add(b);
    menu.add(c);
    FocusScope focus = kit.focusScope();
    focus.add(c);
    focus.add(a);
    focus.add(b);
    kit.layout();

    // Start on B (container middle)
    focus.focusNext(); // C ? A
    focus.focusNext(); // A ? B
    assertEquals("b", focus.focusedId());

    focus.focusDown();
    assertEquals("c", focus.focusedId());
    focus.focusUp();
    assertEquals("b", focus.focusedId());
    focus.focusUp();
    assertEquals("a", focus.focusedId());
  }

  @Test
  void focusUpDownFallbackAddOrderWhenNotInContainer() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Solo");
    // Single orphan root is allowed; ring still needs =2 for navigation — use VBox-less path by
    // placing two buttons via HBox so they are not in a VBox (up/down fall back to add-order).
    HBox row = kit.hbox("row");
    Button a = kit.button("a", "Solo");
    Button b = kit.button("b", "Solo");
    row.add(a);
    row.add(b);
    FocusScope focus = kit.focusScope();
    focus.add(a);
    focus.add(b);
    kit.layout();

    assertEquals("a", focus.focusedId());
    focus.focusDown();
    assertEquals("b", focus.focusedId());
    focus.focusUp();
    assertEquals("a", focus.focusedId());
  }

  @ParameterizedTest
  @CsvSource({"360,640", "1280,720"})
  void layoutHitMatrixVBoxAndModal(int w, int h) {
    FakeUiKit kit = new FakeUiKit();
    kit.setTheme(Theme.defaults());
    kit.setViewport(w, h, Insets.ZERO, 1f);
    seedAllText(kit, "Play", "Settings", "OK");
    VBox menu = kit.vbox("menu");
    Button play = kit.button("play", "Play");
    Button settings = kit.button("settings", "Settings");
    menu.add(play);
    menu.add(settings);
    ModalOverlay modal = kit.modalOverlay("modal");
    Button dismiss = modal.dismiss("dismiss", "OK");
    kit.focusScope().add(play);
    kit.layout();

    UiBounds playB = play.bounds();
    UiBounds settingsB = settings.bounds();
    UiBounds dismissB = dismiss.bounds();
    UiBounds modalB = modal.bounds();
    assertOnScreen(playB, w, h);
    assertOnScreen(settingsB, w, h);
    assertOnScreen(dismissB, w, h);
    assertOnScreen(modalB, w, h);
    assertMinHit(playB);
    assertMinHit(settingsB);
    assertMinHit(dismissB);
    assertNoOverlap(playB, settingsB);

    kit.clearCommands();
    assertEquals("modal", kit.hit(playB.centerX(), playB.centerY()).id());
    assertEquals("dismiss", kit.hit(dismissB.centerX(), dismissB.centerY()).id());
    assertTrue(containsKind(kit.commands(), FakeUiKit.Command.Kind.HIT));
  }

  @Test
  void unseededMeasureFailsClosedOnLayout() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.label("lbl", "missing-seed");
    assertThrows(EngineException.class, kit::layout);
  }

  @Test
  void drawThrowsWhenDraw2dOrFontNull() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Go");
    kit.button("go", "Go");
    kit.layout();

    FakeDraw2D draw2d = new FakeDraw2D();
    FakeUi ui = new FakeUi();
    ui.putFont("fonts/hud.fnt");
    Font font = ui.createFont("fonts/hud.fnt");

    assertThrows(NullPointerException.class, () -> kit.draw(null, font));
    assertThrows(NullPointerException.class, () -> kit.draw(draw2d, null));
  }

  @Test
  void drawFlipsYOnceForDraw2DRects() {
    DefaultUiKit kit = new DefaultUiKit();
    int h = 640;
    kit.setViewport(360, h, Insets.ZERO, 1f);
    Font font = bindHudFont(kit);
    Button go = kit.button("go", "Go");
    kit.layout();
    UiBounds b = go.bounds();

    FakeDraw2D draw2d = new FakeDraw2D();

    kit.draw(draw2d, font);

    float expectedY = h - b.y - b.height;
    boolean sawRect = false;
    DrawMode currentMode = null;
    for (io.github.worldsmiths.core.FakeDraw2D.Command cmd : draw2d.commands()) {
      if (cmd.kind == io.github.worldsmiths.core.FakeDraw2D.Command.Kind.BEGIN) {
        currentMode = cmd.mode;
      } else if (cmd.kind == io.github.worldsmiths.core.FakeDraw2D.Command.Kind.END) {
        currentMode = null;
      } else if (cmd.kind == io.github.worldsmiths.core.FakeDraw2D.Command.Kind.RECT
          && currentMode == DrawMode.FILLED) {
        if (Math.abs(cmd.y1 - expectedY) < 2f) {
          sawRect = true;
        }
      }
    }
    assertTrue(sawRect, "filled rect at Y-flipped coordinate");
  }

  @Test
  void focusNextPrevAndActivateRecordsKinds() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(800, 600, Insets.ZERO, 1f);
    seedAllText(kit, "A", "B");
    VBox menu = kit.vbox("menu");
    Button a = kit.button("a", "A");
    Button b = kit.button("b", "B");
    menu.add(a);
    menu.add(b);
    kit.focusScope().add(a);
    kit.focusScope().add(b);
    kit.layout();

    kit.clearCommands();
    kit.focusScope().focusNext();
    kit.focusScope().activateFocused();
    kit.focusScope().focusPrev();
    kit.focusScope().activateFocused();

    assertTrue(containsKind(kit.commands(), FakeUiKit.Command.Kind.FOCUS), "FOCUS recorded");
    assertTrue(containsKind(kit.commands(), FakeUiKit.Command.Kind.ACTIVATE), "ACTIVATE recorded");
  }

  @Test
  void activateFocusedReturnsUiHitAndRecordsActivate() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Play");
    Button play = kit.button("play", "Play");
    kit.focusScope().add(play);
    kit.layout();
    kit.clearCommands();

    UiHit hit = kit.focusScope().activateFocused();

    assertEquals("play", hit.id());
    assertTrue(hit.activated());
    assertTrue(containsActivate(kit.commands(), "play"));
  }

  @Test
  void disabledButtonDoesNotRecordActivate() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Off");
    Button off = kit.button("off", "Off").enabled(false);
    kit.focusScope().add(off);
    kit.layout();
    kit.clearCommands();

    UiHit focused = kit.focusScope().activateFocused();
    assertEquals("off", focused.id());
    assertFalse(focused.activated());
    assertFalse(containsKind(kit.commands(), FakeUiKit.Command.Kind.ACTIVATE));

    UiHit hit = kit.hit(off.bounds().centerX(), off.bounds().centerY());
    assertEquals("off", hit.id());
    assertFalse(hit.activated());
  }

  @Test
  void focusNextAndPrevNeverRestOnDisabledToggle() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Play", "Quit");
    VBox menu = kit.vbox("menu");
    Button play = kit.button("play", "Play");
    Toggle music = kit.toggle("music").enabled(false);
    Button quit = kit.button("quit", "Quit");
    menu.add(play);
    menu.add(music);
    menu.add(quit);
    FocusScope focus = kit.focusScope();
    focus.add(play);
    focus.add(music);
    focus.add(quit);
    kit.layout();

    assertEquals("play", focus.focusedId());
    focus.focusNext();
    assertEquals("quit", focus.focusedId());
    assertTrue(quit.enabled());
    focus.focusNext();
    assertEquals("play", focus.focusedId());
    focus.focusPrev();
    assertEquals("quit", focus.focusedId());
    focus.focusPrev();
    assertEquals("play", focus.focusedId());
  }

  @Test
  void spatialNavSkipsDisabledSiblings() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Play", "Quit", "Left", "Right", "OK");
    VBox menu = kit.vbox("menu");
    Button play = kit.button("play", "Play");
    Toggle music = kit.toggle("music").enabled(false);
    Button quit = kit.button("quit", "Quit");
    menu.add(play);
    menu.add(music);
    menu.add(quit);
    FocusScope focus = kit.focusScope();
    focus.add(play);
    focus.add(music);
    focus.add(quit);
    kit.layout();

    focus.focusDown();
    assertEquals("quit", focus.focusedId());
    focus.focusUp();
    assertEquals("play", focus.focusedId());

    kit.clear();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    HBox row = kit.hbox("row");
    Button left = kit.button("left", "Left");
    Button mid = kit.button("mid", "Right").enabled(false);
    Button right = kit.button("right", "OK");
    row.add(left);
    row.add(mid);
    row.add(right);
    focus = kit.focusScope();
    focus.add(left);
    focus.add(mid);
    focus.add(right);
    kit.layout();

    focus.focusRight();
    assertEquals("right", focus.focusedId());
    focus.focusLeft();
    assertEquals("left", focus.focusedId());

    kit.clear();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    HBox sliderRow = kit.hbox("slider-row");
    Slider volume = kit.slider("volume").min(0f).max(1f).step(0.1f).value(0.5f).enabled(false);
    Button ok = kit.button("ok", "OK");
    sliderRow.add(volume);
    sliderRow.add(ok);
    focus = kit.focusScope();
    focus.add(volume);
    focus.add(ok);
    kit.layout();
    assertEquals("volume", focus.focusedId());

    focus.focusRight();
    assertEquals("ok", focus.focusedId());
    assertEquals(0.5f, volume.value(), 0.0001f);
  }

  @Test
  void clearIsIdempotentAndDisposesLeaves() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "X");
    kit.button("x", "X");
    kit.layout();
    kit.clearCommands();
    kit.clear();
    assertTrue(containsKind(kit.commands(), FakeUiKit.Command.Kind.DISPOSE));
    kit.clearCommands();
    kit.clear();
    assertTrue(kit.commands().isEmpty());
  }

  @Test
  void defaultUiKitVBoxLayoutAtTwoViewports() {
    for (int[] size : new int[][] {{360, 640}, {1280, 720}}) {
      DefaultUiKit kit = new DefaultUiKit();
      kit.setViewport(size[0], size[1], Insets.ZERO, 1f);
      bindHudFont(kit);
      VBox menu = kit.vbox("menu");
      Button play = kit.button("play", "Play");
      Button settings = kit.button("settings", "Settings");
      menu.add(play);
      menu.add(settings);
      kit.modalOverlay("m").dismiss("d", "OK");
      kit.layout();
      assertMinHit(play.bounds());
      assertMinHit(settings.bounds());
      assertNoOverlap(play.bounds(), settings.bounds());
      assertOnScreen(play.bounds(), size[0], size[1]);
    }
  }

  @Test
  void fakeDrawEmitsLeafKindsAndSparsePaintMarkers() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Go");
    kit.button("go", "Go");
    kit.layout();
    kit.clearCommands();

    FakeDraw2D draw2d = new FakeDraw2D();
    FakeUi ui = new FakeUi();
    ui.putFont("fonts/hud.fnt");
    Font font = ui.createFont("fonts/hud.fnt");
    kit.draw(draw2d, font);

    assertTrue(containsKind(kit.commands(), FakeUiKit.Command.Kind.DRAW_BUTTON));
    assertTrue(
        draw2d.commands().stream()
            .anyMatch(c -> c.kind == io.github.worldsmiths.core.FakeDraw2D.Command.Kind.RECT));
    assertTrue(
        ui.commands().stream().anyMatch(c -> c.kind == FakeUi.Command.Kind.DRAW_STRING));
  }

  @Test
  void fakeBagUiKitIsStable() {
    FakeEngineServices services = new FakeEngineServices();
    assertSame(services.uiKit(), services.uiKit());
  }

  private static void assertSame(Object a, Object b) {
    assertTrue(a == b);
  }

  private static boolean containsActivate(List<FakeUiKit.Command> commands, String id) {
    for (FakeUiKit.Command cmd : commands) {
      if (cmd.kind == FakeUiKit.Command.Kind.ACTIVATE && id.equals(cmd.id)) {
        return true;
      }
    }
    return false;
  }

  private static boolean containsFocus(List<FakeUiKit.Command> commands, String id) {
    for (FakeUiKit.Command cmd : commands) {
      if (cmd.kind == FakeUiKit.Command.Kind.FOCUS && id.equals(cmd.id)) {
        return true;
      }
    }
    return false;
  }

  private static boolean containsKind(List<FakeUiKit.Command> commands, FakeUiKit.Command.Kind kind) {
    for (FakeUiKit.Command cmd : commands) {
      if (cmd.kind == kind) {
        return true;
      }
    }
    return false;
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

  @Test
  void defaultUiKitUnboundLayoutThrowsEngineException() {
    DefaultUiKit kit = new DefaultUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.label("lbl", "Hi");
    assertThrows(EngineException.class, kit::layout);
  }

  @Test
  void clearThenLayoutWithoutRebindThrowsWithRebindOk() {
    DefaultUiKit kit = new DefaultUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    Font font = bindHudFont(kit);
    kit.label("a", "Hi");
    kit.layout();

    kit.clear();
    Label afterClear = kit.label("b", "Hi");
    assertThrows(EngineException.class, kit::layout);
    assertNull(afterClear.bounds());

    kit.bindMeasure(font);
    kit.layout();
    assertNotNull(afterClear.bounds());
  }

  @Test
  void labelHeightCanBeBelowMinHitWhileButtonKeepsFloor() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("Hi", 8f);
    kit.seedMeasureLineHeight(12f);
    Label label = kit.label("lbl", "Hi");
    Button button = kit.button("btn", "Hi");
    kit.layout();

    assertTrue(label.bounds().height < UiSession.MIN_HIT);
    assertEquals(12f, label.bounds().height, 0.01f);
    assertTrue(button.bounds().height >= UiSession.MIN_HIT - 0.01f);
    assertTrue(button.bounds().width >= UiSession.MIN_HIT - 0.01f);
  }

  @Test
  void seedMeasureLineHeightControlsLabelHeightWithoutNullCharSeed() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("Hi", 8f);
    kit.seedMeasureLineHeight(22f);
    // Hidden null-char advance must not override the public line-height seed.
    kit.seedMeasureAdvance("\u0000lineHeight", 99f);

    Label label = kit.label("lbl", "Hi");
    kit.layout();
    assertEquals(22f, label.bounds().height, 0.01f);
    assertTrue(label.bounds().height < 99f - 0.01f);

    assertThrows(EngineException.class, () -> kit.seedMeasureLineHeight(30f));
  }

  @Test
  void fakeUnequalAdvancesYieldDifferentLabelWidthsNotLengthTimesEight() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("iiii", 20f);
    kit.seedMeasureAdvance("WWWW", 80f);

    Label thin = kit.label("thin", "iiii");
    Label wide = kit.label("wide", "WWWW");
    kit.layout();

    float thinW = thin.bounds().width;
    float wideW = wide.bounds().width;
    assertTrue(thinW < wideW - 1f, "unequal seeds must produce unequal Label widths");
    assertTrue(Math.abs(thinW - 4 * 8f) > 0.5f, "thin must not be length*8 theatre");
    assertTrue(Math.abs(wideW - 4 * 8f) > 0.5f, "wide must not be length*8 theatre");
    // Metrics + pad only — no MIN_HIT floor (20 advance + 16 pad = 36 < 48)
    assertEquals(36f, thinW, 0.01f);
    assertEquals(96f, wideW, 0.01f);
  }

  @Test
  void titleRoleLabelTallerThanBodyRoleAtSameText() {
    DefaultUiKit kit = new DefaultUiKit();
    kit.setTheme(Theme.defaults());
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    bindHudFont(kit);

    Label body = kit.label("body", "Hello");
    Label title = kit.label("title", "Hello").role(TextStyle.Role.TITLE);
    kit.layout();

    assertNotNull(body.bounds());
    assertNotNull(title.bounds());
    assertTrue(
        title.bounds().height > body.bounds().height + 0.5f,
        "title role must lay out taller than body: title="
            + title.bounds().height
            + " body="
            + body.bounds().height);
    assertEquals(Theme.defaults().body.size, body.bounds().height, 0.01f);
    assertEquals(Theme.defaults().title.size, title.bounds().height, 0.01f);
  }

  @Test
  void vboxClampEllipsizesFakeUiDrawStringAndBoundsStayWithinMaxW() {
    FakeUiKit kit = new FakeUiKit();
    // bodyMaxW = viewportW - BUTTON_PAD*2 = 152 - 32 = 120
    int viewportW = 152;
    float maxW = 120f;
    kit.setViewport(viewportW, 600, Insets.ZERO, 1f);
    String longText = "AVeryLongLabelThatWillNotFit";
    kit.seedMeasureAdvance(longText, 400f);

    VBox box = kit.vbox("col");
    Label label = kit.label("long", longText);
    box.add(label);
    kit.layout();

    assertNotNull(label.bounds());
    assertTrue(
        label.bounds().width <= maxW + 0.01f,
        "leaf bounds must not exceed VBox clamp; got " + label.bounds().width);

    FakeDraw2D draw2d = new FakeDraw2D();
    FakeUi ui = new FakeUi();
    ui.putFont("fonts/hud.fnt");
    Font font = ui.createFont("fonts/hud.fnt");
    kit.draw(draw2d, font);

    boolean sawEllipsis = false;
    for (FakeUi.Command c : ui.commands()) {
      if (c.kind == FakeUi.Command.Kind.DRAW_STRING && c.text != null) {
        if (c.text.contains("\u2026") || c.text.contains("...")) {
          sawEllipsis = true;
        }
      }
    }
    assertTrue(sawEllipsis, "clamped FakeUi DRAW_STRING must contain … or ...");
  }

  @Test
  void uiScaleTwoKeepsPanelCanvasInsideViewportAndDoublesMinHit() {
    FakeUiKit kit = new FakeUiKit();
    kit.setTheme(Theme.defaults());
    kit.setViewport(400, 600, Insets.ZERO, 2f);
    seedAllText(kit, "Go");

    Panel panel = kit.panel("hud");
    Button go = kit.button("go", "Go");
    kit.focusScope().add(go);
    kit.layout();

    assertEquals(400f, panel.bounds().width, 0.01f, "panel canvas stays viewport width");
    assertEquals(80f, panel.bounds().height, 0.01f, "panel band is 40 × uiScale");
    assertTrue(go.bounds().height >= 96f, "min-hit floor is 48 × uiScale");
    assertTrue(go.bounds().width >= 96f, "min-hit floor is 48 × uiScale");
  }

  @Test
  void uiScaleTwoYieldsAboutTwiceBodyTextMetricsWithoutDoubleScale() {
    DefaultUiKit kit = new DefaultUiKit();
    kit.setTheme(Theme.defaults());
    Font font = bindHudFont(kit);

    kit.setViewport(400, 600, Insets.ZERO, 1f);
    Label atOne = kit.label("one", "Scale");
    kit.layout();
    float heightOne = atOne.bounds().height;
    float widthOne = atOne.bounds().width;

    kit.clear();
    kit.bindMeasure(font);
    kit.setViewport(400, 600, Insets.ZERO, 2f);
    Label atTwo = kit.label("two", "Scale");
    kit.layout();
    float heightTwo = atTwo.bounds().height;
    float widthTwo = atTwo.bounds().width;

    // FakeUi lineHeight == sizePx; body 14 ? 14 vs 28 (~2×). Pad also × uiScale once.
    assertEquals(Theme.defaults().body.size, heightOne, 0.01f);
    assertEquals(Theme.defaults().body.size * 2f, heightTwo, 0.01f);
    assertEquals(heightOne * 2f, heightTwo, 0.01f);
    // advance stays len*8 on FakeUi; pad 16?32 so width grows by pad delta only — not 4× text
    float padOne = 16f;
    float padTwo = 32f;
    float advance = "Scale".length() * 8f;
    assertEquals(advance + padOne, widthOne, 0.01f);
    assertEquals(advance + padTwo, widthTwo, 0.01f);
    assertTrue(
        widthTwo < widthOne * 2f - 1f,
        "width must not double-scale text advance; got one=" + widthOne + " two=" + widthTwo);
  }

  @Test
  void vboxAlignCenterAndEndShiftChildXVersusStretchDefault() {
    FakeUiKit stretchKit = new FakeUiKit();
    stretchKit.setTheme(Theme.defaults());
    stretchKit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(stretchKit, "Hi");
    VBox stretchBox = stretchKit.vbox("stretch-box");
    Label stretchChild = stretchKit.label("stretch-child", "Hi");
    stretchBox.add(stretchChild);
    // Default Align.STRETCH — no align() call
    stretchKit.layout();
    float stretchX = stretchChild.bounds().x;
    float stretchW = stretchChild.bounds().width;

    FakeUiKit centerKit = new FakeUiKit();
    centerKit.setTheme(Theme.defaults());
    centerKit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(centerKit, "Hi");
    VBox centerBox = centerKit.vbox("center-box");
    Label centerChild = centerKit.label("center-child", "Hi");
    centerBox.add(centerChild);
    centerBox.align(Align.CENTER);
    centerKit.layout();

    FakeUiKit endKit = new FakeUiKit();
    endKit.setTheme(Theme.defaults());
    endKit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(endKit, "Hi");
    VBox endBox = endKit.vbox("end-box");
    Label endChild = endKit.label("end-child", "Hi");
    endBox.add(endChild);
    endBox.align(Align.END);
    endKit.layout();

    FakeUiKit startKit = new FakeUiKit();
    startKit.setTheme(Theme.defaults());
    startKit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(startKit, "Hi");
    VBox startBox = startKit.vbox("start-box");
    Label startChild = startKit.label("start-child", "Hi");
    startBox.add(startChild);
    startBox.align(Align.START);
    startKit.layout();

    assertTrue(
        stretchChild.bounds().width < 400f - 1f,
        "child natural width must leave cross-axis room; w=" + stretchW);
    assertEquals(stretchX, startChild.bounds().x, 0.01f, "START matches STRETCH cross-axis origin");
    assertTrue(
        centerChild.bounds().x > stretchX + 1f,
        "CENTER must shift child X vs STRETCH; stretchX="
            + stretchX
            + " centerX="
            + centerChild.bounds().x);
    assertTrue(
        endChild.bounds().x > centerChild.bounds().x + 1f,
        "END must sit further right than CENTER");
  }

  @Test
  void hboxAlignEndKeepsNaturalHeightVersusStretch() {
    FakeUiKit stretchKit = new FakeUiKit();
    stretchKit.setTheme(Theme.defaults());
    stretchKit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(stretchKit, "Hi", "Go");
    HBox stretchRow = stretchKit.hbox("stretch-row");
    Label stretchLabel = stretchKit.label("stretch-label", "Hi");
    Button stretchBtn = stretchKit.button("stretch-btn", "Go");
    stretchRow.add(stretchLabel);
    stretchRow.add(stretchBtn);
    stretchKit.layout();
    float stretchLabelH = stretchLabel.bounds().height;
    float stretchLabelY = stretchLabel.bounds().y;
    float rowH = stretchRow.bounds().height;

    FakeUiKit endKit = new FakeUiKit();
    endKit.setTheme(Theme.defaults());
    endKit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(endKit, "Hi", "Go");
    HBox endRow = endKit.hbox("end-row");
    Label endLabel = endKit.label("end-label", "Hi");
    Button endBtn = endKit.button("end-btn", "Go");
    endRow.add(endLabel);
    endRow.add(endBtn);
    endRow.align(Align.END);
    endKit.layout();

    assertTrue(rowH > stretchLabelH + 1f || stretchLabelH >= UiSession.MIN_HIT - 0.01f);
    // STRETCH grows Label to row height; END keeps natural height and pins to bottom of row.
    assertEquals(rowH, stretchLabelH, 0.01f, "STRETCH Label height equals HBox row height");
    assertTrue(
        endLabel.bounds().height < stretchLabelH - 1f,
        "END Label must keep natural height vs STRETCH");
    assertTrue(
        endLabel.bounds().y > stretchLabelY + 1f,
        "END Label Y must sit below STRETCH top; stretchY="
            + stretchLabelY
            + " endY="
            + endLabel.bounds().y);
    assertEquals(
        endRow.bounds().y + endRow.bounds().height,
        endLabel.bounds().y + endLabel.bounds().height,
        0.01f,
        "END Label bottom aligns to row bottom");
  }

  @ParameterizedTest
  @CsvSource({"360,640", "1280,720"})
  void dockBottomRootSitsAgainstContentBottomInOneLayout(int w, int h) {
    FakeUiKit kit = new FakeUiKit();
    kit.setTheme(Theme.defaults());
    kit.setViewport(w, h, Insets.ZERO, 1f);
    HBox chrome = kit.hbox("shell-chrome");
    ProgressBar load = kit.progress("shell-load").min(0f).max(1f).value(0.4f);
    chrome.add(load);
    kit.dock(chrome, Dock.BOTTOM);

    kit.layout(); // single pass — no inset double-layout

    UiBounds chromeB = chrome.bounds();
    assertNotNull(chromeB);
    float contentBottom = h; // Insets.ZERO, uiScale 1
    assertEquals(
        contentBottom,
        chromeB.y + chromeB.height,
        0.01f,
        "BOTTOM dock bottom edge must equal content bottom");
    assertTrue(containsLayout(kit.commands(), "shell-chrome"));
    assertOnScreen(chromeB, w, h);
  }

  @Test
  void topAndBottomDocksReserveFlowBetweenChromeBands() {
    FakeUiKit kit = new FakeUiKit();
    kit.setTheme(Theme.defaults());
    kit.setViewport(360, 640, Insets.ZERO, 1f);
    seedAllText(kit, "Play");

    HBox topChrome = kit.hbox("top-chrome");
    topChrome.add(kit.progress("top-bar").min(0f).max(1f).value(0.2f));
    kit.dock(topChrome, Dock.TOP);

    VBox menu = kit.vbox("menu");
    Button play = kit.button("play", "Play");
    menu.add(play);

    HBox bottomChrome = kit.hbox("bottom-chrome");
    bottomChrome.add(kit.progress("bottom-bar").min(0f).max(1f).value(0.8f));
    kit.dock(bottomChrome, Dock.BOTTOM);

    kit.layout();

    UiBounds topB = topChrome.bounds();
    UiBounds bottomB = bottomChrome.bounds();
    UiBounds playB = play.bounds();
    assertNotNull(topB);
    assertNotNull(bottomB);
    assertNotNull(playB);
    assertTrue(
        playB.y >= topB.y + topB.height - 0.01f,
        "flow must sit below reserved TOP dock band");
    assertTrue(
        playB.y + playB.height <= bottomB.y + 0.01f,
        "flow must sit above reserved BOTTOM dock band");
  }

  @Test
  void leftDockReservesBandFlowStaysRightOfRail() {
    FakeUiKit kit = new FakeUiKit();
    kit.setTheme(Theme.defaults());
    kit.setViewport(360, 640, Insets.ZERO, 1f);
    seedAllText(kit, "Rail", "Play");

    VBox rail = kit.vbox("left-rail");
    rail.add(kit.label("rail-label", "Rail"));
    kit.dock(rail, Dock.LEFT);

    VBox menu = kit.vbox("menu");
    Button play = kit.button("play", "Play");
    menu.add(play);

    kit.layout();

    UiBounds railB = rail.bounds();
    UiBounds playB = play.bounds();
    assertNotNull(railB);
    assertNotNull(playB);
    assertTrue(
        playB.x >= railB.x + railB.width - 0.01f,
        "flow content must stay right of LEFT dock band");
  }

  @Test
  void leftDockHorizontalScrollBandWidthUsesViewportWidth() {
    FakeUiKit kit = new FakeUiKit();
    kit.setTheme(Theme.defaults());
    kit.setViewport(360, 640, Insets.ZERO, 1f);
    seedAllText(kit, "A", "B", "Play");

    Scroll rail =
        kit.scroll("h-rail")
            .axis(Scroll.Axis.HORIZONTAL)
            .viewportWidth(120f);
    HBox row = kit.hbox("row");
    row.add(kit.button("a", "A"));
    row.add(kit.button("b", "B"));
    rail.add(row);
    kit.dock(rail, Dock.LEFT);

    Button play = kit.button("play", "Play");
    kit.layout();

    UiBounds scrollB = rail.bounds();
    UiBounds playB = play.bounds();
    assertNotNull(scrollB);
    assertNotNull(playB);
    assertEquals(120f, scrollB.width, 0.01f, "LEFT dock band width must match horizontal viewportWidth");
    assertTrue(
        playB.x >= scrollB.x + scrollB.width - 0.01f,
        "flow must start right of horizontal Scroll dock band");
  }

  @Test
  void topDockHorizontalScrollReservesCrossAxisContentHeight() {
    FakeUiKit kit = new FakeUiKit();
    kit.setTheme(Theme.defaults());
    kit.setViewport(360, 640, Insets.ZERO, 1f);
    seedAllText(kit, "Lane", "Play");

    Scroll strip =
        kit.scroll("strip").axis(Scroll.Axis.HORIZONTAL);
    HBox row = kit.hbox("row");
    Button lane = kit.button("lane", "Lane");
    row.add(lane);
    strip.add(row);
    kit.dock(strip, Dock.TOP);

    Button play = kit.button("play", "Play");
    kit.layout();

    UiBounds stripB = strip.bounds();
    UiBounds laneB = lane.bounds();
    UiBounds playB = play.bounds();
    assertNotNull(stripB);
    assertNotNull(laneB);
    assertNotNull(playB);
    assertTrue(
        stripB.height >= laneB.height - 0.01f,
        "TOP dock band for horizontal Scroll must reserve child cross-axis height, not only MIN_HIT");
    assertTrue(
        playB.y >= stripB.y + stripB.height - 0.01f,
        "flow must sit below TOP horizontal Scroll band");
  }

  @Test
  void rightDockReservesBandFlowStaysLeftOfRail() {
    FakeUiKit kit = new FakeUiKit();
    kit.setTheme(Theme.defaults());
    kit.setViewport(360, 640, Insets.ZERO, 1f);
    seedAllText(kit, "Rail", "Play");

    VBox rail = kit.vbox("right-rail");
    rail.add(kit.label("rail-label", "Rail"));
    kit.dock(rail, Dock.RIGHT);

    VBox menu = kit.vbox("menu");
    Button play = kit.button("play", "Play");
    menu.add(play);

    kit.layout();

    UiBounds railB = rail.bounds();
    UiBounds playB = play.bounds();
    assertNotNull(railB);
    assertNotNull(playB);
    assertTrue(
        playB.x + playB.width <= railB.x + 0.01f,
        "flow content must stay left of RIGHT dock band");
  }

  @Test
  void multiRootSameEdgeLeftDockThrowsAndLeavesTheFirstDock() {
    FakeUiKit kit = new FakeUiKit();
    kit.setTheme(Theme.defaults());
    kit.setViewport(360, 640, Insets.ZERO, 1f);
    seedAllText(kit, "First", "Second", "Flow");

    VBox first = kit.vbox("first-rail");
    first.add(kit.label("first-label", "First"));
    VBox second = kit.vbox("second-rail");
    second.add(kit.label("second-label", "Second"));
    kit.dock(first, Dock.LEFT);

    EngineException thrown = assertThrows(EngineException.class, () -> kit.dock(second, Dock.LEFT));
    assertTrue(
        thrown.getMessage() != null && thrown.getMessage().toLowerCase().contains("dock"),
        "same-edge dock should fail closed: " + thrown.getMessage());

    VBox menu = kit.vbox("menu");
    Button flow = kit.button("flow", "Flow");
    menu.add(flow);
    kit.layout();

    UiBounds firstB = first.bounds();
    UiBounds secondB = second.bounds();
    UiBounds flowB = flow.bounds();
    assertNotNull(firstB);
    assertNotNull(secondB);
    assertNotNull(flowB);
    assertTrue(firstB.x <= 0.01f + 16f, "first LEFT dock stays pinned to the content left");
    assertTrue(
        flowB.x >= firstB.x + firstB.width - 0.01f,
        "flow respects the first LEFT dock band");
    assertTrue(
        secondB.x >= firstB.x + firstB.width - 0.01f,
        "second rail stays in flow because the same-edge dock threw");
  }

  @Test
  void multiRootSameEdgeDockThrowsAndLeavesTheFirstDock() {
    FakeUiKit kit = new FakeUiKit();
    kit.setTheme(Theme.defaults());
    int viewportH = 640;
    kit.setViewport(360, viewportH, Insets.ZERO, 1f);

    HBox first = kit.hbox("first-chrome");
    first.add(kit.progress("first-bar").min(0f).max(1f).value(0.2f));
    HBox second = kit.hbox("second-chrome");
    second.add(kit.progress("second-bar").min(0f).max(1f).value(0.8f));
    kit.dock(first, Dock.BOTTOM);

    EngineException thrown = assertThrows(EngineException.class, () -> kit.dock(second, Dock.BOTTOM));
    assertTrue(
        thrown.getMessage() != null && thrown.getMessage().toLowerCase().contains("dock"),
        "same-edge dock should fail closed: " + thrown.getMessage());

    kit.layout();

    UiBounds firstB = first.bounds();
    UiBounds secondB = second.bounds();
    assertNotNull(firstB);
    assertNotNull(secondB);
    float contentBottom = viewportH;
    assertEquals(contentBottom, firstB.y + firstB.height, 0.01f, "first BOTTOM dock stays pinned");
    assertTrue(
        secondB.y + secondB.height < contentBottom - 1f,
        "second chrome stays in flow because the same-edge dock threw");
  }

  @ParameterizedTest
  @CsvSource({"360,640", "1280,720"})
  void hboxExpandStretchesProgressBarLeftoverWidthLabelKeepsNatural(int w, int h) {
    FakeUiKit naturalKit = new FakeUiKit();
    naturalKit.setTheme(Theme.defaults());
    naturalKit.setViewport(w, h, Insets.ZERO, 1f);
    seedAllText(naturalKit, "Load");

    HBox naturalRow = naturalKit.hbox("natural-row");
    Label naturalLabel = naturalKit.label("natural-label", "Load");
    ProgressBar naturalBar = naturalKit.progress("natural-bar").min(0f).max(1f).value(0.4f);
    naturalRow.add(naturalLabel);
    naturalRow.add(naturalBar);
    naturalKit.layout();
    float naturalBarW = naturalBar.bounds().width;
    float naturalLabelW = naturalLabel.bounds().width;

    FakeUiKit kit = new FakeUiKit();
    kit.setTheme(Theme.defaults());
    kit.setViewport(w, h, Insets.ZERO, 1f);
    seedAllText(kit, "Load");

    HBox row = kit.hbox("load-row");
    Label label = kit.label("load-label", "Load");
    ProgressBar bar = kit.progress("load-bar").min(0f).max(1f).value(0.4f);
    row.add(label);
    row.add(bar);
    row.expand(bar);

    kit.layout();

    UiBounds labelB = label.bounds();
    UiBounds barB = bar.bounds();
    assertNotNull(labelB);
    assertNotNull(barB);
    assertEquals(naturalLabelW, labelB.width, 0.01f, "label keeps natural width");
    assertTrue(
        barB.width > naturalBarW + 1f,
        "expanded ProgressBar must stretch leftover; natural="
            + naturalBarW
            + " expanded="
            + barB.width);
    assertNoOverlap(labelB, barB);
    assertTrue(containsLayout(kit.commands(), "load-bar"));
    assertOnScreen(labelB, w, h);
    assertOnScreen(barB, w, h);
  }

  @ParameterizedTest
  @CsvSource({"360,640", "1280,720"})
  void undockedButtonVBoxTopPacksNonOverlapMinHit(int w, int h) {
    FakeUiKit kit = new FakeUiKit();
    kit.setTheme(Theme.defaults());
    kit.setViewport(w, h, Insets.ZERO, 1f);
    seedAllText(kit, "Play", "Settings");

    VBox menu = kit.vbox("menu");
    Button play = kit.button("play", "Play");
    Button settings = kit.button("settings", "Settings");
    menu.add(play);
    menu.add(settings);
    // Deliberately no dock / no expand — default top-pack must hold.

    kit.layout();

    UiBounds playB = play.bounds();
    UiBounds settingsB = settings.bounds();
    assertNotNull(playB);
    assertNotNull(settingsB);
    assertTrue(playB.y < settingsB.y, "undocked VBox packs top-down");
    assertMinHit(playB);
    assertMinHit(settingsB);
    assertNoOverlap(playB, settingsB);
    assertOnScreen(playB, w, h);
    assertOnScreen(settingsB, w, h);
  }

  @Test
  void vboxGapAboveDefaultSpacesChildrenByThatGap() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "A", "B");

    VBox col = kit.vbox("col").gap(20f);
    Button a = kit.button("a", "A");
    Button b = kit.button("b", "B");
    col.add(a);
    col.add(b);
    kit.layout();

    assertNotNull(a.bounds());
    assertNotNull(b.bounds());
    float between = b.bounds().y - (a.bounds().y + a.bounds().height);
    assertEquals(20f, between, 0.01f, "VBox.gap replaces the default 8px rhythm");
  }

  @Test
  void hboxGapAboveDefaultSpacesChildrenByThatGap() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("A", 10f);
    kit.seedMeasureAdvance("B", 10f);

    HBox row = kit.hbox("row").gap(24f);
    Label a = kit.label("a", "A");
    Label b = kit.label("b", "B");
    row.add(a);
    row.add(b);
    kit.layout();

    assertNotNull(a.bounds());
    assertNotNull(b.bounds());
    float between = b.bounds().x - (a.bounds().x + a.bounds().width);
    assertEquals(24f, between, 0.01f, "HBox.gap replaces the default 8px rhythm");
  }

  @Test
  void vboxDefaultGapStaysEightTimesUiScale() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 2f);
    seedAllText(kit, "A", "B");
    VBox col = kit.vbox("col");
    Button a = kit.button("a", "A");
    Button b = kit.button("b", "B");
    col.add(a);
    col.add(b);
    kit.layout();
    float between = b.bounds().y - (a.bounds().y + a.bounds().height);
    assertEquals(16f, between, 0.01f, "default gap is 8 × uiScale");
  }

  @Test
  void vboxGapZeroPacksChildrenFlushAndRejectsNegative() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "A", "B");
    VBox col = kit.vbox("col").gap(0f);
    Button a = kit.button("a", "A");
    Button b = kit.button("b", "B");
    col.add(a);
    col.add(b);
    kit.layout();
    float between = b.bounds().y - (a.bounds().y + a.bounds().height);
    assertEquals(0f, between, 0.01f);
    assertThrows(EngineException.class, () -> col.gap(-1f));
    assertThrows(EngineException.class, () -> kit.hbox("row").gap(Float.NaN));
  }

  @Test
  void vboxPadInsetsChildBoundsByLogicalPadTimesUiScale() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "A");

    VBox col = kit.vbox("col").pad(12f);
    Button a = kit.button("a", "A");
    col.add(a);
    kit.layout();

    assertNotNull(col.bounds());
    assertNotNull(a.bounds());
    assertEquals(col.bounds().x + 12f, a.bounds().x, 0.01f, "pad insets child from VBox left");
    assertEquals(col.bounds().y + 12f, a.bounds().y, 0.01f, "pad insets child from VBox top");
  }

  @Test
  void vboxPadRejectsNonFiniteAndNegativeLikeGap() {
    FakeUiKit kit = new FakeUiKit();
    VBox col = kit.vbox("col");
    assertThrows(EngineException.class, () -> col.pad(-1f));
    assertThrows(EngineException.class, () -> kit.hbox("row").pad(Float.NaN));
    assertThrows(EngineException.class, () -> kit.vbox("col2").pad(Float.POSITIVE_INFINITY));
  }

  @Test
  void vboxPadScalesInsetWithUiScale() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 2f);
    seedAllText(kit, "A");

    VBox col = kit.vbox("col").pad(12f);
    Button a = kit.button("a", "A");
    col.add(a);
    kit.layout();

    assertEquals(col.bounds().x + 24f, a.bounds().x, 0.01f, "pad is logical px × uiScale");
    assertEquals(col.bounds().y + 24f, a.bounds().y, 0.01f, "pad is logical px × uiScale");
  }

  @Test
  void vboxPadKeepsGapInsidePaddedArea() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "A", "B");

    VBox col = kit.vbox("col").pad(12f).gap(20f);
    Button a = kit.button("a", "A");
    Button b = kit.button("b", "B");
    col.add(a);
    col.add(b);
    kit.layout();

    assertEquals(col.bounds().y + 12f, a.bounds().y, 0.01f, "first child respects pad");
    float between = b.bounds().y - (a.bounds().y + a.bounds().height);
    assertEquals(20f, between, 0.01f, "gap applies inside the padded area");
  }

  @Test
  void vboxPadAlignEndCentersChildInsidePaddedCrossAxis() {
    FakeUiKit kit = new FakeUiKit();
    kit.setTheme(Theme.defaults());
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Hi");

    VBox col = kit.vbox("col").pad(16f).align(Align.END);
    Label child = kit.label("child", "Hi");
    col.add(child);
    kit.layout();

    UiBounds colB = col.bounds();
    UiBounds childB = child.bounds();
    assertNotNull(colB);
    assertNotNull(childB);
    float pad = 16f;
    assertTrue(
        childB.x >= colB.x + pad - 0.01f,
        "END align must not place child left of padded inner edge");
    assertTrue(
        childB.x + childB.width <= colB.x + colB.width - pad + 0.01f,
        "END align must keep child inside right pad inset");

    FakeUiKit centerKit = new FakeUiKit();
    centerKit.setTheme(Theme.defaults());
    centerKit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(centerKit, "Hi");
    VBox centerCol = centerKit.vbox("center-col").pad(16f).align(Align.CENTER);
    Label centerChild = centerKit.label("center-child", "Hi");
    centerCol.add(centerChild);
    centerKit.layout();
    UiBounds centerColB = centerCol.bounds();
    UiBounds centerChildB = centerChild.bounds();
    float innerW = centerColB.width - 2f * pad;
    float expectedCenterX = centerColB.x + pad + (innerW - centerChildB.width) * 0.5f;
    assertEquals(
        expectedCenterX,
        centerChildB.x,
        0.5f,
        "CENTER align must center within padded inner width");
  }

  @Test
  void panelPadInsetsChildBoundsByLogicalPadTimesUiScale() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "A");

    Panel panel = kit.panel("hud").pad(12f);
    Label title = panel.label("title", "A");
    kit.layout();

    assertNotNull(panel.bounds());
    assertNotNull(title.bounds());
    assertEquals(panel.bounds().x + 12f, title.bounds().x, 0.01f, "pad insets label from Panel left");
    assertEquals(panel.bounds().y + 12f, title.bounds().y, 0.01f, "pad insets label from Panel top");
  }

  @Test
  void panelPadRejectsNonFiniteAndNegativeLikeVBox() {
    FakeUiKit kit = new FakeUiKit();
    Panel panel = kit.panel("hud");
    assertThrows(EngineException.class, () -> panel.pad(-1f));
    assertThrows(EngineException.class, () -> panel.pad(Float.NaN));
    assertThrows(EngineException.class, () -> panel.pad(Float.POSITIVE_INFINITY));
  }

  @Test
  void panelPadScalesInsetWithUiScale() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 2f);
    seedAllText(kit, "A");

    Panel panel = kit.panel("hud").pad(10f);
    Label title = panel.label("title", "A");
    kit.layout();

    assertEquals(panel.bounds().x + 20f, title.bounds().x, 0.01f, "pad is logical px × uiScale");
    assertEquals(panel.bounds().y + 20f, title.bounds().y, 0.01f, "pad is logical px × uiScale");
  }

  @Test
  void panelPadKeepsContentInsideNonZeroViewportInsets() {
    FakeUiKit kit = new FakeUiKit();
    Insets safe = new Insets(40, 24, 12, 8);
    kit.setViewport(400, 600, safe, 1f);
    seedAllText(kit, "A");

    Panel panel = kit.panel("hud").pad(12f);
    Label title = panel.label("title", "A");
    kit.layout();

    float contentLeft = safe.left;
    float contentTop = safe.top;
    float contentRight = 400f - safe.right;
    float contentBottom = 600f - safe.bottom;

    assertNotNull(panel.bounds());
    assertNotNull(title.bounds());
    assertTrue(panel.bounds().x >= contentLeft - 0.01f, "Panel left stays inside inset content");
    assertTrue(panel.bounds().y >= contentTop - 0.01f, "Panel top stays inside inset content");
    assertTrue(
        panel.bounds().x + panel.bounds().width <= contentRight + 0.01f,
        "Panel right stays inside inset content");
    assertTrue(
        panel.bounds().y + panel.bounds().height <= contentBottom + 0.01f,
        "Panel bottom stays inside inset content");
    assertEquals(panel.bounds().x + 12f, title.bounds().x, 0.01f, "pad insets label from Panel left");
    assertEquals(panel.bounds().y + 12f, title.bounds().y, 0.01f, "pad insets label from Panel top");
    assertTrue(title.bounds().x >= contentLeft - 0.01f, "padded label stays inside inset content");
    assertTrue(title.bounds().y >= contentTop - 0.01f, "padded label stays inside inset content");
    assertTrue(
        title.bounds().x + title.bounds().width <= contentRight + 0.01f,
        "padded label stays inside inset content");
    assertTrue(
        title.bounds().y + title.bounds().height <= contentBottom + 0.01f,
        "padded label stays inside inset content");
  }

  @Test
  void seededNonZeroSafeInsetsShiftUiKitOrigin() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "HUD");
    Label hud = kit.label("hud", "HUD");
    kit.layout();
    float zeroX = hud.bounds().x;
    float zeroY = hud.bounds().y;

    kit.setViewport(400, 600, new Insets(40, 24, 12, 8), 1f);
    kit.layout();

    assertEquals(zeroX + 24f, hud.bounds().x, 0.01f, "left inset shifts UiKit origin");
    assertEquals(zeroY + 40f, hud.bounds().y, 0.01f, "top inset shifts UiKit origin");
  }

  @Test
  void layoutSucceedsWhenSafeInsetsStayZero() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "HUD");
    Label hud = kit.label("hud", "HUD");

    kit.layout();

    assertNotNull(hud.bounds(), "zero insets still lay out the tree");
    assertTrue(hud.bounds().width > 0f);
    assertTrue(hud.bounds().height > 0f);
  }

  @Test
  void parentVBoxGapSpacesANestedHBox() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("A", 10f);
    seedAllText(kit, "B");
    VBox col = kit.vbox("col").gap(30f);
    HBox row = kit.hbox("row");
    Label a = kit.label("a", "A");
    row.add(a);
    Button b = kit.button("b", "B");
    col.add(row);
    col.add(b);
    kit.layout();
    float between = b.bounds().y - (row.bounds().y + row.bounds().height);
    assertEquals(30f, between, 0.01f, "parent gap, not the nested box trailing gap");
  }

  @Test
  void spacerOccupiesFixedEmptySpaceInsideGappedVBox() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "A", "B");
    VBox col = kit.vbox("col").gap(12f);
    Button a = kit.button("a", "A");
    Spacer pad = kit.spacer("pad").size(30f);
    Button b = kit.button("b", "B");
    col.add(a);
    col.add(pad);
    col.add(b);
    kit.layout();

    assertNotNull(pad.bounds());
    assertEquals(30f, pad.bounds().height, 0.01f);
    assertEquals(0f, pad.bounds().width, 0.01f, "spacer has no cross-axis chrome");
    assertEquals(12f, pad.bounds().y - (a.bounds().y + a.bounds().height), 0.01f);
    assertEquals(12f, b.bounds().y - (pad.bounds().y + pad.bounds().height), 0.01f);

    boolean created = false;
    for (FakeUiKit.Command c : kit.commands()) {
      if (c.kind == FakeUiKit.Command.Kind.CREATE && "pad".equals(c.id)) {
        assertEquals(UiLeafType.SPACER, c.leafType);
        created = true;
      }
      if ("pad".equals(c.id) && c.kind.name().startsWith("DRAW")) {
        org.junit.jupiter.api.Assertions.fail("spacer must not record a draw kind");
      }
    }
    assertTrue(created, "Fake CREATE records SPACER");

    FakeUi ui = new FakeUi();
    ui.putFont("fonts/hud.fnt");
    kit.draw(new FakeDraw2D(), ui.createFont("fonts/hud.fnt"));
    for (FakeUiKit.Command c : kit.commands()) {
      if ("pad".equals(c.id) && c.kind.name().startsWith("DRAW")) {
        org.junit.jupiter.api.Assertions.fail("spacer stays empty at draw");
      }
    }
  }

  @Test
  void hboxSpacerOccupiesFixedWidthAndUnsetSizeFailsClosed() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("A", 10f);
    kit.seedMeasureAdvance("B", 10f);
    HBox row = kit.hbox("row").gap(10f);
    Label a = kit.label("a", "A");
    Spacer pad = kit.spacer("pad").size(30f);
    Label b = kit.label("b", "B");
    row.add(a);
    row.add(pad);
    row.add(b);
    kit.layout();
    assertEquals(30f, pad.bounds().width, 0.01f);
    assertEquals(0f, pad.bounds().height, 0.01f);
    assertEquals(10f, pad.bounds().x - (a.bounds().x + a.bounds().width), 0.01f);
    assertEquals(10f, b.bounds().x - (pad.bounds().x + pad.bounds().width), 0.01f);

    FakeUiKit unset = new FakeUiKit();
    unset.setViewport(400, 600, Insets.ZERO, 1f);
    VBox col = unset.vbox("col");
    col.add(unset.spacer("missing"));
    assertThrows(EngineException.class, unset::layout);
    assertThrows(EngineException.class, () -> unset.spacer("bad").size(-4f));
  }

  @Test
  void spacerSizeAndAuthorGapScaleOnceWithUiScale() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 2f);
    seedAllText(kit, "A", "B");
    VBox col = kit.vbox("col").gap(12f);
    Button a = kit.button("a", "A");
    Spacer pad = kit.spacer("pad").size(30f);
    Button b = kit.button("b", "B");
    col.add(a);
    col.add(pad);
    col.add(b);
    kit.layout();
    assertEquals(60f, pad.bounds().height, 0.01f);
    assertEquals(24f, pad.bounds().y - (a.bounds().y + a.bounds().height), 0.01f);
    assertEquals(24f, b.bounds().y - (pad.bounds().y + pad.bounds().height), 0.01f);
  }

  @Test
  void fakeBindMeasureUsesFontWhenUnseededAndSeedOverrides() {
    FakeUi ui = new FakeUi();
    ui.putFont("fonts/hud.fnt");
    Font font = ui.createFont("fonts/hud.fnt");
    FakeUiKit kit = new FakeUiKit();
    kit.setTheme(Theme.defaults());
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.bindMeasure(font);
    Label plain = kit.label("plain", "Hi");
    kit.layout();
    assertEquals(2f * 8f + 16f, plain.bounds().width, 0.01f);
    assertEquals(Theme.defaults().body.size, plain.bounds().height, 0.01f);

    kit.seedMeasureAdvance("Hi", 40f);
    kit.seedMeasureLineHeight(22f);
    kit.layout();
    assertEquals(40f + 16f, plain.bounds().width, 0.01f);
    assertEquals(22f, plain.bounds().height, 0.01f);
  }

  @Test
  void wrappedLabelInWidthClampedVBoxGrowsHeightWithoutEllipsis() {
    FakeUi ui = new FakeUi();
    ui.putFont("fonts/hud.fnt");
    Font font = ui.createFont("fonts/hud.fnt");
    FakeUiKit kit = new FakeUiKit();
    kit.setTheme(Theme.defaults());
    // bodyMaxW = 100 - 32 = 68; text content width = 68 - 16 = 52 (6 glyphs at 8px).
    kit.setViewport(100, 400, Insets.ZERO, 1f);
    kit.bindMeasure(font);

    Scroll scroll = kit.scroll("body").viewportHeight(80f);
    VBox col = kit.vbox("col");
    Label help = kit.label("help", "alpha beta gamma").wrap(true);
    col.add(help);
    scroll.add(col);
    kit.layout();

    assertNotNull(help.bounds());
    float line = Theme.defaults().body.size;
    assertEquals(line * 3f, help.bounds().height, 0.01f);
    assertTrue(help.bounds().width <= 68f + 0.01f);

    kit.draw(new FakeDraw2D(), font);
    String drawn = "";
    for (FakeUi.Command c : ui.commands()) {
      if (c.kind == FakeUi.Command.Kind.DRAW_STRING && c.text != null && !c.text.isEmpty()) {
        assertFalse(c.text.contains("..."), "wrap must not ellipsize: " + c.text);
        assertFalse(c.text.indexOf('\u2026') >= 0, "wrap must not ellipsize: " + c.text);
        drawn = drawn + c.text + "\n";
      }
    }
    assertTrue(drawn.contains("\n"), "wrapped paint is multiple lines: " + drawn);
    assertTrue(drawn.contains("alpha"), drawn);
    assertTrue(drawn.contains("gamma"), drawn);
  }

  @Test
  void followFocusKeepsFocusedChildInViewWhenWrapGrowsHeight() {
    FakeUi ui = new FakeUi();
    ui.putFont("fonts/hud.fnt");
    Font font = ui.createFont("fonts/hud.fnt");
    FakeUiKit kit = new FakeUiKit();
    kit.setTheme(Theme.defaults());
    kit.setViewport(100, 400, Insets.ZERO, 1f);
    kit.bindMeasure(font);

    // 130px viewport fits top + single-line label + bottom, and clips the bottom once wrap is 3 lines.
    Scroll scroll = kit.scroll("body").followFocus(true).viewportHeight(130f);
    VBox col = kit.vbox("col");
    Button top = kit.button("top", "Top");
    Label help = kit.label("help", "alpha beta gamma").wrap(true);
    Button bottom = kit.button("bottom", "End");
    col.add(top);
    col.add(help);
    col.add(bottom);
    scroll.add(col);
    FocusScope focus = kit.focusScope();
    focus.add(top);
    focus.add(bottom);
    kit.layout();

    assertEquals(Theme.defaults().body.size * 3f, help.bounds().height, 0.01f);
    UiBounds view = scroll.bounds();
    assertFalse(
        view.contains(bottom.bounds().centerX(), bottom.bounds().centerY()),
        "wrapped label must push the lower button out of the viewport");

    focus.focusDown();

    assertEquals("bottom", focus.focusedId());
    assertTrue(scroll.offset() > 0.01f, "followFocus scrolls to the wrapped overflow");
    UiBounds after = bottom.bounds();
    assertTrue(
        after.y >= view.y - 0.5f && after.y + after.height <= view.y + view.height + 0.5f,
        "focused child must lie in the scroll viewport, y="
            + after.y
            + " h="
            + after.height
            + " viewY="
            + view.y
            + " viewH="
            + view.height);
  }

  @Test
  void themePanelNineSliceSkinRecordsDrawPanelAndRegionPatches() {
    FakeEngineServices services = new FakeEngineServices();
    services.textures().putTexture("ui/panel.png", 32, 32);
    FakeUiKit kit = services.uiKit();
    kit.setTheme(Theme.defaults().withPanelNine("ui/panel.png", 8f, 8f, 8f, 8f));
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Title");
    Panel chrome = kit.panel("hud");
    chrome.label("hud-title", "Title");
    kit.layout();

    kit.clearCommands();
    services.draw2d().clear();
    services.ui().putFont("fonts/hud.fnt");
    Font font = services.ui().createFont("fonts/hud.fnt");
    kit.draw(services.draw2d(), font);

    assertTrue(containsKind(kit.commands(), FakeUiKit.Command.Kind.DRAW_PANEL));
    List<FakeDraw2D.Command> regions = texturedRegions(services.draw2d());
    assertTrue(regions.size() <= 9);
    assertTrue(regions.size() >= 1, "skinned Panel must paint nine-slice region patches");
    for (FakeDraw2D.Command region : regions) {
      assertEquals("ui/panel.png", region.path);
    }
  }

  @Test
  void themePanelWithoutNineSliceSkinPaintsProceduralChrome() {
    FakeEngineServices services = new FakeEngineServices();
    FakeUiKit kit = services.uiKit();
    kit.setTheme(Theme.defaults());
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Title");
    Panel chrome = kit.panel("hud");
    chrome.label("hud-title", "Title");
    kit.layout();

    kit.clearCommands();
    services.draw2d().clear();
    services.ui().putFont("fonts/hud.fnt");
    Font font = services.ui().createFont("fonts/hud.fnt");
    kit.draw(services.draw2d(), font);

    assertTrue(containsKind(kit.commands(), FakeUiKit.Command.Kind.DRAW_PANEL));
    assertTrue(
        texturedRegions(services.draw2d()).isEmpty(),
        "unset Panel skin must not emit nine-slice region patches");
    boolean sawFilledRect = false;
    DrawMode currentMode = null;
    for (FakeDraw2D.Command cmd : services.draw2d().commands()) {
      if (cmd.kind == FakeDraw2D.Command.Kind.BEGIN) {
        currentMode = cmd.mode;
      } else if (cmd.kind == FakeDraw2D.Command.Kind.END) {
        currentMode = null;
      } else if (cmd.kind == FakeDraw2D.Command.Kind.RECT && currentMode == DrawMode.FILLED) {
        sawFilledRect = true;
      }
    }
    assertTrue(sawFilledRect, "unset Panel skin keeps procedural UiGlyphs chrome");
  }

  @Test
  void missingPanelNineSliceTextureFailsClosedWithNoStretchSubstitute() {
    FakeEngineServices services = new FakeEngineServices();
    FakeUiKit kit = services.uiKit();
    kit.setTheme(Theme.defaults().withPanelNine("ui/missing-panel.png", 8f, 8f, 8f, 8f));
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Title");
    Panel chrome = kit.panel("hud");
    chrome.label("hud-title", "Title");
    kit.layout();

    kit.clearCommands();
    services.draw2d().clear();
    services.ui().putFont("fonts/hud.fnt");
    Font font = services.ui().createFont("fonts/hud.fnt");
    EngineException thrown =
        assertThrows(EngineException.class, () -> kit.draw(services.draw2d(), font));
    assertTrue(thrown.getMessage().contains("ui/missing-panel.png"));
    assertFalse(containsKind(kit.commands(), FakeUiKit.Command.Kind.DRAW_PANEL));
    assertNoTexturedRect(services.draw2d());
    assertTrue(
        texturedRegions(services.draw2d()).isEmpty(),
        "missing skin must not emit region patches or stretch a full texture");
  }

  @Test
  void imageCreateLayoutAndDrawImageAtLogicalSizeTimesUiScale() {
    FakeEngineServices services = new FakeEngineServices();
    services.textures().putTexture("ui/heart.png");
    FakeUiKit kit = services.uiKit();
    kit.setViewport(400, 600, Insets.ZERO, 2f);
    Image icon = kit.image("hud-hp-icon", "ui/heart.png").size(32f, 32f);

    assertTrue(containsCreate(kit.commands(), "hud-hp-icon", UiLeafType.IMAGE));

    kit.layout();

    UiBounds bounds = icon.bounds();
    assertNotNull(bounds);
    assertEquals(64f, bounds.width, 0.01f);
    assertEquals(64f, bounds.height, 0.01f);
    assertTrue(containsLayout(kit.commands(), "hud-hp-icon"));
    FakeUiKit.Command layout = layoutCommand(kit.commands(), "hud-hp-icon");
    assertEquals(bounds.x, layout.x, 0.01f);
    assertEquals(bounds.y, layout.y, 0.01f);
    assertEquals(64f, layout.width, 0.01f);
    assertEquals(64f, layout.height, 0.01f);

    kit.clearCommands();
    services.ui().putFont("fonts/hud.fnt");
    Font font = services.ui().createFont("fonts/hud.fnt");
    kit.draw(services.draw2d(), font);

    assertTrue(containsKind(kit.commands(), FakeUiKit.Command.Kind.DRAW_IMAGE));
    FakeDraw2D.Command blit = texturedRect(services.draw2d());
    assertEquals("ui/heart.png", blit.path);
    assertEquals(bounds.x, blit.x1, 0.01f);
    assertEquals(600f - bounds.y - bounds.height, blit.y1, 0.01f);
    assertEquals(bounds.width, blit.x2, 0.01f);
    assertEquals(bounds.height, blit.y2, 0.01f);
    assertEquals(1f, blit.r, 0.01f);
    assertEquals(1f, blit.g, 0.01f);
    assertEquals(1f, blit.b, 0.01f);
    assertEquals(1f, blit.alpha, 0.01f);
    assertTrue(resolvedTexture(services.textures(), "ui/heart.png"));
  }

  @Test
  void imageHitReturnsItsIdWithoutActivatingOrTakingFocus() {
    FakeEngineServices services = new FakeEngineServices();
    services.textures().putTexture("ui/heart.png");
    FakeUiKit kit = services.uiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Play");
    Image icon = kit.image("hud-hp-icon", "ui/heart.png").size(32f, 32f);
    Button play = kit.button("play", "Play");
    kit.focusScope().add(play);
    kit.layout();

    assertEquals("play", kit.focusScope().focusedId());
    assertFalse(icon instanceof Focusable);
    UiHit hit = kit.hit(icon.bounds().centerX(), icon.bounds().centerY());
    assertEquals("hud-hp-icon", hit.id());
    assertFalse(hit.activated());
    assertEquals("play", kit.focusScope().focusedId());
  }

  @Test
  void missingImagePathFailsClosedWithNoSuccessfulDrawImage() {
    FakeEngineServices services = new FakeEngineServices();
    FakeUiKit kit = services.uiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.image("hud-hp-icon", "ui/missing.png").size(32f, 32f).tint(0.9f, 0.2f, 0.2f, 1f);

    EngineException laidOut = assertThrows(EngineException.class, kit::layout);
    assertTrue(laidOut.getMessage().contains("ui/missing.png"));
    assertFalse(containsKind(kit.commands(), FakeUiKit.Command.Kind.DRAW_IMAGE));

    services.ui().putFont("fonts/hud.fnt");
    Font font = services.ui().createFont("fonts/hud.fnt");
    EngineException drawn =
        assertThrows(EngineException.class, () -> kit.draw(services.draw2d(), font));
    assertTrue(drawn.getMessage().contains("ui/missing.png"));
    assertFalse(containsKind(kit.commands(), FakeUiKit.Command.Kind.DRAW_IMAGE));
    assertNoTexturedRect(services.draw2d());

    FakeTextures textures = new FakeTextures();
    DefaultUiKit production = new DefaultUiKit(textures);
    production.setViewport(400, 600, Insets.ZERO, 1f);
    Font productionFont = bindHudFont(production);
    production.image("hud", "ui/missing.png").size(16f, 16f).tint(0.9f, 0.2f, 0.2f, 1f);
    EngineException productionLayout = assertThrows(EngineException.class, production::layout);
    assertTrue(productionLayout.getMessage().contains("ui/missing.png"));
    FakeDraw2D draw2d = new FakeDraw2D();
    draw2d.bindTextures(textures);
    EngineException productionDraw =
        assertThrows(EngineException.class, () -> production.draw(draw2d, productionFont));
    assertTrue(productionDraw.getMessage().contains("ui/missing.png"));
    assertNoTexturedRect(draw2d);
  }

  @Test
  void drawAfterSuccessfulLayoutFailsClosedForMissingImagePath() {
    FakeEngineServices services = new FakeEngineServices();
    FakeUiKit kit = services.uiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Play");
    kit.button("play", "Play");
    kit.layout();

    kit.image("hud-hp-icon", "ui/missing.png").size(32f, 32f);

    services.ui().putFont("fonts/hud.fnt");
    Font font = services.ui().createFont("fonts/hud.fnt");
    EngineException drawn =
        assertThrows(EngineException.class, () -> kit.draw(services.draw2d(), font));
    assertTrue(drawn.getMessage().contains("ui/missing.png"));
    assertFalse(containsKind(kit.commands(), FakeUiKit.Command.Kind.DRAW_IMAGE));
    assertNoTexturedRect(services.draw2d());
  }

  @Test
  void drawAfterSuccessfulLayoutFailsClosedWhenImageSizeIsUnset() {
    FakeEngineServices services = new FakeEngineServices();
    services.textures().putTexture("ui/heart.png");
    FakeUiKit kit = services.uiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Play");
    kit.button("play", "Play");
    kit.layout();

    kit.image("hud-hp-icon", "ui/heart.png");

    services.ui().putFont("fonts/hud.fnt");
    Font font = services.ui().createFont("fonts/hud.fnt");
    EngineException drawn =
        assertThrows(EngineException.class, () -> kit.draw(services.draw2d(), font));
    assertTrue(drawn.getMessage().toLowerCase().contains("size"));
    assertFalse(containsKind(kit.commands(), FakeUiKit.Command.Kind.DRAW_IMAGE));
    assertNoTexturedRect(services.draw2d());
  }

  @Test
  void unsetImageSizeFailsClosedWithNoSuccessfulDrawImage() {
    FakeEngineServices services = new FakeEngineServices();
    services.textures().putTexture("ui/heart.png");
    FakeUiKit kit = services.uiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.image("hud-hp-icon", "ui/heart.png");

    EngineException laidOut = assertThrows(EngineException.class, kit::layout);
    assertTrue(laidOut.getMessage().toLowerCase().contains("size"));
    assertFalse(containsKind(kit.commands(), FakeUiKit.Command.Kind.DRAW_IMAGE));

    services.ui().putFont("fonts/hud.fnt");
    Font font = services.ui().createFont("fonts/hud.fnt");
    assertThrows(EngineException.class, () -> kit.draw(services.draw2d(), font));
    assertFalse(containsKind(kit.commands(), FakeUiKit.Command.Kind.DRAW_IMAGE));
    assertNoTexturedRect(services.draw2d());
  }

  @Test
  void imageSizeRejectsNonFiniteAndNegative() {
    FakeUiKit kit = new FakeUiKit();
    Image icon = kit.image("hud-hp-icon", "ui/heart.png");
    assertThrows(EngineException.class, () -> icon.size(Float.NaN, 32f));
    assertThrows(EngineException.class, () -> icon.size(32f, Float.POSITIVE_INFINITY));
    assertThrows(EngineException.class, () -> icon.size(32f, Float.NEGATIVE_INFINITY));
    assertThrows(EngineException.class, () -> icon.size(-1f, 32f));
    assertThrows(EngineException.class, () -> icon.size(32f, -0.5f));
  }

  private static FakeUiKit.Command layoutCommand(List<FakeUiKit.Command> commands, String id) {
    for (FakeUiKit.Command cmd : commands) {
      if (cmd.kind == FakeUiKit.Command.Kind.LAYOUT && id.equals(cmd.id)) {
        return cmd;
      }
    }
    return null;
  }

  private static FakeDraw2D.Command texturedRect(FakeDraw2D draw2d) {
    FakeDraw2D.Command blit = null;
    for (FakeDraw2D.Command command : draw2d.commands()) {
      if (command.kind == FakeDraw2D.Command.Kind.TEXTURED_RECT) {
        blit = command;
      }
    }
    assertNotNull(blit);
    return blit;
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

  private static void assertNoTexturedRect(FakeDraw2D draw2d) {
    for (FakeDraw2D.Command command : draw2d.commands()) {
      assertTrue(command.kind != FakeDraw2D.Command.Kind.TEXTURED_RECT);
    }
  }

  private static boolean resolvedTexture(FakeTextures textures, String path) {
    for (FakeTextures.Command command : textures.commands()) {
      if (command.kind == FakeTextures.Command.Kind.RESOLVE && path.equals(command.path)) {
        return true;
      }
    }
    return false;
  }

  /**
   * Test-only unknown session node. The public kit has no factory for an unrecognized child kind.
   */
  private static final class UnknownChild extends UiSession.SessionRoot {
    UnknownChild(String id) {
      super(id);
    }
  }

  @Test
  void unknownChildKindThrowsAtLayoutHitAndPaint() {
    FakeUiKit layoutKit = new FakeUiKit();
    layoutKit.setViewport(400, 600, Insets.ZERO, 1f);
    VBox layoutBox = layoutKit.vbox("layout_box");
    UnknownChild layoutMystery = new UnknownChild("mystery_layout");
    layoutKit.session.adoptTestNode(layoutMystery);
    layoutBox.add(layoutMystery);
    EngineException layoutThrown = assertThrows(EngineException.class, layoutKit::layout);
    assertTrue(
        layoutThrown.getMessage() != null
            && layoutThrown.getMessage().toLowerCase().contains("unknown"),
        "layout should name the unknown child: " + layoutThrown.getMessage());

    FakeUiKit hitKit = new FakeUiKit();
    hitKit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(hitKit, "Play");
    VBox hitBox = hitKit.vbox("hit_box");
    Button play = hitKit.button("play", "Play");
    hitBox.add(play);
    hitKit.layout();
    UnknownChild hitMystery = new UnknownChild("mystery_hit");
    hitKit.session.adoptTestNode(hitMystery);
    hitBox.add(hitMystery);
    hitKit.session.laidOut = true;
    EngineException hitThrown =
        assertThrows(
            EngineException.class,
            () -> hitKit.hit(play.bounds().centerX(), play.bounds().centerY()));
    assertTrue(
        hitThrown.getMessage() != null && hitThrown.getMessage().toLowerCase().contains("unknown"),
        "hit should name the unknown child: " + hitThrown.getMessage());

    FakeUiKit paintKit = new FakeUiKit();
    paintKit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(paintKit, "Play");
    VBox paintBox = paintKit.vbox("paint_box");
    Button paintPlay = paintKit.button("paint_play", "Play");
    paintBox.add(paintPlay);
    paintKit.layout();
    UnknownChild paintMystery = new UnknownChild("mystery_paint");
    paintKit.session.adoptTestNode(paintMystery);
    paintBox.add(paintMystery);
    paintKit.session.laidOut = true;
    FakeUi ui = new FakeUi();
    ui.putFont("fonts/hud.fnt");
    Font font = ui.createFont("fonts/hud.fnt");
    EngineException paintThrown =
        assertThrows(EngineException.class, () -> paintKit.draw(new FakeDraw2D(), font));
    assertTrue(
        paintThrown.getMessage() != null
            && paintThrown.getMessage().toLowerCase().contains("unknown"),
        "paint should name the unknown child: " + paintThrown.getMessage());
  }

  @Test
  void duplicateSessionIdThrowsAndLeavesTheFirstNode() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "A");
    Label first = kit.label("title", "A");

    EngineException thrown = assertThrows(EngineException.class, () -> kit.label("title", "A"));
    assertTrue(
        thrown.getMessage() != null && thrown.getMessage().toLowerCase().contains("duplicate"),
        "duplicate id should fail closed: " + thrown.getMessage());

    kit.layout();
    assertNotNull(first.bounds(), "first node with that id stays in the tree");
  }

  @Test
  void foreignAddOnVBoxThrowsAndLeavesBothTreesUnchanged() {
    FakeUiKit kitA = new FakeUiKit();
    FakeUiKit kitB = new FakeUiKit();
    kitA.setViewport(400, 600, Insets.ZERO, 1f);
    kitB.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kitA, "Play");
    seedAllText(kitB, "Other");
    VBox menu = kitA.vbox("menu");
    Button local = kitA.button("play", "Play");
    menu.add(local);
    Button foreign = kitB.button("other", "Other");

    EngineException thrown = assertThrows(EngineException.class, () -> menu.add(foreign));
    assertTrue(
        thrown.getMessage() != null && thrown.getMessage().toLowerCase().contains("session"),
        "foreign add should fail closed: " + thrown.getMessage());

    kitA.layout();
    kitB.layout();
    assertNotNull(local.bounds(), "local child stays in kit A");
    assertNotNull(foreign.bounds(), "foreign node stays a root on kit B");
    assertEquals(0f, foreign.bounds().x, 40f);
    UiHit hitLocal = kitA.hit(local.bounds().centerX(), local.bounds().centerY());
    assertEquals("play", hitLocal.id());
  }

  @Test
  void secondRootPanelThrowsAndLeavesTheFirstPanel() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    Panel first = kit.panel("hud");

    EngineException thrown = assertThrows(EngineException.class, () -> kit.panel("other"));
    assertTrue(
        thrown.getMessage() != null && thrown.getMessage().toLowerCase().contains("panel"),
        "second root Panel should fail closed: " + thrown.getMessage());

    kit.layout();
    assertNotNull(first.bounds(), "first root Panel stays in the tree");
    assertEquals(40f, first.bounds().height, 0.01f, "first Panel keeps the HUD band");
  }

  @Test
  void secondModalThrowsAndLeavesTheFirstModal() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    ModalOverlay first = kit.modalOverlay("settings");

    EngineException thrown = assertThrows(EngineException.class, () -> kit.modalOverlay("other"));
    assertTrue(
        thrown.getMessage() != null && thrown.getMessage().toLowerCase().contains("modal"),
        "second Modal should fail closed: " + thrown.getMessage());

    kit.layout();
    assertNotNull(first.bounds(), "first Modal stays in the tree");
  }

  @Test
  void nestedPanelLaysOutAButtonInsidePad() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Play");
    VBox menu = kit.vbox("menu");
    Panel card = kit.panel("card").pad(8f);
    Button play = kit.button("play", "Play");
    card.add(play);
    menu.add(card);
    kit.layout();

    assertNotNull(card.bounds(), "nested Panel must receive bounds");
    assertNotNull(play.bounds(), "nested Panel must lay out its Button");
    assertEquals(card.bounds().x + 8f, play.bounds().x, 0.01f, "pad insets the Button from the card");
    assertEquals(card.bounds().y + 8f, play.bounds().y, 0.01f, "pad insets the Button from the card");
    assertTrue(
        play.bounds().y + play.bounds().height <= card.bounds().y + card.bounds().height + 0.01f,
        "Button stays inside the padded card");
  }

  @Test
  void nestedPanelHitReachesTheNestedButton() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Play");
    VBox menu = kit.vbox("menu");
    Panel card = kit.panel("card").pad(8f);
    Button play = kit.button("play", "Play");
    card.add(play);
    menu.add(card);
    kit.focusScope().add(play);
    kit.layout();

    UiHit hit = kit.hit(play.bounds().centerX(), play.bounds().centerY());
    assertEquals("play", hit.id());
    assertTrue(hit.activated());
  }

  @Test
  void nestedPanelPaintsCardAndNestedButton() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Play");
    VBox menu = kit.vbox("menu");
    Panel card = kit.panel("card").pad(8f);
    Button play = kit.button("play", "Play");
    card.add(play);
    menu.add(card);
    kit.layout();
    kit.clearCommands();

    FakeUi ui = new FakeUi();
    ui.putFont("fonts/hud.fnt");
    Font font = ui.createFont("fonts/hud.fnt");
    kit.draw(new FakeDraw2D(), font);

    assertTrue(containsDraw(kit.commands(), FakeUiKit.Command.Kind.DRAW_PANEL, "card"));
    assertTrue(containsDraw(kit.commands(), FakeUiKit.Command.Kind.DRAW_BUTTON, "play"));
  }

  @Test
  void nestedPanelIsNotASilentGapInAVBox() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Play", "Next");
    VBox menu = kit.vbox("menu");
    Panel card = kit.panel("card").pad(8f);
    card.add(kit.button("play", "Play"));
    Button next = kit.button("next", "Next");
    menu.add(card);
    menu.add(next);
    kit.layout();

    assertNotNull(card.bounds());
    assertNotNull(next.bounds());
    assertTrue(
        next.bounds().y >= card.bounds().y + card.bounds().height - 0.01f,
        "sibling after nested Panel must sit below the card, not in a silent gap");
  }

  @Test
  void nestedPanelKeepsPanelLabelAndAllowsARootHudPanel() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Card", "Title");
    VBox menu = kit.vbox("menu");
    Panel card = kit.panel("card").pad(4f);
    Label cardLabel = card.label("card-title", "Card");
    menu.add(card);
    Panel hud = kit.panel("hud").pad(8f);
    Label title = hud.label("title", "Title");
    kit.layout();

    assertNotNull(cardLabel.bounds(), "nested panel.label still lays out");
    assertEquals(40f, hud.bounds().height, 0.01f, "root undocked Panel keeps the HUD band");
    assertEquals(hud.bounds().x + 8f, title.bounds().x, 0.01f);
    assertEquals(hud.bounds().y + 8f, title.bounds().y, 0.01f);
  }

  @Test
  void foreignAddOnPanelThrowsAndLeavesTheTreeUnchanged() {
    FakeUiKit kitA = new FakeUiKit();
    FakeUiKit kitB = new FakeUiKit();
    kitA.setViewport(400, 600, Insets.ZERO, 1f);
    kitB.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kitB, "Other");
    VBox menu = kitA.vbox("menu");
    Panel card = kitA.panel("card");
    menu.add(card);
    Button foreign = kitB.button("other", "Other");

    EngineException thrown = assertThrows(EngineException.class, () -> card.add(foreign));
    assertTrue(
        thrown.getMessage() != null && thrown.getMessage().toLowerCase().contains("session"),
        "foreign Panel add should fail closed: " + thrown.getMessage());

    kitA.layout();
    kitB.layout();
    assertNotNull(card.bounds());
    assertNotNull(foreign.bounds(), "foreign node stays a root on kit B");
  }

  @Test
  void rootPanelAddLaysOutAButtonInsideTheHudBand() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Go");
    Panel hud = kit.panel("hud").pad(4f);
    Button go = kit.button("go", "Go");
    hud.add(go);
    kit.layout();

    assertEquals(40f, hud.bounds().height, 0.01f, "root undocked Panel keeps the HUD band");
    assertNotNull(go.bounds(), "root Panel.add must lay out the Button");
    assertEquals(hud.bounds().x + 4f, go.bounds().x, 0.01f);
    assertEquals(hud.bounds().y + 4f, go.bounds().y, 0.01f);
  }
}
