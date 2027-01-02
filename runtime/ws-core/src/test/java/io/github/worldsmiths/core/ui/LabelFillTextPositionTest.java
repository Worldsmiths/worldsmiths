package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.DrawMode;
import io.github.worldsmiths.core.FakeDraw2D;
import io.github.worldsmiths.core.FakeUi;
import io.github.worldsmiths.core.Font;
import org.junit.jupiter.api.Test;

/**
 * Label skins paint a color fill behind the string. {@link Font#drawString} Y is the top of the
 * text in Draw2D space, so the glyphs must stay inside that fill.
 */
class LabelFillTextPositionTest {

  @Test
  void labelsTextIsGoingOutOfTheColorBackgroundFill() {
    DefaultUiKit kit = new DefaultUiKit();
    kit.setTheme(
        Theme.defaults()
            .withLabelVariation(
                "caption", 0.70f, 0.74f, 0.80f, 1f, 0.16f, 0.16f, 0.20f, 1f)
            .withLabelVariation(
                "banner", 0.98f, 0.92f, 0.52f, 1f, 0.40f, 0.18f, 0.06f, 1f));
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    FakeUi ui = new FakeUi();
    ui.putFont("fonts/hud.fnt");
    Font font = ui.createFont("fonts/hud.fnt");
    kit.bindMeasure(font);

    Label caption = kit.label("caption", "Caption").variation("caption");
    Label banner = kit.label("banner", "Banner").variation("banner");
    VBox box = kit.vbox("labels");
    box.add(caption);
    box.add(banner);
    kit.layout();

    FakeDraw2D draw2d = new FakeDraw2D();
    ui.clear();
    kit.draw(draw2d, font);

    assertTextInsideFill(
        draw2d, ui, caption, "Caption", 0.16f, 0.16f, 0.20f, 1f);
    assertTextInsideFill(
        draw2d, ui, banner, "Banner", 0.40f, 0.18f, 0.06f, 1f);
  }

  private static void assertTextInsideFill(
      FakeDraw2D draw2d,
      FakeUi ui,
      Label label,
      String text,
      float fillR,
      float fillG,
      float fillB,
      float fillA) {
    FakeDraw2D.Command fill = filledRect(draw2d, fillR, fillG, fillB, fillA);
    FakeUi.Command drawn = drawString(ui, text);
    assertNotNull(fill, text + " fill");
    assertNotNull(drawn, text + " DRAW_STRING");
    assertNotNull(label.bounds(), text + " bounds");

    float fillBottom = fill.y1;
    float fillTop = fill.y1 + fill.y2;
    float sizePx = drawn.sizePx;
    // Font.drawString Y is the top of the text; glyphs extend downward by sizePx.
    float textTop = drawn.y;
    float textBottom = drawn.y - sizePx;
    boolean inside =
        textTop <= fillTop + 0.51f && textBottom >= fillBottom - 0.51f;
    assertTrue(
        inside,
        "Labels text is going out of the color background fill: "
            + text
            + " fillY="
            + fillBottom
            + ".."
            + fillTop
            + " textY="
            + textBottom
            + ".."
            + textTop);
  }

  private static FakeDraw2D.Command filledRect(
      FakeDraw2D draw2d, float r, float g, float b, float a) {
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
          && close(cr, r)
          && close(cg, g)
          && close(cb, b)
          && close(ca, a)) {
        return cmd;
      }
    }
    return null;
  }

  private static FakeUi.Command drawString(FakeUi ui, String text) {
    for (FakeUi.Command cmd : ui.commands()) {
      if (cmd.kind == FakeUi.Command.Kind.DRAW_STRING && text.equals(cmd.text)) {
        return cmd;
      }
    }
    return null;
  }

  private static boolean close(float a, float b) {
    return Math.abs(a - b) < 0.0001f;
  }
}
