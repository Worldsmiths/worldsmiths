package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import io.github.worldsmiths.core.EngineException;
import org.junit.jupiter.api.Test;

/** Fake honesty matrix for Grid pack, gap/pad/cellSize, spatial focus, and insets. */
class GridHonestyTest {

  private static void seedAllText(FakeUiKit kit, String... texts) {
    for (String t : texts) {
      kit.seedMeasureAdvance(t, Math.max(UiSession.MIN_HIT, t.length() * 8f));
    }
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

  private static boolean overlaps(UiBounds a, UiBounds b) {
    return a.x < b.x + b.width
        && a.x + a.width > b.x
        && a.y < b.y + b.height
        && a.y + a.height > b.y;
  }

  @Test
  void packsSixChildrenInThreeColumnsAsTwoByThreeNonOverlappingCells() {
    FakeUiKit kit = new FakeUiKit();
    kit.setTheme(Theme.defaults());
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "A", "B", "C", "D", "E", "F");

    Grid grid = kit.grid("inv").columns(3);
    Button a = kit.button("a", "A");
    Button b = kit.button("b", "B");
    Button c = kit.button("c", "C");
    Button d = kit.button("d", "D");
    Button e = kit.button("e", "E");
    Button f = kit.button("f", "F");
    grid.add(a).add(b).add(c).add(d).add(e).add(f);
    FocusScope focus = kit.focusScope();
    focus.add(a);
    focus.add(b);
    focus.add(c);
    focus.add(d);
    focus.add(e);
    focus.add(f);
    kit.layout();

    assertTrue(
        containsCreate(kit.commands(), "inv", UiLeafType.GRID),
        "Fake CREATE must record leaf type GRID");

    UiBounds[] cells = {
      a.bounds(), b.bounds(), c.bounds(), d.bounds(), e.bounds(), f.bounds()
    };
    for (UiBounds cell : cells) {
      assertNotNull(cell);
    }

    // Row-major 2×3: a b c / d e f
    assertEquals(a.bounds().y, b.bounds().y, 0.01f, "row0 shares y");
    assertEquals(b.bounds().y, c.bounds().y, 0.01f, "row0 shares y");
    assertEquals(d.bounds().y, e.bounds().y, 0.01f, "row1 shares y");
    assertEquals(e.bounds().y, f.bounds().y, 0.01f, "row1 shares y");
    assertTrue(d.bounds().y >= a.bounds().y + a.bounds().height - 0.01f, "row1 below row0");

    assertEquals(a.bounds().x, d.bounds().x, 0.01f, "col0 shares x");
    assertEquals(b.bounds().x, e.bounds().x, 0.01f, "col1 shares x");
    assertEquals(c.bounds().x, f.bounds().x, 0.01f, "col2 shares x");
    assertTrue(b.bounds().x >= a.bounds().x + a.bounds().width - 0.01f, "col1 right of col0");
    assertTrue(c.bounds().x >= b.bounds().x + b.bounds().width - 0.01f, "col2 right of col1");

    for (int i = 0; i < cells.length; i++) {
      for (int j = i + 1; j < cells.length; j++) {
        assertTrue(
            !overlaps(cells[i], cells[j]),
            "cells " + i + " and " + j + " must not overlap");
      }
    }
  }

  @Test
  void columnsUnsetOrLessThanOneThrowEngineException() {
    FakeUiKit kit = new FakeUiKit();
    kit.setTheme(Theme.defaults());
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "A");

    Grid unset = kit.grid("unset");
    unset.add(kit.button("u0", "A"));
    assertThrows(EngineException.class, kit::layout);

