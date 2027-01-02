package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.FakeDraw2D;
import io.github.worldsmiths.core.FakeUi;
import io.github.worldsmiths.core.Font;
import org.junit.jupiter.api.Test;

/** Button labels paint with Font Y at the top of the glyphs, so they must sit in the button. */
class ButtonTextPositionTest {

  @Test
  void buttonTextLooksBelowWhereItIsSupposedToBe() {
    DefaultUiKit kit = new DefaultUiKit();
    kit.setTheme(Theme.defaults());
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    FakeUi ui = new FakeUi();
    ui.putFont("fonts/hud.fnt");
    Font font = ui.createFont("fonts/hud.fnt");
    kit.bindMeasure(font);

    Button play = kit.button("play", "Default");
    kit.layout();

    FakeDraw2D draw2d = new FakeDraw2D();
    ui.clear();
    kit.draw(draw2d, font);

    FakeUi.Command drawn = drawString(ui, "Default");
    assertNotNull(drawn, "Default DRAW_STRING");
    assertNotNull(play.bounds(), "button bounds");

    float drawBottom = 600f - play.bounds().y - play.bounds().height;
    float buttonMid = drawBottom + play.bounds().height * 0.5f;
    float textMid = drawn.y - drawn.sizePx * 0.5f;
    float textBottom = drawn.y - drawn.sizePx;
    boolean inside =
        drawn.y <= drawBottom + play.bounds().height + 0.51f
            && textBottom >= drawBottom - 0.51f;
    boolean centered = Math.abs(textMid - buttonMid) <= 2f;
    assertTrue(
        inside && centered,
        "button text looks below where it is supposed to be: Default"
            + " buttonY="
            + drawBottom
            + ".."
            + (drawBottom + play.bounds().height)
            + " textY="
            + textBottom
            + ".."
            + drawn.y
            + " textMid="
            + textMid
            + " buttonMid="
            + buttonMid);
  }

  private static FakeUi.Command drawString(FakeUi ui, String text) {
    for (FakeUi.Command cmd : ui.commands()) {
      if (cmd.kind == FakeUi.Command.Kind.DRAW_STRING && text.equals(cmd.text)) {
        return cmd;
      }
    }
    return null;
  }
}
