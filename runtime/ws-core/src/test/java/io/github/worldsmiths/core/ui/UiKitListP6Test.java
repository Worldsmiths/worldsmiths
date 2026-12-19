package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.FakeDraw2D;
import io.github.worldsmiths.core.FakeUi;
import io.github.worldsmiths.core.Font;
import org.junit.jupiter.api.Test;

/** P6: vertical single-select list with follow-focus into the viewport. */
class UiKitListP6Test {

  private static void seedAllText(FakeUiKit kit, String... texts) {
    for (String t : texts) {
      kit.seedMeasureAdvance(t, Math.max(UiSession.MIN_HIT, t.length() * 8f));
    }
  }

  @Test
  void listIsVerticalSingleSelectAndFakeRecordsDrawList() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "One", "Two", "Three");
    io.github.worldsmiths.core.ui.List choices = kit.list("choices");
    choices.item("one", "One").item("two", "Two").item("three", "Three");
    kit.layout();

    assertNotNull(choices.bounds());
    assertTrue(choices.followFocus(), "followFocus defaults true");
    UiBounds two = itemBounds(kit, "two");
    UiHit hit = kit.hit(two.centerX(), two.centerY());
    assertEquals("two", hit.id());
    assertTrue(hit.activated());
    assertEquals("two", choices.selectedId());

    kit.clearCommands();
    FakeUi ui = new FakeUi();
    ui.putFont("fonts/hud.fnt");
    Font font = ui.createFont("fonts/hud.fnt");
    kit.draw(new FakeDraw2D(), font);
    assertTrue(containsDraw(kit.commands(), FakeUiKit.Command.Kind.DRAW_LIST, "choices"));
  }

  @Test
  void focusedItemBelowTheFoldScrollsIntoTheListViewport() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "A", "B", "C", "D", "E", "F", "G", "H");
    io.github.worldsmiths.core.ui.List choices = kit.list("choices").viewportHeight(96f);
    choices
        .item("a", "A")
        .item("b", "B")
        .item("c", "C")
        .item("d", "D")
        .item("e", "E")
        .item("f", "F")
        .item("g", "G")
        .item("h", "H");
    kit.layout();

    kit.focusScope().focus("h");
    kit.layout();
    UiBounds viewport = choices.bounds();
    UiBounds focused = itemBounds(kit, "h");
    assertNotNull(viewport);
    assertNotNull(focused);
    assertTrue(
        viewport.overlaps(focused),
        "focused item below the fold must intersect the list viewport");
  }

  @Test
  void duplicateListItemIdThrows() {
    FakeUiKit kit = new FakeUiKit();
    io.github.worldsmiths.core.ui.List choices = kit.list("choices");
    choices.item("one", "One");
    EngineException thrown = assertThrows(EngineException.class, () -> choices.item("one", "One"));
    assertTrue(thrown.getMessage() != null && thrown.getMessage().toLowerCase().contains("duplicate"));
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
      java.util.List<FakeUiKit.Command> commands, FakeUiKit.Command.Kind kind, String id) {
    for (FakeUiKit.Command cmd : commands) {
      if (cmd.kind == kind && id.equals(cmd.id)) {
        return true;
      }
    }
    return false;
  }
}
