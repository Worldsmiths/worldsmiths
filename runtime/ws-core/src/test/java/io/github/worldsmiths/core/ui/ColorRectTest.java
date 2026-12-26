package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.Draw2D;
import io.github.worldsmiths.core.DrawMode;
import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.FakeDraw2D;
import io.github.worldsmiths.core.FakeUi;
import io.github.worldsmiths.core.Font;
import java.lang.reflect.Method;
import java.util.List;
import org.junit.jupiter.api.Test;

/** ColorRect fill leaf: required size, live color, RECT/CIRCLE, fail-closed size. */
class ColorRectTest {

  @Test
  void colorRectPaintsFilledRectangleAtRequiredSizeTimesUiScale() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 2f);
    ColorRect fill = kit.colorRect("history-mark").size(24f, 16f).color(0.9f, 0.2f, 0.2f, 1f);

    assertTrue(containsCreate(kit.commands(), "history-mark", UiLeafType.COLOR_RECT));

    kit.layout();

    UiBounds bounds = fill.bounds();
    assertNotNull(bounds);
    assertEquals(48f, bounds.width, 0.01f);
    assertEquals(32f, bounds.height, 0.01f);

    kit.clearCommands();
    FakeDraw2D draw2d = new FakeDraw2D();
    kit.draw(draw2d, hudFont());

    assertTrue(containsKind(kit.commands(), FakeUiKit.Command.Kind.DRAW_COLOR_RECT));
    FakeDraw2D.Command rect = filledRectMatching(draw2d, bounds, 0.9f, 0.2f, 0.2f, 1f);
    assertNotNull(rect, "ColorRect must paint a filled rectangle in the authored color");
    assertEquals(bounds.x, rect.x1, 0.01f);
    assertEquals(600f - bounds.y - bounds.height, rect.y1, 0.01f);
    assertEquals(bounds.width, rect.x2, 0.01f);
    assertEquals(bounds.height, rect.y2, 0.01f);
  }

  @Test
  void unsetColorRectPaintsOpaqueWhite() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    ColorRect fill = kit.colorRect("mark").size(24f, 16f);
    kit.layout();

    FakeDraw2D draw2d = new FakeDraw2D();
    kit.draw(draw2d, hudFont());

    assertNotNull(
        filledRectMatching(draw2d, fill.bounds(), 1f, 1f, 1f, 1f),
        "unset ColorRect color must paint opaque white");
  }

  @Test
  void colorRectColorUpdatesInPlaceWithoutRebuildingTheTree() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    ColorRect fill = kit.colorRect("mark").size(24f, 16f).color(0.9f, 0.2f, 0.2f, 1f);
    kit.layout();

    FakeDraw2D first = new FakeDraw2D();
    kit.draw(first, hudFont());
    assertNotNull(filledRectMatching(first, fill.bounds(), 0.9f, 0.2f, 0.2f, 1f));

    fill.color(0.2f, 0.8f, 0.3f, 1f);
    kit.clearCommands();
    FakeDraw2D second = new FakeDraw2D();
    kit.draw(second, hudFont());

    assertNotNull(
        filledRectMatching(second, fill.bounds(), 0.2f, 0.8f, 0.3f, 1f),
        "second draw must use the new RGBA");
    assertTrue(
        filledRectMatching(second, fill.bounds(), 0.9f, 0.2f, 0.2f, 1f) == null,
        "old color must not remain after the live update");
    assertEquals("mark", fill.id());
    assertTrue(containsKind(kit.commands(), FakeUiKit.Command.Kind.DRAW_COLOR_RECT));
  }

  @Test
  void circleColorRectPaintsADiskWhenWidthEqualsHeight() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    ColorRect disk =
        kit.colorRect("pip").size(8f, 8f).shape(ColorRect.Shape.CIRCLE).color(0.2f, 0.8f, 0.3f, 1f);
    kit.layout();

    UiBounds bounds = disk.bounds();
    assertEquals(8f, bounds.width, 0.01f);
    assertEquals(8f, bounds.height, 0.01f);

    kit.clearCommands();
    FakeDraw2D draw2d = new FakeDraw2D();
    kit.draw(draw2d, hudFont());

    assertTrue(containsKind(kit.commands(), FakeUiKit.Command.Kind.DRAW_COLOR_RECT));
    assertTrue(
        filledRectMatching(draw2d, bounds, 0.2f, 0.8f, 0.3f, 1f) == null,
        "CIRCLE must not paint a single full-size rectangle");
    int positiveStrips = 0;
    float maxStripW = 0f;
    float minPositiveStripW = Float.POSITIVE_INFINITY;
    DrawMode mode = null;
    float cr = Float.NaN;
    float cg = Float.NaN;
    float cb = Float.NaN;
    float ca = Float.NaN;
    for (FakeDraw2D.Command cmd : draw2d.commands()) {
      if (cmd.kind == FakeDraw2D.Command.Kind.COLOR) {
        cr = cmd.r;
        cg = cmd.g;
        cb = cmd.b;
        ca = cmd.alpha;
      } else if (cmd.kind == FakeDraw2D.Command.Kind.BEGIN) {
        mode = cmd.mode;
      } else if (cmd.kind == FakeDraw2D.Command.Kind.END) {
        mode = null;
      } else if (cmd.kind == FakeDraw2D.Command.Kind.RECT
          && mode == DrawMode.FILLED
          && close(cr, 0.2f)
          && close(cg, 0.8f)
          && close(cb, 0.3f)
          && close(ca, 1f)
          && cmd.x2 > 0.5f
          && cmd.y2 > 0.5f) {
        positiveStrips++;
        maxStripW = Math.max(maxStripW, cmd.x2);
        minPositiveStripW = Math.min(minPositiveStripW, cmd.x2);
      }
    }
    assertTrue(positiveStrips > 1, "CIRCLE must emit disk strip geometry");
    assertTrue(maxStripW > minPositiveStripW + 0.5f, "disk strips must be narrower at the poles");
    for (Method method : Draw2D.class.getMethods()) {
      assertTrue(
          !method.getName().toLowerCase().contains("circle"),
          "Draw2D must not expose a public circle method: " + method.getName());
    }
  }

  @Test
  void unsetColorRectSizeFailsClosedWithNoSuccessfulDrawColorRect() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.colorRect("mark");

    EngineException laidOut = assertThrows(EngineException.class, kit::layout);
    assertTrue(laidOut.getMessage().toLowerCase().contains("size"));
    assertFalse(containsKind(kit.commands(), FakeUiKit.Command.Kind.DRAW_COLOR_RECT));

    assertThrows(EngineException.class, () -> kit.draw(new FakeDraw2D(), hudFont()));
    assertFalse(containsKind(kit.commands(), FakeUiKit.Command.Kind.DRAW_COLOR_RECT));
  }

  @Test
  void colorRectSizeRejectsNonFiniteAndNegativeAndKeepsPreviousSize() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    ColorRect fill = kit.colorRect("mark").size(24f, 16f);

    assertThrows(EngineException.class, () -> fill.size(Float.NaN, 16f));
    assertThrows(EngineException.class, () -> fill.size(24f, Float.POSITIVE_INFINITY));
    assertThrows(EngineException.class, () -> fill.size(24f, Float.NEGATIVE_INFINITY));
    assertThrows(EngineException.class, () -> fill.size(-1f, 16f));
    assertThrows(EngineException.class, () -> fill.size(24f, -0.5f));

    kit.layout();
    assertEquals(24f, fill.bounds().width, 0.01f);
    assertEquals(16f, fill.bounds().height, 0.01f);
  }

  @Test
  void colorRectRejectsNonFiniteRgbaAtSetTime() {
    FakeUiKit kit = new FakeUiKit();
    ColorRect fill = kit.colorRect("mark").size(24f, 16f).color(0.9f, 0.2f, 0.2f, 1f);

    assertThrows(EngineException.class, () -> fill.color(Float.NaN, 0.2f, 0.2f, 1f));
    assertThrows(EngineException.class, () -> fill.color(0.9f, Float.POSITIVE_INFINITY, 0.2f, 1f));
    assertThrows(EngineException.class, () -> fill.color(0.9f, 0.2f, Float.NEGATIVE_INFINITY, 1f));
    assertThrows(EngineException.class, () -> fill.color(0.9f, 0.2f, 0.2f, Float.NaN));
  }

  @Test
  void unequalCircleColorRectSizeFailsClosedAtLayout() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.colorRect("pip").size(8f, 16f).shape(ColorRect.Shape.CIRCLE).color(0.2f, 0.8f, 0.3f, 1f);

    EngineException laidOut = assertThrows(EngineException.class, kit::layout);
    assertTrue(laidOut.getMessage().toLowerCase().contains("circle"));

    assertThrows(EngineException.class, () -> kit.draw(new FakeDraw2D(), hudFont()));
    assertFalse(containsKind(kit.commands(), FakeUiKit.Command.Kind.DRAW_COLOR_RECT));
  }

  @Test
  void colorRectHitReturnsItsIdWithoutActivatingOrTakingFocus() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("Play", 48f);
    ColorRect fill = kit.colorRect("mark").size(32f, 32f);
    Button play = kit.button("play", "Play");
    kit.focusScope().add(play);
    kit.layout();

    assertEquals("play", kit.focusScope().focusedId());
    assertFalse(fill instanceof Focusable);
    UiHit hit = kit.hit(fill.bounds().centerX(), fill.bounds().centerY());
    assertEquals("mark", hit.id());
    assertFalse(hit.activated());
    assertEquals("play", kit.focusScope().focusedId());
  }

  private static Font hudFont() {
    FakeUi ui = new FakeUi();
    ui.putFont("fonts/hud.fnt");
    return ui.createFont("fonts/hud.fnt");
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

  private static boolean containsKind(List<FakeUiKit.Command> commands, FakeUiKit.Command.Kind kind) {
    for (FakeUiKit.Command cmd : commands) {
      if (cmd.kind == kind) {
        return true;
      }
    }
    return false;
  }

  private static FakeDraw2D.Command filledRectMatching(
      FakeDraw2D draw2d, UiBounds bounds, float r, float g, float b, float a) {
    DrawMode mode = null;
    float cr = Float.NaN;
    float cg = Float.NaN;
    float cb = Float.NaN;
    float ca = Float.NaN;
    float drawY = 600f - bounds.y - bounds.height;
    for (FakeDraw2D.Command cmd : draw2d.commands()) {
      if (cmd.kind == FakeDraw2D.Command.Kind.COLOR) {
        cr = cmd.r;
        cg = cmd.g;
        cb = cmd.b;
        ca = cmd.alpha;
      } else if (cmd.kind == FakeDraw2D.Command.Kind.BEGIN) {
        mode = cmd.mode;
      } else if (cmd.kind == FakeDraw2D.Command.Kind.END) {
        mode = null;
      } else if (cmd.kind == FakeDraw2D.Command.Kind.RECT
          && mode == DrawMode.FILLED
          && close(cr, r)
          && close(cg, g)
          && close(cb, b)
          && close(ca, a)
          && close(cmd.x1, bounds.x)
          && close(cmd.y1, drawY)
          && close(cmd.x2, bounds.width)
          && close(cmd.y2, bounds.height)) {
        return cmd;
      }
    }
    return null;
  }

  private static boolean close(float a, float b) {
    return Math.abs(a - b) < 0.0001f;
  }
}
