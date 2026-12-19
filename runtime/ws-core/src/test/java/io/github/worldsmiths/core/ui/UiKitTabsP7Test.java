package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.FakeDraw2D;
import io.github.worldsmiths.core.FakeUi;
import io.github.worldsmiths.core.Font;
import java.util.List;
import org.junit.jupiter.api.Test;

/** P7: Tabs show one page and switch without rebuilding the screen. */
class UiKitTabsP7Test {

  private static void seedAllText(FakeUiKit kit, String... texts) {
    for (String t : texts) {
      kit.seedMeasureAdvance(t, Math.max(UiSession.MIN_HIT, t.length() * 8f));
    }
  }

  @Test
  void tabsLayOutBarAndOnePageAndFakeRecordsDrawTabs() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Audio", "Video", "Mute", "VSync");
    Tabs tabs = kit.tabs("settings-tabs");
    VBox audio = kit.vbox("audio-page");
    audio.add(kit.button("mute", "Mute"));
    VBox video = kit.vbox("video-page");
    video.add(kit.button("vsync", "VSync"));
    tabs.tab("audio", "Audio").page("audio", audio);
    tabs.tab("video", "Video").page("video", video);
    kit.layout();

    assertNotNull(tabs.bounds(), "tabs receive bounds");
    assertEquals("audio", tabs.selectedId());
    assertTrue(audio.visible());
    assertFalse(video.visible(), "inactive page is hidden");
    assertNotNull(audio.bounds());
    assertNull(video.bounds(), "inactive page is not laid out");

    kit.clearCommands();
    FakeUi ui = new FakeUi();
    ui.putFont("fonts/hud.fnt");
    Font font = ui.createFont("fonts/hud.fnt");
    kit.draw(new FakeDraw2D(), font);
    assertTrue(containsDraw(kit.commands(), FakeUiKit.Command.Kind.DRAW_TABS, "settings-tabs"));
  }

  @Test
  void selectingSecondTabShowsOnlyThatPageWithoutClearingTheScreen() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Audio", "Video", "Mute", "VSync");
    Tabs tabs = kit.tabs("settings-tabs");
    VBox audio = kit.vbox("audio-page");
    Button mute = kit.button("mute", "Mute");
    audio.add(mute);
    VBox video = kit.vbox("video-page");
    Button vsync = kit.button("vsync", "VSync");
    video.add(vsync);
    tabs.tab("audio", "Audio").page("audio", audio);
    tabs.tab("video", "Video").page("video", video);
    kit.layout();

    kit.clearCommands();
    tabs.selected("video");
    kit.layout();

    assertEquals("video", tabs.selectedId());
    assertFalse(audio.visible());
    assertTrue(video.visible());
    assertNull(mute.bounds(), "hidden page control is not laid out");
    assertNotNull(vsync.bounds());
    assertFalse(containsDispose(kit.commands()), "switching tabs must not clear() the screen");
    assertNotNull(kit.focusScope().focusedId());
    assertFalse(
        "mute".equals(kit.focusScope().focusedId()),
        "focus is not left on a control from the hidden page");
  }

  @Test
  void focusingHiddenPageControlThenSwitchingMovesFocusOffThatPage() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Audio", "Video", "Mute", "VSync");
    Tabs tabs = kit.tabs("settings-tabs");
    VBox audio = kit.vbox("audio-page");
    audio.add(kit.button("mute", "Mute"));
    VBox video = kit.vbox("video-page");
    video.add(kit.button("vsync", "VSync"));
    tabs.tab("audio", "Audio").page("audio", audio);
    tabs.tab("video", "Video").page("video", video);
    kit.layout();

    kit.focusScope().focus("mute");
    assertEquals("mute", kit.focusScope().focusedId());
    tabs.selected("video");
    kit.layout();
    assertFalse("mute".equals(kit.focusScope().focusedId()));
    assertTrue(
        "video".equals(kit.focusScope().focusedId())
            || "vsync".equals(kit.focusScope().focusedId())
            || "audio".equals(kit.focusScope().focusedId()));
  }

  @Test
  void tabsWithOnePageLayoutSucceeds() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Only", "Go");
    Tabs tabs = kit.tabs("solo");
    VBox page = kit.vbox("only-page");
    page.add(kit.button("go", "Go"));
    tabs.tab("only", "Only").page("only", page);
    kit.layout();
    assertNotNull(tabs.bounds());
    assertEquals("only", tabs.selectedId());
    assertTrue(page.visible());
  }

  @Test
  void duplicateTabIdThrows() {
    FakeUiKit kit = new FakeUiKit();
    Tabs tabs = kit.tabs("settings-tabs");
    tabs.tab("audio", "Audio");
    EngineException thrown = assertThrows(EngineException.class, () -> tabs.tab("audio", "Audio"));
    assertTrue(thrown.getMessage() != null && thrown.getMessage().toLowerCase().contains("duplicate"));
  }

  @Test
  void foreignPageThrowsAndLeavesTreeUnchanged() {
    FakeUiKit kit = new FakeUiKit();
    FakeUiKit other = new FakeUiKit();
    Tabs tabs = kit.tabs("settings-tabs");
    tabs.tab("audio", "Audio");
    VBox foreign = other.vbox("foreign-page");
    EngineException thrown =
        assertThrows(EngineException.class, () -> tabs.page("audio", foreign));
    assertTrue(thrown.getMessage() != null && thrown.getMessage().toLowerCase().contains("session"));
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Audio");
    kit.layout();
    assertEquals("audio", tabs.selectedId());
  }

  private static boolean containsDispose(List<FakeUiKit.Command> commands) {
    for (FakeUiKit.Command cmd : commands) {
      if (cmd.kind == FakeUiKit.Command.Kind.DISPOSE) {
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
}
