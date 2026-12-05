package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import io.github.worldsmiths.core.FakeDraw2D;
import io.github.worldsmiths.core.FakeInput;
import io.github.worldsmiths.core.FakeUi;
import io.github.worldsmiths.core.Font;
import org.junit.jupiter.api.Test;

/** Fake honesty matrix for Scroll hit∩clip, follow_focus, pan threshold, and paint scissor. */
class ScrollHonestyTest {

  private static void seedAllText(FakeUiKit kit, String... texts) {
    for (String t : texts) {
      kit.seedMeasureAdvance(t, Math.max(UiSession.MIN_HIT, t.length() * 8f));
    }
  }

  /**
   * Scroll viewport shorter than a VBox of three buttons; top button visible at offset 0, bottom
   * scrolled away.
   */
  private static final class ScrollTree {
    final FakeUiKit kit;
    final Scroll scroll;
    final Button top;
    final Button mid;
    final Button bottom;
    final FocusScope focus;

    ScrollTree(
        FakeUiKit kit, Scroll scroll, Button top, Button mid, Button bottom, FocusScope focus) {
      this.kit = kit;
      this.scroll = scroll;
      this.top = top;
      this.mid = mid;
      this.bottom = bottom;
      this.focus = focus;
    }
  }

  private static ScrollTree buildTallScroll(FakeUiKit kit) {
    // Viewport height leaves room for ~one button row inside Scroll after insets/padding.
    kit.setTheme(Theme.defaults());
    kit.setViewport(400, 160, Insets.ZERO, 1f);
    seedAllText(kit, "Top", "Mid", "Bottom");
    Scroll scroll = kit.scroll("scroll").followFocus(true).viewportHeight(70f);
    VBox list = kit.vbox("list");
    Button top = kit.button("top", "Top");
    Button mid = kit.button("mid", "Mid");
    Button bottom = kit.button("bottom", "Bottom");
    list.add(top);
    list.add(mid);
    list.add(bottom);
    scroll.add(list);
    FocusScope focus = kit.focusScope();
    focus.add(top);
    focus.add(mid);
    focus.add(bottom);
    kit.layout();
    return new ScrollTree(kit, scroll, top, mid, bottom, focus);
  }

  @Test
  void hitInsideViewportReturnsVisibleChildId() {
    FakeUiKit kit = new FakeUiKit();
    ScrollTree tree = buildTallScroll(kit);

    UiBounds topB = tree.top.bounds();
    assertNotNull(topB);
    assertTrue(
        tree.scroll.bounds().contains(topB.centerX(), topB.centerY()),
        "top button center must lie inside Scroll viewport for this case");

    kit.clearCommands();
    UiHit hit = kit.hit(topB.centerX(), topB.centerY());
    assertEquals("top", hit.id());
    assertTrue(hit.activated());
  }

  @Test
  void hitOutsideViewportDoesNotActivateScrolledAwayChild() {
    FakeUiKit kit = new FakeUiKit();
    ScrollTree tree = buildTallScroll(kit);

    UiBounds bottomB = tree.bottom.bounds();
    UiBounds view = tree.scroll.bounds();
    assertNotNull(bottomB);
    assertNotNull(view);
    assertFalse(
        view.contains(bottomB.centerX(), bottomB.centerY()),
        "bottom must be scrolled out of the viewport at offset 0");

    kit.clearCommands();
    // Point outside the viewport (below it) must not activate the scrolled-away child.
    float outsideY = view.y + view.height + 4f;
    UiHit outside = kit.hit(bottomB.centerX(), outsideY);
    assertFalse(
        "bottom".equals(outside.id()) && outside.activated(),
        "scrolled-away child must not activate outside viewport");
    assertNull(outside.id());

    // Even the child's own center (outside the clip) must miss.
    UiHit overChild = kit.hit(bottomB.centerX(), bottomB.centerY());
    assertFalse(
        "bottom".equals(overChild.id()) && overChild.activated(),
        "hit∩clip: child center outside viewport must not activate");
    assertNotEquals("bottom", overChild.id());
  }