    FakeUiKit kit2 = new FakeUiKit();
    assertThrows(EngineException.class, () -> kit2.grid("bad").columns(0));
    assertThrows(EngineException.class, () -> kit2.grid("neg").columns(-1));
  }

  @Test
  void gapAndPadInsetAndSpaceCellsAtUiScaleOne() {
    FakeUiKit kit = new FakeUiKit();
    kit.setTheme(Theme.defaults());
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "A", "B", "C", "D");

    Grid grid = kit.grid("inv").columns(2).gap(8f).pad(4f);
    Button a = kit.button("a", "A");
    Button b = kit.button("b", "B");
    Button c = kit.button("c", "C");
    Button d = kit.button("d", "D");
    grid.add(a).add(b).add(c).add(d);
    kit.layout();

    assertNotNull(grid.bounds());
    assertEquals(grid.bounds().x + 4f, a.bounds().x, 0.01f, "pad insets first cell from left");
    assertEquals(grid.bounds().y + 4f, a.bounds().y, 0.01f, "pad insets first cell from top");
    assertEquals(
        a.bounds().x + a.bounds().width + 8f,
        b.bounds().x,
        0.01f,
        "gap separates columns");
    assertEquals(
        a.bounds().y + a.bounds().height + 8f,
        c.bounds().y,
        0.01f,
        "gap separates rows");
  }

  @Test
  void equalCellSizeProducesEqualCellBounds() {
    FakeUiKit kit = new FakeUiKit();
    kit.setTheme(Theme.defaults());
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "A", "BB", "CCC", "D");

    Grid grid = kit.grid("inv").columns(2).gap(0f).pad(0f).cellSize(64f);
    Button a = kit.button("a", "A");
    Button b = kit.button("b", "BB");
    Button c = kit.button("c", "CCC");
    Button d = kit.button("d", "D");
    grid.add(a).add(b).add(c).add(d);
    kit.layout();

    assertEquals(64f, a.bounds().width, 0.01f);
    assertEquals(64f, a.bounds().height, 0.01f);
    assertEquals(a.bounds().width, b.bounds().width, 0.01f);
    assertEquals(a.bounds().height, b.bounds().height, 0.01f);
    assertEquals(a.bounds().width, c.bounds().width, 0.01f);
    assertEquals(a.bounds().height, c.bounds().height, 0.01f);
    assertEquals(a.bounds().width, d.bounds().width, 0.01f);
    assertEquals(a.bounds().height, d.bounds().height, 0.01f);
  }

  @Test
  void unsetCellSizeUsesMaxNaturalPerTrackNotEqualCells() {
    FakeUiKit kit = new FakeUiKit();
    kit.setTheme(Theme.defaults());
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    // Unequal Fake advances (not length×8): short vs long labels; buttons share short seeds.
    kit.seedMeasureAdvance("Hi", 20f);
    kit.seedMeasureAdvance("WWWWWWWW", 160f);
    kit.seedMeasureAdvance("A", 10f);
    kit.seedMeasureAdvance("B", 10f);

    Grid grid = kit.grid("inv").columns(2).gap(0f).pad(0f);
    Label shortLbl = kit.label("short", "Hi");
    Label longLbl = kit.label("long", "WWWWWWWW");
    Button a = kit.button("a", "A");
    Button b = kit.button("b", "B");
    grid.add(shortLbl).add(longLbl).add(a).add(b);
    kit.layout();

    // Q3: no cellSize → column width = max natural in that column (ragged).
    // col0: max(label "Hi"≈36, button MIN_HIT 48) = 48; col1: max(label≈176, button 48) = 176
    assertEquals(48f, shortLbl.bounds().width, 0.01f, "col0 width is max natural");
    assertEquals(176f, longLbl.bounds().width, 0.01f, "col1 width is max natural");
    assertTrue(
        longLbl.bounds().width > shortLbl.bounds().width + 1f,
        "unequal naturals must yield unequal column widths");
    assertEquals(shortLbl.bounds().width, a.bounds().width, 0.01f, "same column shares track width");
    assertEquals(longLbl.bounds().width, b.bounds().width, 0.01f, "same column shares track width");

    // Row heights also max-natural per track: labels (Fake line height 16) vs buttons (MIN_HIT).
    assertEquals(16f, shortLbl.bounds().height, 0.01f, "row0 height is max label natural");
    assertEquals(16f, longLbl.bounds().height, 0.01f, "row0 height is max label natural");
    assertEquals(UiSession.MIN_HIT, a.bounds().height, 0.01f, "row1 height is max button natural");
    assertEquals(UiSession.MIN_HIT, b.bounds().height, 0.01f, "row1 height is max button natural");
    assertTrue(
        a.bounds().height > shortLbl.bounds().height + 1f,
        "unequal naturals must yield unequal row heights");
  }

  @Test
  void spatialFocusWalksNeighborCellsInRowMajorGrid() {
    FakeUiKit kit = new FakeUiKit();
    kit.setTheme(Theme.defaults());
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "A", "B", "C", "D", "E", "F");

    Grid grid = kit.grid("inv").columns(3);
    Button a = kit.button("a", "A");
    Button b = kit.button("b", "B");
    Button c = kit.button("c", "C");
    Button d = kit.button("d", "D");
    Button e = kit.button("e", "E");
    Button f = kit.button("f", "F");
    grid.add(a).add(b).add(c).add(d).add(e).add(f);
    FocusScope focus = kit.focusScope();
    focus.add(a);
    focus.add(b);
    focus.add(c);
    focus.add(d);
    focus.add(e);
    focus.add(f);
    kit.layout();

    assertEquals("a", focus.focusedId());
    focus.focusRight();
    assertEquals("b", focus.focusedId());
    focus.focusRight();
    assertEquals("c", focus.focusedId());
    focus.focusDown();
    assertEquals("f", focus.focusedId());
    focus.focusLeft();
    assertEquals("e", focus.focusedId());
    focus.focusUp();
    assertEquals("b", focus.focusedId());
  }

  @Test
  void focusedSliderStillConsumesLeftRightForValueSteps() {
    FakeUiKit kit = new FakeUiKit();
    kit.setTheme(Theme.defaults());
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "A", "B");

    Grid grid = kit.grid("inv").columns(2);
    Slider vol = kit.slider("vol").min(0f).max(1f).step(0.25f).value(0.5f);
    Button next = kit.button("next", "A");
    grid.add(vol).add(next);
    FocusScope focus = kit.focusScope();
    focus.add(vol);
    focus.add(next);
    kit.layout();

    assertEquals("vol", focus.focusedId());
    float before = vol.value();
    focus.focusRight();
    assertEquals("vol", focus.focusedId(), "Slider steals right; focus stays");
    assertEquals(before + 0.25f, vol.value(), 0.0001f, "right steps value up");
    focus.focusLeft();
    assertEquals("vol", focus.focusedId(), "Slider steals left; focus stays");
    assertEquals(before, vol.value(), 0.0001f, "left steps value down");
  }

  @Test
  void nonZeroViewportInsetsKeepGridContentInsideInsetArea() {
    FakeUiKit kit = new FakeUiKit();
    Insets safe = new Insets(40, 24, 12, 8);
    kit.setTheme(Theme.defaults());
    kit.setViewport(400, 600, safe, 1f);
    seedAllText(kit, "A", "B", "C", "D");

    Grid grid = kit.grid("inv").columns(2).pad(4f);
    Button a = kit.button("a", "A");
    Button b = kit.button("b", "B");
    Button c = kit.button("c", "C");
    Button d = kit.button("d", "D");
    grid.add(a).add(b).add(c).add(d);
    kit.layout();

    float contentLeft = safe.left;
    float contentTop = safe.top;
    float contentRight = 400f - safe.right;
    float contentBottom = 600f - safe.bottom;

    assertNotNull(grid.bounds());
    assertTrue(grid.bounds().x >= contentLeft - 0.01f, "Grid left stays inside inset content");
    assertTrue(grid.bounds().y >= contentTop - 0.01f, "Grid top stays inside inset content");
    assertTrue(
        grid.bounds().x + grid.bounds().width <= contentRight + 0.01f,
        "Grid right stays inside inset content");
    assertTrue(
        grid.bounds().y + grid.bounds().height <= contentBottom + 0.01f,
        "Grid bottom stays inside inset content");

    UiBounds[] cells = {a.bounds(), b.bounds(), c.bounds(), d.bounds()};
    for (UiBounds cell : cells) {
      assertNotNull(cell);
      assertTrue(cell.x >= contentLeft - 0.01f, "cell stays inside inset content");
      assertTrue(cell.y >= contentTop - 0.01f, "cell stays inside inset content");
      assertTrue(cell.x + cell.width <= contentRight + 0.01f, "cell stays inside inset content");
      assertTrue(cell.y + cell.height <= contentBottom + 0.01f, "cell stays inside inset content");
    }
    assertEquals(grid.bounds().x + 4f, a.bounds().x, 0.01f, "pad still insets from Grid edge");
    assertEquals(grid.bounds().y + 4f, a.bounds().y, 0.01f, "pad still insets from Grid edge");
  }
}
