package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.FakeActions;
import io.github.worldsmiths.core.FakeDraw2D;
import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.FakeUi;
import io.github.worldsmiths.core.Font;
import io.github.worldsmiths.core.Key;
import io.github.worldsmiths.core.PadButton;
import java.util.List;
import org.junit.jupiter.api.Test;

/** P5: modal content host, visibility, focus trap, and cancel-dismiss. */
class UiKitModalP5Test {

  private static void seedAllText(FakeUiKit kit, String... texts) {
    for (String t : texts) {
      kit.seedMeasureAdvance(t, Math.max(UiSession.MIN_HIT, t.length() * 8f));
    }
  }

  @Test
  void modalAddHostsABodyLaidOutInsideTheDialog() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Play", "Music");
    VBox menu = kit.vbox("menu");
    Button play = kit.button("play", "Play");
    menu.add(play);
    ModalOverlay modal = kit.modalOverlay("settings");
    VBox body = kit.vbox("settings-rows");
    Button music = kit.button("music", "Music");
    body.add(music);
    modal.add(body);
    kit.layout();

    assertNotNull(modal.bounds(), "modal dialog receives bounds");
    assertNotNull(body.bounds(), "modal body is laid out");
    assertNotNull(music.bounds(), "hosted body child is laid out");
    assertTrue(
        modal.bounds().contains(music.bounds().centerX(), music.bounds().centerY()),
        "hosted control sits inside the dialog");
    UiHit hit = kit.hit(music.bounds().centerX(), music.bounds().centerY());
    assertEquals("music", hit.id());
    assertTrue(hit.activated());
  }

  @Test
  void underlayClickOutsideTheDialogDoesNotActivateMenuControls() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Play", "Music");
    VBox menu = kit.vbox("menu");
    Button play = kit.button("play", "Play");
    menu.add(play);
    ModalOverlay modal = kit.modalOverlay("settings");
    VBox body = kit.vbox("settings-rows");
    body.add(kit.button("music", "Music"));
    modal.add(body);
    kit.layout();

    assertNotNull(play.bounds());
    assertFalse(
        modal.bounds().contains(play.bounds().centerX(), play.bounds().centerY()),
        "test requires Play outside the dialog card");
    UiHit hit = kit.hit(play.bounds().centerX(), play.bounds().centerY());
    assertFalse(hit.activated() && "play".equals(hit.id()), "underlay Play must not activate");
    assertEquals("settings", hit.id());
    assertFalse(hit.activated());
  }

  @Test
  void layoutAutoCollectsFocusWithoutAuthorAdd() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Play", "Settings");
    VBox menu = kit.vbox("menu");
    Button play = kit.button("play", "Play");
    Button settings = kit.button("settings", "Settings");
    menu.add(play);
    menu.add(settings);
    kit.layout();

    assertEquals("play", kit.focusScope().focusedId());
    kit.focusScope().focusNext();
    assertEquals("settings", kit.focusScope().focusedId());
  }

  @Test
  void tabStaysInsideTheDialogAndWraps() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Play", "Music", "Hints", "OK");
    VBox menu = kit.vbox("menu");
    Button play = kit.button("play", "Play");
    menu.add(play);
    ModalOverlay modal = kit.modalOverlay("settings");
    VBox body = kit.vbox("settings-rows");
    Button music = kit.button("music", "Music");
    Button hints = kit.button("hints", "Hints");
    body.add(music);
    body.add(hints);
    modal.add(body);
    modal.dismiss("ok", "OK");
    kit.layout();

    FocusScope focus = kit.focusScope();
    assertEquals("music", focus.focusedId());
    focus.focusNext();
    assertEquals("hints", focus.focusedId());
    focus.focusNext();
    assertEquals("ok", focus.focusedId());
    focus.focusNext();
    assertEquals("music", focus.focusedId(), "Tab wraps inside the dialog");
  }

  @Test
  void hiddenNodeIsSkippedByLayoutHitDrawAndFocus() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Play", "Settings");
    VBox menu = kit.vbox("menu");
    Button play = kit.button("play", "Play");
    Button settings = kit.button("settings", "Settings");
    menu.add(play);
    menu.add(settings);
    kit.layout();
    UiBounds playBounds = play.bounds();
    assertNotNull(playBounds);
    play.visible(false);
    kit.layout();

    assertEquals(null, play.bounds(), "hidden node is not laid out");
    assertNotNull(settings.bounds());
    UiHit hiddenHit = kit.hit(playBounds.centerX(), playBounds.centerY());
    assertFalse(
        hiddenHit.activated() && "play".equals(hiddenHit.id()),
        "hit on hidden Play bounds must not activate Play");
    assertEquals("settings", kit.focusScope().focusedId());
    kit.focusScope().focusNext();
    assertEquals("settings", kit.focusScope().focusedId(), "Tab skips hidden Play");

    kit.clearCommands();
    FakeUi ui = new FakeUi();
    ui.putFont("fonts/hud.fnt");
    Font font = ui.createFont("fonts/hud.fnt");
    kit.draw(new FakeDraw2D(), font);
    assertFalse(containsDraw(kit.commands(), FakeUiKit.Command.Kind.DRAW_BUTTON, "play"));
    assertTrue(containsDraw(kit.commands(), FakeUiKit.Command.Kind.DRAW_BUTTON, "settings"));
  }

  @Test
  void hiddenUnderlayStaysUnclickableWhileModalCaptures() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Play", "Music");
    VBox menu = kit.vbox("menu");
    Button play = kit.button("play", "Play");
    menu.add(play);
    ModalOverlay modal = kit.modalOverlay("settings");
    modal.add(kit.button("music", "Music"));
    kit.layout();
    play.visible(false);
    kit.layout();

    UiHit hit = kit.hit(20f, 20f);
    assertEquals("settings", hit.id());
    assertFalse(hit.activated());
  }

  @Test
  void focusByIdFailsClosedOnUnknownOrHiddenIds() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Play", "Settings");
    VBox menu = kit.vbox("menu");
    Button play = kit.button("play", "Play");
    Button settings = kit.button("settings", "Settings");
    menu.add(play);
    menu.add(settings);
    kit.layout();
    kit.focusScope().focus("settings");
    assertEquals("settings", kit.focusScope().focusedId());

    EngineException unknown =
        assertThrows(EngineException.class, () -> kit.focusScope().focus("missing"));
    assertTrue(unknown.getMessage() != null && unknown.getMessage().toLowerCase().contains("unknown"));
    assertEquals("settings", kit.focusScope().focusedId());

    play.visible(false);
    kit.layout();
    EngineException hidden =
        assertThrows(EngineException.class, () -> kit.focusScope().focus("play"));
    assertTrue(hidden.getMessage() != null && hidden.getMessage().toLowerCase().contains("hidden"));
    assertEquals("settings", kit.focusScope().focusedId());
  }

  @Test
  void focusScopeAddReordersTheCollectedRing() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "A", "B");
    VBox menu = kit.vbox("menu");
    Button a = kit.button("a", "A");
    Button b = kit.button("b", "B");
    menu.add(a);
    menu.add(b);
    kit.layout();
    assertEquals("a", kit.focusScope().focusedId());

    kit.focusScope().add(b);
    kit.focusScope().add(a);
    kit.layout();
    assertEquals("b", kit.focusScope().focusedId());
    kit.focusScope().focusNext();
    assertEquals("a", kit.focusScope().focusedId());
  }

  @Test
  void updateDismissesModalOnEscapeBackAndPadB() {
    assertDismissedBy(Key.ESCAPE, null);
    assertDismissedBy(Key.BACK, null);
    assertDismissedBy(null, PadButton.B);
  }

  @Test
  void dismissOnCancelFalseLeavesTheModalOpen() {
    FakeEngineServices services = new FakeEngineServices();
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Music");
    ModalOverlay modal = kit.modalOverlay("settings");
    modal.dismissOnCancel(false);
    modal.add(kit.button("music", "Music"));
    kit.layout();

    FakeActions actions = services.actions();
    actions.setKeyDown(Key.ESCAPE, true);
    actions.tick();
    kit.update(services.input(), actions);
    kit.layout();
    assertNotNull(modal.bounds(), "opt-out keeps the dialog");
    assertTrue(modal.visible());
  }

  @Test
  void containerRemoveUnparentsAndDisposesTheSubtree() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Play", "Settings");
    VBox menu = kit.vbox("menu");
    Button play = kit.button("play", "Play");
    Button settings = kit.button("settings", "Settings");
    menu.add(play);
    menu.add(settings);
    kit.layout();

    kit.clearCommands();
    menu.remove(play);
    assertTrue(containsKind(kit.commands(), FakeUiKit.Command.Kind.DISPOSE, "play"));
    kit.layout();
    assertEquals(null, play.bounds());
    assertNotNull(settings.bounds());
    EngineException thrown = assertThrows(EngineException.class, () -> menu.add(play));
    assertTrue(thrown.getMessage() != null);
    kit.clear();
    assertTrue(containsKind(kit.commands(), FakeUiKit.Command.Kind.DISPOSE, "settings"));
  }

  @Test
  void nestedModalThrowsInsteadOfSkippingSilently() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Next");
    VBox menu = kit.vbox("menu");
    ModalOverlay nested = kit.modalOverlay("nested");
    EngineException thrown = assertThrows(EngineException.class, () -> menu.add(nested));
    assertTrue(
        thrown.getMessage() != null && thrown.getMessage().toLowerCase().contains("modal"),
        "nested Modal should fail closed: " + thrown.getMessage());
    Button next = kit.button("next", "Next");
    menu.add(next);
    kit.layout();
    assertNotNull(next.bounds());
  }

  private static void assertDismissedBy(Key key, PadButton pad) {
    FakeEngineServices services = new FakeEngineServices();
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Play", "Music");
    VBox menu = kit.vbox("menu");
    menu.add(kit.button("play", "Play"));
    ModalOverlay modal = kit.modalOverlay("settings");
    modal.add(kit.button("music", "Music"));
    kit.layout();

    FakeActions actions = services.actions();
    if (key != null) {
      actions.setKeyDown(key, true);
    }
    if (pad != null) {
      actions.setPadButtonDown(pad, true);
    }
    actions.tick();
    UiHit hit = kit.update(services.input(), actions);
    assertEquals("settings", hit.id());
    assertTrue(hit.activated());
    assertFalse(modal.visible(), "cancel dismiss hides the dialog");
    kit.layout();
    assertEquals("play", kit.hit(kitHitX(kit, "play"), kitHitY(kit, "play")).id());
  }

  private static float kitHitX(FakeUiKit kit, String id) {
    for (FakeUiKit.Command cmd : kit.commands()) {
      if (cmd.kind == FakeUiKit.Command.Kind.LAYOUT && id.equals(cmd.id)) {
        return cmd.x + cmd.width * 0.5f;
      }
    }
    throw new AssertionError("missing layout for " + id);
  }

  private static float kitHitY(FakeUiKit kit, String id) {
    for (FakeUiKit.Command cmd : kit.commands()) {
      if (cmd.kind == FakeUiKit.Command.Kind.LAYOUT && id.equals(cmd.id)) {
        return cmd.y + cmd.height * 0.5f;
      }
    }
    throw new AssertionError("missing layout for " + id);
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

  private static boolean containsKind(
      List<FakeUiKit.Command> commands, FakeUiKit.Command.Kind kind, String id) {
    for (FakeUiKit.Command cmd : commands) {
      if (cmd.kind == kind && id.equals(cmd.id)) {
        return true;
      }
    }
    return false;
  }
}
