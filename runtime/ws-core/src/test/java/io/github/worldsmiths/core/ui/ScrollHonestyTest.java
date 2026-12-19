package io.github.worldsmiths.core.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import io.github.worldsmiths.core.EngineException;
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

  private static final class WideScrollTree {
    final FakeUiKit kit;
    final Scroll scroll;
    final Button left;
    final Button mid;
    final Button right;
    final FocusScope focus;

    WideScrollTree(
        FakeUiKit kit, Scroll scroll, Button left, Button mid, Button right, FocusScope focus) {
      this.kit = kit;
      this.scroll = scroll;
      this.left = left;
      this.mid = mid;
      this.right = right;
      this.focus = focus;
    }
  }

  private static WideScrollTree buildWideScroll(FakeUiKit kit) {
    kit.setTheme(Theme.defaults());
    kit.setViewport(400, 160, Insets.ZERO, 1f);
    seedAllText(kit, "Left", "Mid", "Right");
    Scroll scroll =
        kit.scroll("scroll").axis(Scroll.Axis.HORIZONTAL).followFocus(true).viewportWidth(70f);
    HBox row = kit.hbox("row");
    Button left = kit.button("left", "Left");
    Button mid = kit.button("mid", "Mid");
    Button right = kit.button("right", "Right");
    row.add(left);
    row.add(mid);
    row.add(right);
    scroll.add(row);
    FocusScope focus = kit.focusScope();
    focus.add(left);
    focus.add(mid);
    focus.add(right);
    kit.layout();
    return new WideScrollTree(kit, scroll, left, mid, right, focus);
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

    kit.clearCommands();
    // Two-frame ritual: tap → pan past threshold → release must not activate (V9).
    input.tap((int) startX, (int) startY);
    UiHit down = UiPointers.poll(input, kit);
    assertFalse(down.activated(), "press alone must not activate");

    float dragY = startY - (UiPointers.PAN_THRESHOLD + 12f);
    input.beginFrame();
    input.setPointer((int) startX, (int) dragY);
    UiHit dragged = UiPointers.poll(input, kit);
    assertFalse(dragged.activated(), "pan motion must not activate");
    assertTrue(tree.scroll.offset() > 0.01f, "pan must change Scroll offset");

    input.beginFrame();
    input.release();
    UiHit released = UiPointers.poll(input, kit);
    assertFalse(
        released.activated(), "pan past threshold then release must not activate child under finger");
    assertFalse(containsActivate(kit.commands()));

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

  @Test
  void horizontalHitInsideViewportReturnsVisibleChildId() {
    FakeUiKit kit = new FakeUiKit();
    WideScrollTree tree = buildWideScroll(kit);

    UiBounds leftB = tree.left.bounds();
    assertNotNull(leftB);
    assertTrue(
        tree.scroll.bounds().contains(leftB.centerX(), leftB.centerY()),
        "left button center must lie inside Scroll viewport for this case");

    kit.clearCommands();
    UiHit hit = kit.hit(leftB.centerX(), leftB.centerY());
    assertEquals("left", hit.id());
    assertTrue(hit.activated());
  }

  @Test
  void horizontalHitOutsideViewportDoesNotActivateScrolledAwayChild() {
    FakeUiKit kit = new FakeUiKit();
    WideScrollTree tree = buildWideScroll(kit);

    UiBounds rightB = tree.right.bounds();
    UiBounds view = tree.scroll.bounds();
    assertNotNull(rightB);
    assertNotNull(view);
    assertFalse(
        view.contains(rightB.centerX(), rightB.centerY()),
        "right must be scrolled out of the viewport at offset 0");

    kit.clearCommands();
    float outsideX = view.x + view.width + 4f;
    UiHit outside = kit.hit(rightB.centerX(), outsideX);
    assertFalse(
        "right".equals(outside.id()) && outside.activated(),
        "scrolled-away child must not activate outside viewport");
    assertNull(outside.id());

    UiHit overChild = kit.hit(rightB.centerX(), rightB.centerY());
    assertFalse(
        "right".equals(overChild.id()) && overChild.activated(),
        "hit∩clip: child center outside viewport must not activate");
    assertNotEquals("right", overChild.id());
  }

  @Test
  void horizontalPanPastThresholdDoesNotActivateChildUnderFinger() {
    FakeUiKit kit = new FakeUiKit();
    WideScrollTree tree = buildWideScroll(kit);
    UiPointers.reset();

    UiBounds leftB = tree.left.bounds();
    float startX = leftB.centerX();
    float startY = leftB.centerY();
    FakeInput input = new FakeInput();

    kit.clearCommands();
    input.tap((int) startX, (int) startY);
    UiHit down = UiPointers.poll(input, kit);
    assertFalse(down.activated(), "press alone must not activate");

    float dragX = startX - (UiPointers.PAN_THRESHOLD + 12f);
    input.beginFrame();
    input.setPointer((int) dragX, (int) startY);
    UiHit dragged = UiPointers.poll(input, kit);
    assertFalse(dragged.activated(), "pan motion must not activate");
    assertTrue(tree.scroll.offset() > 0.01f, "pan must change Scroll offset");

    input.beginFrame();
    input.release();
    UiHit released = UiPointers.poll(input, kit);
    assertFalse(
        released.activated(), "pan past threshold then release must not activate child under finger");
    assertFalse(containsActivate(kit.commands()));

    UiPointers.reset();
  }

  @Test
  void horizontalFollowFocusChangesOffsetWhenFocusMovesOffViewport() {
    FakeUiKit kit = new FakeUiKit();
    WideScrollTree tree = buildWideScroll(kit);

    assertEquals("left", tree.focus.focusedId());
    float offsetBefore = tree.scroll.offset();
    assertEquals(0f, offsetBefore, 0.01f);
    assertFalse(
        tree.scroll.bounds().contains(tree.right.bounds().centerX(), tree.right.bounds().centerY()),
        "right starts off-viewport");

    tree.focus.focusDown();
    tree.focus.focusDown();

    assertEquals("right", tree.focus.focusedId());
    assertTrue(
        tree.scroll.offset() > offsetBefore + 0.01f,
        "follow_focus must increase offset to bring right into view; was "
            + offsetBefore
            + " now "
            + tree.scroll.offset());
    UiBounds rightAfter = tree.right.bounds();
    UiBounds view = tree.scroll.bounds();
    assertTrue(
        view.contains(rightAfter.centerX(), rightAfter.centerY())
            || (rightAfter.x >= view.x
                && rightAfter.x + rightAfter.width <= view.x + view.width + 0.5f),
        "focused child must lie in the Scroll viewport after follow_focus");
    float focusRingPad = 2f;
    assertTrue(
        rightAfter.x + rightAfter.width + focusRingPad <= view.x + view.width + 0.01f,
        "follow_focus must include FOCUS_RING_PAD on the trailing edge, not only the peer body");
  }

  @Test
  void horizontalDrawPushesAndPopsScissorAroundScrollContent() {
    FakeUiKit kit = new FakeUiKit();
    WideScrollTree tree = buildWideScroll(kit);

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

  @Test
  void wheelOverHorizontalScrollChangesOffsetFromScrollX() {
    FakeUiKit kit = new FakeUiKit();
    WideScrollTree tree = buildWideScroll(kit);
    UiBounds view = tree.scroll.bounds();
    assertNotNull(view);
    assertEquals(0f, tree.scroll.offset(), 0.01f);

    FakeInput input = new FakeInput();
    input.setPointer((int) view.centerX(), (int) view.centerY());
    input.scroll(0.5f, 0f);

    UiHit hit = UiPointers.poll(input, kit);
    assertFalse(hit.activated());
    float half = tree.scroll.offset();
    assertTrue(half > 0.01f, "positive getScrollX must increase Scroll offset");

    input.beginFrame();
    input.scroll(0.5f, 0f);
    UiPointers.poll(input, kit);
    assertEquals(half * 2f, tree.scroll.offset(), 0.05f);

    input.beginFrame();
    input.scroll(-1f, 0f);
    UiPointers.poll(input, kit);
    assertEquals(0f, tree.scroll.offset(), 0.05f);
  }

  @Test
  void horizontalWheelOutsideScrollDoesNotChangeOffset() {
    FakeUiKit kit = new FakeUiKit();
    WideScrollTree tree = buildWideScroll(kit);
    UiBounds view = tree.scroll.bounds();
    assertNotNull(view);

    FakeInput input = new FakeInput();
    input.setPointer((int) (view.x + view.width + 12f), (int) view.centerY());
    input.scroll(1f, 0f);
    UiPointers.poll(input, kit);
    assertEquals(0f, tree.scroll.offset(), 0.01f);
  }

  @Test
  void horizontalPanGestureOnOneKitDoesNotScrollAnother() {
    FakeUiKit kitA = new FakeUiKit();
    WideScrollTree a = buildWideScroll(kitA);
    FakeUiKit kitB = new FakeUiKit();
    WideScrollTree b = buildWideScroll(kitB);
    UiBounds view = a.scroll.bounds();
    assertNotNull(view);

    FakeInput input = new FakeInput();
    input.tap((int) view.centerX(), (int) view.centerY());
    UiPointers.poll(input, kitA);

    input.beginFrame();
    input.setPointer(
        (int) (view.centerX() - (UiPointers.PAN_THRESHOLD + 20f)), (int) view.centerY());
    UiPointers.poll(input, kitB);

    assertEquals(0f, a.scroll.offset(), 0.01f, "kit A must not pan when kit B is polled");
    assertEquals(0f, b.scroll.offset(), 0.01f, "a fresh kit does not inherit another kit's drag");
  }

  @Test
  void wheelYOverHorizontalScrollDoesNotChangeOffset() {
    FakeUiKit kit = new FakeUiKit();
    WideScrollTree tree = buildWideScroll(kit);
    UiBounds view = tree.scroll.bounds();
    assertNotNull(view);

    FakeInput input = new FakeInput();
    input.setPointer((int) view.centerX(), (int) view.centerY());
    input.scroll(0f, 1f);
    UiPointers.poll(input, kit);
    assertEquals(0f, tree.scroll.offset(), 0.01f);
  }

  @Test
  void wheelOverScrollChangesOffsetFromScrollY() {
    FakeUiKit kit = new FakeUiKit();
    ScrollTree tree = buildTallScroll(kit);
    UiBounds view = tree.scroll.bounds();
    assertNotNull(view);
    assertEquals(0f, tree.scroll.offset(), 0.01f);

    FakeInput input = new FakeInput();
    input.setPointer((int) view.centerX(), (int) view.centerY());
    assertFalse(input.isTouched(), "wheel must apply while the pointer is hovering");
    input.scroll(0f, 0.5f);

    UiHit hit = UiPointers.poll(input, kit);
    assertFalse(hit.activated());
    float half = tree.scroll.offset();
    assertTrue(half > 0.01f, "positive getScrollY must increase Scroll offset");

    input.beginFrame();
    input.scroll(0f, 0.5f);
    UiPointers.poll(input, kit);
    assertEquals(half * 2f, tree.scroll.offset(), 0.05f);

    input.beginFrame();
    input.scroll(0f, -1f);
    UiPointers.poll(input, kit);
    assertEquals(0f, tree.scroll.offset(), 0.05f);
  }

  @Test
  void wheelXOverVerticalScrollDoesNotChangeOffset() {
    FakeUiKit kit = new FakeUiKit();
    ScrollTree tree = buildTallScroll(kit);
    UiBounds view = tree.scroll.bounds();
    assertNotNull(view);

    FakeInput input = new FakeInput();
    input.setPointer((int) view.centerX(), (int) view.centerY());
    input.scroll(1f, 0f);
    UiPointers.poll(input, kit);
    assertEquals(0f, tree.scroll.offset(), 0.01f);
  }

  @Test
  void wheelOutsideScrollDoesNotChangeOffset() {
    FakeUiKit kit = new FakeUiKit();
    ScrollTree tree = buildTallScroll(kit);
    UiBounds view = tree.scroll.bounds();
    assertNotNull(view);

    FakeInput input = new FakeInput();
    input.setPointer((int) view.centerX(), (int) (view.y + view.height + 12f));
    input.scroll(0f, 1f);
    UiPointers.poll(input, kit);
    assertEquals(0f, tree.scroll.offset(), 0.01f);
  }

  @Test
  void panGestureOnOneKitDoesNotScrollAnother() {
    FakeUiKit kitA = new FakeUiKit();
    ScrollTree a = buildTallScroll(kitA);
    FakeUiKit kitB = new FakeUiKit();
    ScrollTree b = buildTallScroll(kitB);
    UiBounds view = a.scroll.bounds();
    assertNotNull(view);

    FakeInput input = new FakeInput();
    input.tap((int) view.centerX(), (int) view.centerY());
    UiPointers.poll(input, kitA);

    input.beginFrame();
    input.setPointer(
        (int) view.centerX(), (int) (view.centerY() - (UiPointers.PAN_THRESHOLD + 20f)));
    UiPointers.poll(input, kitB);

    assertEquals(0f, a.scroll.offset(), 0.01f, "kit A must not pan when kit B is polled");
    assertEquals(0f, b.scroll.offset(), 0.01f, "a fresh kit does not inherit another kit's drag");
  }

  @Test
  void wheelOverScrollOnDefaultKitChangesOffset() {
    DefaultUiKit kit = new DefaultUiKit();
    kit.setViewport(400, 160, Insets.ZERO, 1f);
    FakeUi ui = new FakeUi();
    ui.putFont("fonts/hud.fnt");
    Font font = ui.createFont("fonts/hud.fnt");
    kit.bindMeasure(font);
    Scroll scroll = kit.scroll("scroll").viewportHeight(70f);
    VBox list = kit.vbox("list");
    list.add(kit.button("top", "Top"));
    list.add(kit.button("mid", "Mid"));
    list.add(kit.button("bottom", "Bottom"));
    scroll.add(list);
    kit.layout();
    UiBounds view = scroll.bounds();
    assertNotNull(view);

    FakeInput input = new FakeInput();
    input.setPointer((int) view.centerX(), (int) view.centerY());
    input.scroll(0f, 1f);
    UiPointers.poll(input, kit);
    assertTrue(scroll.offset() > 0.01f, "DefaultUiKit wheel must change Scroll offset");
  }

  @Test
  void secondDistinctScrollChildThrowsAndKeepsTheFirstChild() {
    FakeUiKit kit = new FakeUiKit();
    kit.setViewport(400, 600, Insets.ZERO, 1f);
    seedAllText(kit, "First", "Second");
    Scroll scroll = kit.scroll("gallery");
    Button first = kit.button("first", "First");
    VBox other = kit.vbox("other");
    Button second = kit.button("second", "Second");
    other.add(second);
    scroll.add(first);
    kit.layout();
    assertNotNull(first.bounds());
    UiBounds firstBefore = first.bounds();

    EngineException thrown = assertThrows(EngineException.class, () -> scroll.add(second));
    assertTrue(
        thrown.getMessage() != null && thrown.getMessage().toLowerCase().contains("scroll"),
        "second distinct Scroll child should mention Scroll: " + thrown.getMessage());

    kit.layout();
    assertNotNull(first.bounds(), "first Scroll child must remain after the throw");
    assertEquals(firstBefore.x, first.bounds().x, 0.01f);
    assertEquals(firstBefore.y, first.bounds().y, 0.01f);
    UiHit hit = kit.hit(first.bounds().centerX(), first.bounds().centerY());
    assertEquals("first", hit.id());
    assertTrue(hit.activated());
    assertNotNull(second.bounds(), "rejected child stays in its previous container");
    UiHit secondHit = kit.hit(second.bounds().centerX(), second.bounds().centerY());
    assertEquals("second", secondHit.id());

    scroll.add(first);
    kit.layout();
    assertNotNull(first.bounds(), "re-adding the same Scroll child stays idempotent");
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
