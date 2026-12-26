package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.FakeDraw2D;
import io.github.worldsmiths.core.FakeUi;
import io.github.worldsmiths.core.Font;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Gallery composition: HBox with two labels and a 48px Spacer inside a VBox inside Scroll, then a
 * Dropdown. Locks positive HBox label bounds and paint so a missing row is an engine bug.
 */
class HBoxSpacerScrollLayoutTest {

  @Test
  void hboxLabelsAndSpacerInVBoxInsideScrollHavePositiveBoundsAndPaint() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(800, 600, Insets.ZERO, 1f);
    kit.seedMeasureAdvance("Kit widgets", 88f);
    kit.seedMeasureAdvance("HBox left", 72f);
    kit.seedMeasureAdvance("HBox right", 80f);
    kit.seedMeasureAdvance("Easy", 32f);
    kit.seedMeasureAdvance("Hard", 32f);
    kit.seedMeasureLineHeight(18f);

    VBox root = kit.vbox("gallery-root");
    root.add(kit.label("section-widgets", "Kit widgets").role(TextStyle.Role.TITLE));
    HBox spacerRow = kit.hbox("hbox-spacer").gap(8f);
    Label left = kit.label("hbox-left-label", "HBox left");
    Spacer spacer = kit.spacer("gallery-spacer").size(48f);
    Label right = kit.label("hbox-right-label", "HBox right");
    spacerRow.add(left);
    spacerRow.add(spacer);
    spacerRow.add(right);
    root.add(spacerRow);
    Dropdown dropdown = kit.dropdown("gallery-dropdown");
    dropdown.item("gallery-drop-easy", "Easy");
    dropdown.item("gallery-drop-hard", "Hard");
    dropdown.selected("gallery-drop-easy");
    root.add(dropdown);

    Scroll scroll = kit.scroll("gallery-scroll");
    scroll.add(root);
    kit.layout();

    UiBounds leftB = left.bounds();
    UiBounds rightB = right.bounds();
    UiBounds spacerB = spacer.bounds();
    UiBounds rowB = spacerRow.bounds();
    UiBounds dropB = dropdown.bounds();
    assertNotNull(leftB, "HBox left label must lay out");
    assertNotNull(rightB, "HBox right label must lay out");
    assertNotNull(spacerB, "HBox Spacer must lay out");
    assertNotNull(rowB, "HBox must lay out");
    assertNotNull(dropB, "Dropdown must lay out");
    assertTrue(leftB.width > 0f && leftB.height > 0f, "HBox left bounds " + describe(leftB));
    assertTrue(rightB.width > 0f && rightB.height > 0f, "HBox right bounds " + describe(rightB));
    assertTrue(spacerB.width >= 48f - 0.01f, "Spacer width must be the authored 48, got " + spacerB.width);
    assertTrue(rowB.height > 0f, "HBox row height must be positive, got " + rowB.height);
    assertTrue(
        rightB.x >= leftB.x + leftB.width + 48f - 0.01f,
        "Spacer gap must sit between HBox labels; left="
            + describe(leftB)
            + " spacer="
            + describe(spacerB)
            + " right="
            + describe(rightB));
    assertTrue(
        dropB.y + 0.01f >= rowB.y + rowB.height,
        "Dropdown must start at or below the HBox row; hbox="
            + describe(rowB)
            + " dropdown="
            + describe(dropB));
    assertTrue(
        leftB.y + leftB.height <= dropB.y + 0.01f,
        "HBox left label must not overlap the Dropdown; left="
            + describe(leftB)
            + " dropdown="
            + describe(dropB));
    assertTrue(
        rightB.y + rightB.height <= dropB.y + 0.01f,
        "HBox right label must not overlap the Dropdown; right="
            + describe(rightB)
            + " dropdown="
            + describe(dropB));

    FakeUi ui = new FakeUi();
    ui.putFont("fonts/hud.fnt");
    Font font = ui.createFont("fonts/hud.fnt");
    kit.draw(new FakeDraw2D(), font);

    assertTrue(containsDraw(kit.commands(), FakeUiKit.Command.Kind.DRAW_LABEL, "hbox-left-label"));
    assertTrue(containsDraw(kit.commands(), FakeUiKit.Command.Kind.DRAW_LABEL, "hbox-right-label"));
    assertTrue(drewString(ui, "HBox left"), "HBox left must paint");
    assertTrue(drewString(ui, "HBox right"), "HBox right must paint");
  }

  private static String describe(UiBounds b) {
    return "x=" + b.x + " y=" + b.y + " w=" + b.width + " h=" + b.height;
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

  private static boolean drewString(FakeUi ui, String text) {
    for (FakeUi.Command cmd : ui.commands()) {
      if (cmd.kind == FakeUi.Command.Kind.DRAW_STRING && text.equals(cmd.text)) {
        return true;
      }
    }
    return false;
  }
}