  @Test
  void panPastThresholdDoesNotActivateChildUnderFinger() {
    FakeUiKit kit = new FakeUiKit();
    ScrollTree tree = buildTallScroll(kit);
    UiPointers.reset();

    UiBounds topB = tree.top.bounds();
    float startX = topB.centerX();
    float startY = topB.centerY();
    FakeInput input = new FakeInput();
    input.setPointer((int) startX, (int) startY);
    input.setTouched(true);
    input.setJustTouched(true);

    kit.clearCommands();
    assertFalse(UiPointers.poll(input, kit), "press alone is not yet a pan");

    // Drag upward past threshold (reveal lower content → offset increases).
    float dragY = startY - (UiPointers.PAN_THRESHOLD + 12f);
    input.setJustTouched(false);
    input.setPointer((int) startX, (int) dragY);
    assertTrue(UiPointers.poll(input, kit), "drag past threshold must consume as pan");
    assertTrue(tree.scroll.offset() > 0.01f, "pan must change Scroll offset");

    // Author still owns edged activate: hit under finger must not activate after pan consume.
    UiHit hit = kit.hit(startX, Math.max(tree.scroll.bounds().y + 1f, dragY));
    assertFalse(hit.activated(), "pan past threshold must not activate child under finger");
    assertFalse(containsActivate(kit.commands()));

    input.setTouched(false);
    UiPointers.poll(input, kit);
    UiPointers.reset();
  }

  @Test
  void followFocusChangesOffsetWhenFocusMovesOffViewport() {
    FakeUiKit kit = new FakeUiKit();
    ScrollTree tree = buildTallScroll(kit);

    assertEquals("top", tree.focus.focusedId());
    float offsetBefore = tree.scroll.offset();
    assertEquals(0f, offsetBefore, 0.01f);
    assertFalse(
        tree.scroll.bounds().contains(tree.bottom.bounds().centerX(), tree.bottom.bounds().centerY()),
        "bottom starts off-viewport");

    tree.focus.focusDown(); // top → mid
    tree.focus.focusDown(); // mid → bottom

    assertEquals("bottom", tree.focus.focusedId());
    assertTrue(
        tree.scroll.offset() > offsetBefore + 0.01f,
        "follow_focus must increase offset to bring bottom into view; was "
            + offsetBefore
            + " now "
            + tree.scroll.offset());
    UiBounds bottomAfter = tree.bottom.bounds();
    assertTrue(
        tree.scroll.bounds().contains(bottomAfter.centerX(), bottomAfter.centerY())
            || (bottomAfter.y >= tree.scroll.bounds().y
                && bottomAfter.y + bottomAfter.height
                    <= tree.scroll.bounds().y + tree.scroll.bounds().height + 0.5f),
        "focused child must lie in the Scroll viewport after follow_focus");
  }

  @Test
  void drawPushesAndPopsScissorAroundScrollContent() {
    FakeUiKit kit = new FakeUiKit();
    ScrollTree tree = buildTallScroll(kit);

    FakeDraw2D draw2d = new FakeDraw2D();
    FakeUi ui = new FakeUi();
    ui.putFont("fonts/hud.fnt");
    Font font = ui.createFont("fonts/hud.fnt");
    kit.clearCommands();
    kit.draw(draw2d, font);

    assertTrue(
        containsKind(kit.commands(), FakeUiKit.Command.Kind.DRAW_SCROLL),
        "Fake must record DRAW_SCROLL");

    boolean sawPush = false;
    boolean sawPopAfterPush = false;
    boolean sawContentDrawBetween = false;
    for (FakeDraw2D.Command cmd : draw2d.commands()) {
      if (cmd.kind == FakeDraw2D.Command.Kind.PUSH_SCISSOR) {
        sawPush = true;
        UiBounds view = tree.scroll.bounds();
        float expectedY = 160f - view.y - view.height;
        assertEquals(view.x, cmd.x1, 0.5f);
        assertEquals(expectedY, cmd.y1, 0.5f);
        assertEquals(view.width, cmd.x2, 0.5f);
        assertEquals(view.height, cmd.y2, 0.5f);
      } else if (sawPush && !sawPopAfterPush) {
        if (cmd.kind == FakeDraw2D.Command.Kind.RECT || cmd.kind == FakeDraw2D.Command.Kind.BEGIN) {
          sawContentDrawBetween = true;
        }
        if (cmd.kind == FakeDraw2D.Command.Kind.POP_SCISSOR) {
          sawPopAfterPush = true;
        }
      }
    }
    assertTrue(sawPush, "draw must pushScissor around Scroll content");
    assertTrue(sawPopAfterPush, "draw must popScissor after Scroll content");
    assertTrue(sawContentDrawBetween, "Scroll content draw must occur between push and pop");
  }

  private static boolean containsActivate(List<FakeUiKit.Command> commands) {
    for (FakeUiKit.Command cmd : commands) {
      if (cmd.kind == FakeUiKit.Command.Kind.ACTIVATE) {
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
}
