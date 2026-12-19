package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.FakeDraw2D;
import io.github.worldsmiths.core.FakeUi;
import io.github.worldsmiths.core.Font;
import org.junit.jupiter.api.Test;

/** HLD §08: 200 visible leaves still complete one layout, one hit, and one draw. */
class UiKitGalleryNfrTest {

  @Test
  void twoHundredVisibleLeavesCompleteOneLayoutHitAndDraw() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(800, 1400, Insets.ZERO, 1f);
    Grid gallery = kit.grid("gallery").columns(10).gap(8f);
    Button first = null;
    for (int i = 0; i < 200; i++) {
      String id = "leaf-" + i;
      String label = "L" + i;
      kit.seedMeasureAdvance(label, Math.max(UiSession.MIN_HIT, label.length() * 8f));
      Button leaf = kit.button(id, label);
      gallery.add(leaf);
      if (i == 0) {
        first = leaf;
      }
    }
    kit.layout();
    assertNotNull(first);
    assertNotNull(first.bounds());
    int laidOut = 0;
    for (int i = 0; i < 200; i++) {
      // bounds are assigned per visible leaf; the walk itself is still one kit.layout()
      for (FakeUiKit.Command cmd : kit.commands()) {
        if (cmd.kind == FakeUiKit.Command.Kind.LAYOUT && ("leaf-" + i).equals(cmd.id)) {
          laidOut++;
          break;
        }
      }
    }
    assertEquals(200, laidOut, "one layout still places every visible leaf");

    kit.clearCommands();
    UiHit hit = kit.hit(first.bounds().centerX(), first.bounds().centerY());
    assertEquals("leaf-0", hit.id());
    assertTrue(hit.activated());
    int hits = 0;
    for (FakeUiKit.Command cmd : kit.commands()) {
      if (cmd.kind == FakeUiKit.Command.Kind.HIT) {
        hits++;
      }
    }
    assertEquals(1, hits, "one hit records a single HIT command");

    kit.clearCommands();
    FakeUi ui = new FakeUi();
    ui.putFont("fonts/hud.fnt");
    Font font = ui.createFont("fonts/hud.fnt");
    kit.draw(new FakeDraw2D(), font);
    int draws = 0;
    for (FakeUiKit.Command cmd : kit.commands()) {
      if (cmd.kind == FakeUiKit.Command.Kind.DRAW_BUTTON) {
        draws++;
      }
    }
    assertEquals(200, draws, "command counts may scale with painted leaves");
  }
}
