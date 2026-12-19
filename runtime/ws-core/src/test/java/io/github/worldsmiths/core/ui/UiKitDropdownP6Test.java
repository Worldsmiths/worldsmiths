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
import io.github.worldsmiths.core.FakeLocalization;
import io.github.worldsmiths.core.FakeUi;
import io.github.worldsmiths.core.Font;
import io.github.worldsmiths.core.Key;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** P6: dropdown closed field, overlay popup, pick, and nested cancel. */
class UiKitDropdownP6Test {

  private static void seedAllText(FakeUiKit kit, String... texts) {
    for (String t : texts) {
      kit.seedMeasureAdvance(t, Math.max(UiSession.MIN_HIT, t.length() * 8f));
    }
  }

  @Test
  void closedDropdownLaysOutAndFakeRecordsDrawDropdown() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Easy", "Hard");
    Dropdown difficulty = kit.dropdown("difficulty");
    difficulty.item("easy", "Easy").item("hard", "Hard").selected("easy");
    kit.layout();

    assertNotNull(difficulty.bounds(), "closed dropdown receives bounds");
    assertEquals("easy", difficulty.selectedId());
    assertEquals("Easy", difficulty.selected());
    assertFalse(difficulty.open());

    kit.clearCommands();
    FakeUi ui = new FakeUi();
    ui.putFont("fonts/hud.fnt");
    Font font = ui.createFont("fonts/hud.fnt");
    kit.draw(new FakeDraw2D(), font);
    assertTrue(containsDraw(kit.commands(), FakeUiKit.Command.Kind.DRAW_DROPDOWN, "difficulty"));
  }

  @Test
  void pickingHardWritesSelectedIdAndClosedFieldShowsHard() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Easy", "Hard");
    Dropdown difficulty = kit.dropdown("difficulty");
    difficulty.item("easy", "Easy").item("hard", "Hard").selected("easy");
    kit.layout();

    kit.hit(difficulty.bounds().centerX(), difficulty.bounds().centerY());
    kit.layout();
    assertTrue(difficulty.open(), "click on the closed field opens the popup");

    UiBounds hard = itemBounds(kit, "hard");
    UiHit pick = kit.hit(hard.centerX(), hard.centerY());
    assertEquals("hard", pick.id());
    assertTrue(pick.activated());
    assertEquals("hard", difficulty.selectedId());
    assertEquals("Hard", difficulty.selected());
    assertFalse(difficulty.open(), "pick closes the popup");
  }

  @Test
  void popupHitDoesNotReachUnderlay() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Play", "Easy", "Hard");
    VBox menu = kit.vbox("menu");
    Button play = kit.button("play", "Play");
    menu.add(play);
    Dropdown difficulty = kit.dropdown("difficulty");
    difficulty.item("easy", "Easy").item("hard", "Hard").selected("easy");
    menu.add(difficulty);
    kit.layout();

    kit.hit(difficulty.bounds().centerX(), difficulty.bounds().centerY());
    kit.layout();
    UiHit under = kit.hit(play.bounds().centerX(), play.bounds().centerY());
    assertFalse(under.activated() && "play".equals(under.id()), "popup must capture underlay hits");
  }

  @Test
  void cancelAndOutsideClickCloseThePopup() {
    FakeEngineServices services = new FakeEngineServices();
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Easy", "Hard");
    Dropdown difficulty = kit.dropdown("difficulty");
    difficulty.item("easy", "Easy").item("hard", "Hard").selected("easy");
    kit.layout();

    kit.hit(difficulty.bounds().centerX(), difficulty.bounds().centerY());
    kit.layout();
    assertTrue(difficulty.open());

    FakeActions actions = services.actions();
    actions.setKeyDown(Key.ESCAPE, true);
    actions.tick();
    kit.update(services.input(), actions);
    assertFalse(difficulty.open(), "cancel closes the popup");
    assertEquals("easy", difficulty.selectedId(), "cancel does not change selection");

    kit.layout();
    kit.hit(difficulty.bounds().centerX(), difficulty.bounds().centerY());
    kit.layout();
    assertTrue(difficulty.open());
    UiHit outside = kit.hit(4f, 4f);
    assertFalse(outside.activated() && "play".equals(outside.id()));
    assertFalse(difficulty.open(), "outside click closes the popup");
  }

  @Test
  void emptyDropdownOpensAnEmptyPopupAndCancelClosesIt() {
    FakeEngineServices services = new FakeEngineServices();
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    Dropdown empty = kit.dropdown("empty");
    kit.layout();
    assertNotNull(empty.bounds(), "empty dropdown still lays out");

    kit.hit(empty.bounds().centerX(), empty.bounds().centerY());
    kit.layout();
    assertTrue(empty.open(), "empty dropdown opens an empty popup");

    FakeActions actions = services.actions();
    actions.setKeyDown(Key.ESCAPE, true);
    actions.tick();
    kit.update(services.input(), actions);
    assertFalse(empty.open());
  }

  @Test
  void firstCancelPopsDropdownPopupAndSecondCancelPopsModal() {
    FakeEngineServices services = new FakeEngineServices();
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Play", "Easy", "Hard", "Music");
    VBox menu = kit.vbox("menu");
    menu.add(kit.button("play", "Play"));
    ModalOverlay modal = kit.modalOverlay("settings");
    VBox body = kit.vbox("settings-rows");
    Dropdown difficulty = kit.dropdown("difficulty");
    difficulty.item("easy", "Easy").item("hard", "Hard").selected("easy");
    body.add(difficulty);
    body.add(kit.button("music", "Music"));
    modal.add(body);
    kit.layout();

    kit.focusScope().focus("difficulty");
    kit.focusScope().activateFocused();
    kit.layout();
    assertTrue(difficulty.open());
    assertTrue(modal.visible());

    FakeActions actions = services.actions();
    actions.setKeyDown(Key.ESCAPE, true);
    actions.tick();
    UiHit first = kit.update(services.input(), actions);
    assertTrue(first.activated());
    assertFalse(difficulty.open(), "first cancel pops only the popup");
    assertTrue(modal.visible(), "modal stays open after first cancel");

    actions.setKeyDown(Key.ESCAPE, false);
    actions.tick();
    actions.setKeyDown(Key.ESCAPE, true);
    actions.tick();
    UiHit second = kit.update(services.input(), actions);
    assertEquals("settings", second.id());
    assertTrue(second.activated());
    assertFalse(modal.visible(), "second cancel pops the modal");
  }

  @Test
  void duplicateDropdownItemIdThrows() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    Dropdown difficulty = kit.dropdown("difficulty");
    difficulty.item("easy", "Easy");
    EngineException thrown =
        assertThrows(EngineException.class, () -> difficulty.item("easy", "Easy"));
    assertTrue(thrown.getMessage() != null && thrown.getMessage().toLowerCase().contains("duplicate"));
  }

  @Test
  void dropdownKeyRefreshesItemText() {
    FakeEngineServices services = new FakeEngineServices();
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "Easy", "Hard", "Facil", "Dificil", "Difficulty", "Dificultad");
    Dropdown difficulty = kit.dropdownKey("difficulty", "settings.difficulty");
    difficulty.itemKey("easy", "diff.easy").itemKey("hard", "diff.hard").selected("easy");
    FakeLocalization loc = services.localization();
    Map<String, String> en = new HashMap<String, String>();
    en.put("settings.difficulty", "Difficulty");
    en.put("diff.easy", "Easy");
    en.put("diff.hard", "Hard");
    loc.putTable("en", en);
    loc.setLocale("en");
    kit.refreshLocalized(loc);
    kit.layout();
    assertEquals("Easy", difficulty.selected());

    Map<String, String> es = new HashMap<String, String>();
    es.put("settings.difficulty", "Dificultad");
    es.put("diff.easy", "Facil");
    es.put("diff.hard", "Dificil");
    loc.putTable("es", es);
    loc.setLocale("es");
    kit.refreshLocalized(loc);
    assertEquals("Facil", difficulty.selected());
  }

  private static UiBounds itemBounds(FakeUiKit kit, String id) {
    for (int i = kit.commands().size() - 1; i >= 0; i--) {
      FakeUiKit.Command cmd = kit.commands().get(i);
      if (cmd.kind == FakeUiKit.Command.Kind.LAYOUT && id.equals(cmd.id)) {
        return new UiBounds(cmd.x, cmd.y, cmd.width, cmd.height);
      }
    }
    throw new AssertionError("missing layout for item " + id);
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
