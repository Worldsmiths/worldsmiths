package io.github.worldsmiths.core.ui;

import io.github.worldsmiths.core.EngineException;
import java.util.ArrayList;
import java.util.List;

/** Places the retained tree and records LAYOUT bounds. Shared by Fake and production sessions. */
final class UiLayout {

  private static final float FOCUS_RING_PAD = 2f;

  private final UiSession session;

  UiLayout(UiSession session) {
    this.session = session;
  }

  void layout() {
    if (session.measure == null) {
      throw new EngineException("UiKit measure unbound; call bindMeasure(Font) before layout");
    }
    for (UiSession.SessionRoot root : session.roots) {
      session.clearBounds(root);
    }
    float left = session.insets.left;
    float top = session.insets.top;
    float contentW = Math.max(0, session.viewportWidth - session.insets.left - session.insets.right);
    float contentH = Math.max(0, session.viewportHeight - session.insets.top - session.insets.bottom);

    int bareRootButtons = 0;
    for (UiSession.SessionRoot root : session.roots) {
      if (root.visible && root instanceof UiSession.SessionButton) {
        bareRootButtons++;
      }
    }
    if (bareRootButtons > 1) {
      throw new EngineException(
          "multiple root buttons require a VBox/HBox container; got "
              + bareRootButtons
              + " bare root buttons");
    }

    UiSession.SessionPanel panel = null;
    UiSession.SessionModal modal = null;
    List<UiSession.SessionRoot> bodyRoots = new ArrayList<UiSession.SessionRoot>();
    for (UiSession.SessionRoot root : session.roots) {
      if (!root.visible) {
        continue;
      }
      if (root instanceof UiSession.SessionPanel) {
        if (panel != null) {
          throw new EngineException("second root Panel is not allowed");
        }
        panel = (UiSession.SessionPanel) root;
      } else if (root instanceof UiSession.SessionModal) {
        if (modal != null) {
          throw new EngineException("second Modal is not allowed");
        }
        modal = (UiSession.SessionModal) root;
      } else {
        bodyRoots.add(root);
      }
    }

    UiSession.SessionRoot topDocked = null;
    UiSession.SessionRoot bottomDocked = null;
    UiSession.SessionRoot leftDocked = null;
    UiSession.SessionRoot rightDocked = null;
    List<UiSession.SessionRoot> flowRoots = new ArrayList<UiSession.SessionRoot>();
    for (UiSession.SessionRoot root : bodyRoots) {
      if (root.dock == Dock.TOP) {
        if (topDocked != null) {
          throw new EngineException("same-edge dock is already used");
        }
        topDocked = root;
      } else if (root.dock == Dock.BOTTOM) {
        if (bottomDocked != null) {
          throw new EngineException("same-edge dock is already used");
        }
        bottomDocked = root;
      } else if (root.dock == Dock.LEFT) {
        if (leftDocked != null) {
          throw new EngineException("same-edge dock is already used");
        }
        leftDocked = root;
      } else if (root.dock == Dock.RIGHT) {
        if (rightDocked != null) {
          throw new EngineException("same-edge dock is already used");
        }
        rightDocked = root;
      } else {
        flowRoots.add(root);
      }
    }

    float yCursor = top;
    if (panel != null) {
      float h = UiSession.PANEL_BAND * session.uiScale;
      float panelPad = session.padOf(panel.padLogical, session.uiScale);
      panel.bounds = new UiBounds(left, yCursor, contentW, h);
      session.recorder.onLayout(panel.id, panel.bounds.x, panel.bounds.y, panel.bounds.width, panel.bounds.height);
      for (UiSession.SessionLabel child : panel.labels) {
        float cw = session.measure.advance(child.text, child.role) + UiSession.BUTTON_PAD * session.uiScale;
        float ch = session.measure.lineHeight(child.role);
        child.bounds =
            new UiBounds(
                panel.bounds.x + panelPad,
                panel.bounds.y + panelPad,
                cw,
                ch);
        session.recorder.onLayout(
            child.id, child.bounds.x, child.bounds.y, child.bounds.width, child.bounds.height);
      }
      for (UiSession.SessionRoot child : panel.children) {
        if (child.bounds == null) {
          layoutPanelChild(
              child,
              panel.bounds.x + panelPad,
              panel.bounds.y + panelPad,
              Math.max(0f, contentW - 2f * panelPad));
        }
      }
      yCursor += h + UiSession.CHILD_GAP * session.uiScale;
    }

    float insetX = left + UiSession.BUTTON_PAD * session.uiScale;
    float bodyMaxW = contentW - UiSession.BUTTON_PAD * 2f * session.uiScale;
    float bandTop = yCursor;
    float bandBottom = top + contentH;

    if (topDocked != null) {
      float topH = measureBodyRootHeight(topDocked, bodyMaxW);
      layoutBodyRoot(topDocked, insetX, bandTop, bodyMaxW, topH);
      bandTop += topH;
    }

    if (bottomDocked != null) {
      float bottomH = measureBodyRootHeight(bottomDocked, bodyMaxW);
      bandBottom -= bottomH;
      layoutBodyRoot(bottomDocked, insetX, bandBottom, bodyMaxW, bottomH);
    }

    float sideBandTop = bandTop;
    float sideBandH = Math.max(0f, bandBottom - bandTop);
    float flowX = insetX;
    float flowW = bodyMaxW;

    if (leftDocked != null) {
      float leftW = measureBodyRootWidth(leftDocked, sideBandH);
      layoutBodyRoot(leftDocked, flowX, sideBandTop, leftW, sideBandH);
      flowX += leftW;
      flowW -= leftW;
    }

    if (rightDocked != null) {
      float rightW = measureBodyRootWidth(rightDocked, sideBandH);
      layoutBodyRoot(rightDocked, flowX + flowW - rightW, sideBandTop, rightW, sideBandH);
      flowW -= rightW;
    }

    float y = bandTop;
    float flowH = Math.max(0f, bandBottom - bandTop);
    for (UiSession.SessionRoot root : flowRoots) {
      y = layoutBodyRoot(root, flowX, y, flowW, flowH);
    }

    if (modal != null) {
      layoutModal(modal, left, top, contentW, contentH);
    }

    layoutOpenDropdownPopup(left, top, contentW, contentH);

    session.focusScope.collectFromLayout();
    session.laidOut = true;
  }

  /** Layout one body root at {@code (x,y)}; returns next flow y (after gap). */
  float layoutBodyRoot(UiSession.SessionRoot root, float x, float y, float maxW, float remainingH) {
    if (root == null || !root.visible) {
      return y;
    }
    if (root instanceof UiSession.SessionVBox) {
      UiSession.SessionVBox box = (UiSession.SessionVBox) root;
      return layoutVBox(box, x, y, maxW, remainingH) - session.gapOf(box) + session.flowGap();
    }
    if (root instanceof UiSession.SessionHBox) {
      UiSession.SessionHBox box = (UiSession.SessionHBox) root;
      return layoutHBox(box, x, y, maxW) - session.gapOf(box) + session.flowGap();
    }
    if (root instanceof UiSession.SessionGrid) {
      UiSession.SessionGrid grid = (UiSession.SessionGrid) root;
      return layoutGrid(grid, x, y, maxW) - session.gapOf(grid) + session.flowGap();
    }
    if (root instanceof UiSession.SessionScroll) {
      return layoutScroll((UiSession.SessionScroll) root, x, y, maxW, remainingH);
    }
    if (root instanceof UiSession.SessionButton) {
      return layoutButton((UiSession.SessionButton) root, x, y) + UiSession.CHILD_GAP * session.uiScale;
    }
    if (root instanceof UiSession.SessionLabel) {
      return layoutLabel((UiSession.SessionLabel) root, x, y) + UiSession.CHILD_GAP * session.uiScale;
    }
    if (root instanceof UiSession.SessionToggle) {
      return layoutToggle((UiSession.SessionToggle) root, x, y) + UiSession.CHILD_GAP * session.uiScale;
    }
    if (root instanceof UiSession.SessionSlider) {
      return layoutSlider((UiSession.SessionSlider) root, x, y) + UiSession.CHILD_GAP * session.uiScale;
    }
    if (root instanceof UiSession.SessionTextField) {
      return layoutTextField((UiSession.SessionTextField) root, x, y) + UiSession.CHILD_GAP * session.uiScale;
    }
    if (root instanceof UiSession.SessionProgressBar) {
      return layoutProgress((UiSession.SessionProgressBar) root, x, y) + UiSession.CHILD_GAP * session.uiScale;
    }
    if (root instanceof UiSession.SessionImage) {
      UiSession.SessionImage image = (UiSession.SessionImage) root;
      placeImage(image, x, y);
      return y + image.bounds.height + UiSession.CHILD_GAP * session.uiScale;
    }
    if (root instanceof UiSession.SessionColorRect) {
      UiSession.SessionColorRect fill = (UiSession.SessionColorRect) root;
      placeColorRect(fill, x, y);
      return y + fill.bounds.height + UiSession.CHILD_GAP * session.uiScale;
    }
    if (root instanceof UiSession.SessionCheckBox) {
      return layoutCheckBox((UiSession.SessionCheckBox) root, x, y) + UiSession.CHILD_GAP * session.uiScale;
    }
    if (root instanceof UiSession.SessionRadioGroup) {
      return layoutRadioGroup((UiSession.SessionRadioGroup) root, x, y, maxW);
    }
    if (root instanceof UiSession.SessionDropdown) {
      return layoutDropdown((UiSession.SessionDropdown) root, x, y, maxW) + session.flowGap();
    }
    if (root instanceof UiSession.SessionList) {
      return layoutList((UiSession.SessionList) root, x, y, maxW, remainingH) + session.flowGap();
    }
    if (root instanceof UiSession.SessionTabs) {
      return layoutTabs((UiSession.SessionTabs) root, x, y, maxW, remainingH) + session.flowGap();
    }
    if (root instanceof UiSession.SessionRadio) {
      throw new EngineException("Radio must be under a RadioGroup");
    }
    if (root instanceof UiSession.SessionSpacer) {
      return placeSpacer((UiSession.SessionSpacer) root, x, y, true) + session.flowGap();
    }
    if (root instanceof UiSession.SessionPanel) {
      return layoutNestedPanel((UiSession.SessionPanel) root, x, y, maxW) + session.flowGap();
    }
    if (root instanceof UiSession.SessionModal) {
      throw new EngineException("nested Modal is not allowed");
    }
    throw UiSession.unknownChild(root);
  }

  float measureBodyRootHeight(UiSession.SessionRoot root, float maxW) {
    if (root instanceof UiSession.SessionVBox) {
      return measureVBoxHeight((UiSession.SessionVBox) root, maxW);
    }
    if (root instanceof UiSession.SessionHBox) {
      return measureHBoxHeight((UiSession.SessionHBox) root);
    }
    if (root instanceof UiSession.SessionGrid) {
      return measureGridHeight((UiSession.SessionGrid) root);
    }
    if (root instanceof UiSession.SessionScroll) {
      return measureDockedScrollHeight((UiSession.SessionScroll) root, maxW);
    }
    if (root instanceof UiSession.SessionButton) {
      return buttonHeight((UiSession.SessionButton) root);
    }
    if (root instanceof UiSession.SessionLabel) {
      return labelHeight((UiSession.SessionLabel) root);
    }
    if (root instanceof UiSession.SessionToggle) {
      return toggleHeight();
    }
    if (root instanceof UiSession.SessionSlider) {
      return sliderHeight();
    }
    if (root instanceof UiSession.SessionTextField) {
      return textFieldHeight();
    }
    if (root instanceof UiSession.SessionProgressBar) {
      return progressHeight();
    }
    if (root instanceof UiSession.SessionImage) {
      return ((UiSession.SessionImage) root).heightPx();
    }
    if (root instanceof UiSession.SessionColorRect) {
      return ((UiSession.SessionColorRect) root).heightPx();
    }
    if (root instanceof UiSession.SessionCheckBox) {
      return checkBoxHeight((UiSession.SessionCheckBox) root);
    }
    if (root instanceof UiSession.SessionRadioGroup) {
      return measureRadioGroupHeight((UiSession.SessionRadioGroup) root, maxW);
    }
    if (root instanceof UiSession.SessionDropdown) {
      return dropdownHeight();
    }
    if (root instanceof UiSession.SessionList) {
      return measureListHeight((UiSession.SessionList) root);
    }
    if (root instanceof UiSession.SessionTabs) {
      return measureTabsHeight((UiSession.SessionTabs) root, maxW);
    }
    if (root instanceof UiSession.SessionRadio) {
      return radioHeight((UiSession.SessionRadio) root);
    }
    if (root instanceof UiSession.SessionSpacer) {
      return ((UiSession.SessionSpacer) root).mainPx();
    }
    if (root instanceof UiSession.SessionPanel) {
      return measureNestedPanelHeight((UiSession.SessionPanel) root, maxW);
    }
    return 0f;
  }

  float measureDockedScrollHeight(UiSession.SessionScroll scroll, float maxW) {
    if (scroll.axis == Scroll.Axis.HORIZONTAL) {
      UiSession.SessionRoot child = scroll.child;
      if (child != null) {
        return Math.max(session.minHit(), measureContentHeight(child, maxW));
      }
      return session.minHit();
    }
    if (scroll.requestedViewportHeight > 0f) {
      return Math.max(session.minHit(), scroll.requestedViewportHeight * session.uiScale);
    }
    return session.minHit();
  }

  float measureDockedScrollWidth(UiSession.SessionScroll scroll) {
    if (scroll.axis == Scroll.Axis.HORIZONTAL) {
      if (scroll.requestedViewportWidth > 0f) {
        return Math.max(session.minHit(), scroll.requestedViewportWidth * session.uiScale);
      }
      UiSession.SessionRoot child = scroll.child;
      if (child != null) {
        return Math.max(session.minHit(), measureContentWidth(child));
      }
      return session.minHit();
    }
    UiSession.SessionRoot child = scroll.child;
    if (child != null) {
      return Math.max(session.minHit(), measureContentWidth(child));
    }
    return session.minHit();
  }

  float measureBodyRootWidth(UiSession.SessionRoot root, float maxH) {
    if (root instanceof UiSession.SessionVBox) {
      return measureVBoxWidth((UiSession.SessionVBox) root);
    }
    if (root instanceof UiSession.SessionHBox) {
      return measureHBoxWidth((UiSession.SessionHBox) root);
    }
    if (root instanceof UiSession.SessionGrid) {
      return measureGridWidth((UiSession.SessionGrid) root);
    }
    if (root instanceof UiSession.SessionScroll) {
      return measureDockedScrollWidth((UiSession.SessionScroll) root);
    }
    if (root instanceof UiSession.SessionRadioGroup) {
      return measureRadioGroupWidth((UiSession.SessionRadioGroup) root);
    }
    if (root instanceof UiSession.SessionDropdown) {
      return dropdownWidth((UiSession.SessionDropdown) root);
    }
    if (root instanceof UiSession.SessionList) {
      return measureListWidth((UiSession.SessionList) root);
    }
    if (root instanceof UiSession.SessionTabs) {
      return measureTabsWidth((UiSession.SessionTabs) root);
    }
    return naturalMainWidth(root);
  }

  float measureHBoxHeight(UiSession.SessionHBox box) {
    float h = 0f;
    for (UiSession.SessionRoot child : box.children) {
      if (!child.visible) {
        continue;
      }
      if (child instanceof UiSession.SessionButton) {
        h = Math.max(h, buttonHeight((UiSession.SessionButton) child));
      } else if (child instanceof UiSession.SessionLabel) {
        h = Math.max(h, labelHeight((UiSession.SessionLabel) child));
      } else if (child instanceof UiSession.SessionToggle) {
        h = Math.max(h, toggleHeight());
      } else if (child instanceof UiSession.SessionSlider) {
        h = Math.max(h, sliderHeight());
      } else if (child instanceof UiSession.SessionTextField) {
        h = Math.max(h, textFieldHeight());
      } else if (child instanceof UiSession.SessionProgressBar) {
        h = Math.max(h, progressHeight());
      } else if (child instanceof UiSession.SessionImage) {
        h = Math.max(h, ((UiSession.SessionImage) child).heightPx());
      } else if (child instanceof UiSession.SessionColorRect) {
        h = Math.max(h, ((UiSession.SessionColorRect) child).heightPx());
      } else if (child instanceof UiSession.SessionCheckBox) {
        h = Math.max(h, checkBoxHeight((UiSession.SessionCheckBox) child));
      } else if (child instanceof UiSession.SessionRadioGroup) {
        h = Math.max(h, measureRadioGroupHeight((UiSession.SessionRadioGroup) child));
      } else if (child instanceof UiSession.SessionDropdown) {
        h = Math.max(h, dropdownHeight());
      } else if (child instanceof UiSession.SessionList) {
        h = Math.max(h, measureListHeight((UiSession.SessionList) child));
      } else if (child instanceof UiSession.SessionTabs) {
        h = Math.max(h, measureTabsHeight((UiSession.SessionTabs) child, Float.POSITIVE_INFINITY));
      } else if (child instanceof UiSession.SessionVBox) {
        h = Math.max(h, measureVBoxHeight((UiSession.SessionVBox) child, Float.POSITIVE_INFINITY));
      } else if (child instanceof UiSession.SessionHBox) {
        h = Math.max(h, measureHBoxHeight((UiSession.SessionHBox) child));
      } else if (child instanceof UiSession.SessionGrid) {
        h = Math.max(h, measureGridHeight((UiSession.SessionGrid) child));
      } else if (child instanceof UiSession.SessionScroll) {
        UiSession.SessionScroll scroll = (UiSession.SessionScroll) child;
        h = Math.max(h, scroll.bounds != null ? scroll.bounds.height : session.minHit());
      } else if (child instanceof UiSession.SessionPanel) {
        h = Math.max(h, measureNestedPanelHeight((UiSession.SessionPanel) child, Float.POSITIVE_INFINITY));
      }
    }
    // STRETCH floors stretchable children (including Labels) to the min-hit height.
    // The HBox row must be at least that tall or the next VBox sibling paints over them.
    if ((box.align == Align.STRETCH || box.align == null) && hasStretchableHBoxChild(box)) {
      h = Math.max(h, session.minHit());
    }
    return h;
  }

  boolean hasStretchableHBoxChild(UiSession.SessionHBox box) {
    for (UiSession.SessionRoot child : box.children) {
      if (!child.visible) {
        continue;
      }
      if (child instanceof UiSession.SessionButton
          || child instanceof UiSession.SessionLabel
          || child instanceof UiSession.SessionToggle
          || child instanceof UiSession.SessionSlider
          || child instanceof UiSession.SessionTextField
          || child instanceof UiSession.SessionProgressBar
          || child instanceof UiSession.SessionCheckBox) {
        return true;
      }
    }
    return false;
  }

  float measureVBoxHeight(UiSession.SessionVBox box, float maxW) {
    float pad = session.padOf(box.padLogical, session.uiScale);
    float innerW = Math.max(0f, maxW - 2f * pad);
    float gap = session.gapOf(box);
    float height = 0f;
    boolean any = false;
    for (UiSession.SessionRoot child : box.children) {
      if (!child.visible) {
        continue;
      }
      if (any) {
        height += gap;
      }
      if (child instanceof UiSession.SessionButton) {
        height += buttonHeight((UiSession.SessionButton) child);
      } else if (child instanceof UiSession.SessionLabel) {
        height += labelHeightFor((UiSession.SessionLabel) child, innerW);
      } else if (child instanceof UiSession.SessionToggle) {
        height += toggleHeight();
      } else if (child instanceof UiSession.SessionSlider) {
        height += sliderHeight();
      } else if (child instanceof UiSession.SessionTextField) {
        height += textFieldHeight();
      } else if (child instanceof UiSession.SessionProgressBar) {
        height += progressHeight();
      } else if (child instanceof UiSession.SessionImage) {
        height += ((UiSession.SessionImage) child).heightPx();
      } else if (child instanceof UiSession.SessionColorRect) {
        height += ((UiSession.SessionColorRect) child).heightPx();
      } else if (child instanceof UiSession.SessionCheckBox) {
        height += checkBoxHeight((UiSession.SessionCheckBox) child);
      } else if (child instanceof UiSession.SessionRadioGroup) {
        height += measureRadioGroupHeight((UiSession.SessionRadioGroup) child, innerW);
      } else if (child instanceof UiSession.SessionDropdown) {
        height += dropdownHeight();
      } else if (child instanceof UiSession.SessionList) {
        height += measureListHeight((UiSession.SessionList) child);
      } else if (child instanceof UiSession.SessionTabs) {
        height += measureTabsHeight((UiSession.SessionTabs) child, innerW);
      } else if (child instanceof UiSession.SessionHBox) {
        UiSession.SessionHBox row = (UiSession.SessionHBox) child;
        height += measureHBoxHeight(row) + 2f * session.padOf(row.padLogical, session.uiScale);
      } else if (child instanceof UiSession.SessionVBox) {
        height += measureVBoxHeight((UiSession.SessionVBox) child, innerW);
      } else if (child instanceof UiSession.SessionGrid) {
        height += measureGridHeight((UiSession.SessionGrid) child);
      } else if (child instanceof UiSession.SessionScroll) {
        UiSession.SessionScroll scroll = (UiSession.SessionScroll) child;
        height += scroll.bounds != null ? scroll.bounds.height : session.minHit();
      } else if (child instanceof UiSession.SessionSpacer) {
        height += ((UiSession.SessionSpacer) child).mainPx();
      } else if (child instanceof UiSession.SessionPanel) {
        height += measureNestedPanelHeight((UiSession.SessionPanel) child, innerW);
      }
      any = true;
    }
    return height + 2f * pad;
  }

  float buttonHeight(UiSession.SessionButton button) {
    // Glyph metrics already include uiScale via FontUiMeasure; only chrome pad scales here.
    return Math.max(session.minHit(), session.measure.lineHeight(button.role) + UiSession.BUTTON_PAD * session.uiScale);
  }

  float buttonWidth(UiSession.SessionButton button) {
    float textW = session.measure.advance(button.labelText, button.role) + UiSession.BUTTON_PAD * 2f * session.uiScale;
    if (button.hasIcon()) {
      textW += UiSession.BUTTON_ICON * session.uiScale + UiSession.BUTTON_PAD * 0.5f * session.uiScale;
    }
    return Math.max(session.minHit(), textW);
  }

  float labelHeight(UiSession.SessionLabel label) {
    return session.measure.lineHeight(label.role);
  }

  /**
   * Single-line height, or wrapped line count times line height when {@code wrap} is on and {@code
   * maxW} is narrower than the natural advance plus pad.
   */
  float labelHeightFor(UiSession.SessionLabel label, float maxW) {
    float line = session.measure.lineHeight(label.role);
    if (!label.wrap) {
      return line;
    }
    float natural = labelWidth(label);
    float assigned = Math.min(maxW, natural);
    if (!(assigned + 0.01f < natural)) {
      return line;
    }
    float contentW = Math.max(0f, assigned - UiSession.BUTTON_PAD * session.uiScale);
    return line * Math.max(1, wrapLines(label.text, label.role, contentW).size());
  }

  List<String> wrapLines(String text, TextStyle.Role role, float maxWidth) {
    List<String> lines = new ArrayList<String>();
    if (text == null || text.isEmpty()) {
      lines.add("");
      return lines;
    }
    if (!(maxWidth > 0f)) {
      lines.add(text);
      return lines;
    }
    String[] paragraphs = text.split("\n", -1);
    for (int p = 0; p < paragraphs.length; p++) {
      wrapParagraph(paragraphs[p], role, maxWidth, lines);
    }
    if (lines.isEmpty()) {
      lines.add("");
    }
    return lines;
  }

  void wrapParagraph(String paragraph, TextStyle.Role role, float maxWidth, List<String> lines) {
    if (paragraph.isEmpty()) {
      lines.add("");
      return;
    }
    String[] words = paragraph.split(" ", -1);
    StringBuilder current = new StringBuilder();
    for (int i = 0; i < words.length; i++) {
      String word = words[i];
      if (word.isEmpty()) {
        continue;
      }
      String candidate = current.length() == 0 ? word : current.toString() + " " + word;
      if (session.measure.advance(candidate, role) <= maxWidth + 0.01f) {
        current.setLength(0);
        current.append(candidate);
        continue;
      }
      if (current.length() > 0) {
        lines.add(current.toString());
        current.setLength(0);
      }
      if (session.measure.advance(word, role) <= maxWidth + 0.01f) {
        current.append(word);
        continue;
      }
      String rest = word;
      while (!rest.isEmpty()) {
        int fit = longestPrefix(rest, role, maxWidth);
        if (fit <= 0) {
          lines.add(rest);
          break;
        }
        if (fit >= rest.length()) {
          current.append(rest);
          break;
        }
        lines.add(rest.substring(0, fit));
        rest = rest.substring(fit);
      }
    }
    if (current.length() > 0) {
      lines.add(current.toString());
    }
  }

  int longestPrefix(String text, TextStyle.Role role, float maxWidth) {
    int lo = 0;
    int hi = text.length();
    while (lo < hi) {
      int mid = (lo + hi + 1) / 2;
      if (session.measure.advance(text.substring(0, mid), role) <= maxWidth + 0.01f) {
        lo = mid;
      } else {
        hi = mid - 1;
      }
    }
    return lo;
  }

  static String joinLines(List<String> lines) {
    StringBuilder joined = new StringBuilder();
    for (int i = 0; i < lines.size(); i++) {
      if (i > 0) {
        joined.append('\n');
      }
      joined.append(lines.get(i));
    }
    return joined.toString();
  }

  float labelWidth(UiSession.SessionLabel label) {
    return session.measure.advance(label.text, label.role) + UiSession.BUTTON_PAD * session.uiScale;
  }

  float textSizePx(TextStyle.Role role) {
    TextStyle.Role safe = role == null ? TextStyle.Role.BODY : role;
    return session.theme.styleFor(safe).size * session.uiScale;
  }

  float toggleHeight() {
    return UiSession.MIN_HIT * session.uiScale;
  }

  float toggleWidth() {
    return Math.max(session.minHit(), 72f * session.uiScale);
  }

  float sliderHeight() {
    return UiSession.MIN_HIT * session.uiScale;
  }

  float sliderWidth() {
    return Math.max(session.minHit(), 160f * session.uiScale);
  }

  float textFieldHeight() {
    return UiSession.MIN_HIT * session.uiScale;
  }

  float textFieldWidth() {
    return Math.max(session.minHit(), 200f * session.uiScale);
  }

  float progressHeight() {
    return sliderHeight();
  }

  float progressWidth() {
    return sliderWidth();
  }

  float measureRadioGroupHeight(UiSession.SessionRadioGroup group) {
    return measureRadioGroupHeight(group, Float.POSITIVE_INFINITY);
  }

  float measureRadioGroupHeight(UiSession.SessionRadioGroup group, float maxW) {
    if (group.orientation == RadioGroup.Orientation.HORIZONTAL && !group.wrap) {
      return radioRowHeight(group);
    }
    if (group.orientation == RadioGroup.Orientation.HORIZONTAL && group.wrap) {
      return measureWrappedRadioGroupHeight(group, maxW);
    }
    float gap = UiSession.CHILD_GAP * session.uiScale;
    float height = 0f;
    boolean any = false;
    for (UiSession.SessionRadio radio : group.radios) {
      if (any) {
        height += gap;
      }
      height += radioHeight(radio);
      any = true;
    }
    return height;
  }

  float measureRadioGroupWidth(UiSession.SessionRadioGroup group) {
    if (group.orientation == RadioGroup.Orientation.HORIZONTAL) {
      float gap = UiSession.CHILD_GAP * session.uiScale;
      float w = 0f;
      boolean any = false;
      for (UiSession.SessionRadio radio : group.radios) {
        if (!radio.visible) {
          continue;
        }
        if (any) {
          w += gap;
        }
        w += radioWidth(radio);
        any = true;
      }
      return Math.max(session.minHit(), w);
    }
    float w = 0f;
    for (UiSession.SessionRadio radio : group.radios) {
      w = Math.max(w, radioWidth(radio));
    }
    return Math.max(session.minHit(), w);
  }

  float radioRowHeight(UiSession.SessionRadioGroup group) {
    float h = 0f;
    for (UiSession.SessionRadio radio : group.radios) {
      if (radio.visible) {
        h = Math.max(h, radioHeight(radio));
      }
    }
    return h;
  }

  float measureWrappedRadioGroupHeight(UiSession.SessionRadioGroup group, float maxW) {
    float gap = UiSession.CHILD_GAP * session.uiScale;
    float cursorX = 0f;
    float rowH = 0f;
    float height = 0f;
    boolean rowOpen = false;
    for (UiSession.SessionRadio radio : group.radios) {
      if (!radio.visible) {
        continue;
      }
      float rw = Math.max(session.minHit(), radioWidth(radio));
      float rh = radioHeight(radio);
      if (rowOpen && Float.isFinite(maxW) && cursorX + rw > maxW) {
        height += rowH + gap;
        cursorX = 0f;
        rowH = 0f;
        rowOpen = false;
      }
      cursorX += rw + gap;
      rowH = Math.max(rowH, rh);
      rowOpen = true;
    }
    if (rowOpen) {
      height += rowH;
    }
    return height;
  }

  float checkBoxHeight(UiSession.SessionCheckBox checkBox) {
    return Math.max(session.minHit(), session.measure.lineHeight(TextStyle.Role.BODY) + UiSession.BUTTON_PAD * session.uiScale);
  }

  float checkBoxWidth(UiSession.SessionCheckBox checkBox) {
    float box = 24f * session.uiScale;
    float gap = UiSession.CHILD_GAP * session.uiScale;
    float textW = session.measure.advance(checkBox.labelText, TextStyle.Role.BODY) + UiSession.BUTTON_PAD * session.uiScale;
    return Math.max(session.minHit(), box + gap + textW);
  }

  float radioHeight(UiSession.SessionRadio radio) {
    return Math.max(session.minHit(), session.measure.lineHeight(TextStyle.Role.BODY) + UiSession.BUTTON_PAD * session.uiScale);
  }

  float radioWidth(UiSession.SessionRadio radio) {
    float textW = session.measure.advance(radio.labelText, TextStyle.Role.BODY);
    if (radio.variation != null) {
      return Math.max(session.minHit(), textW + radioHeight(radio));
    }
    float box = 24f * session.uiScale;
    float gap = UiSession.CHILD_GAP * session.uiScale;
    textW += UiSession.BUTTON_PAD * session.uiScale;
    return Math.max(session.minHit(), box + gap + textW);
  }

  float layoutVBox(UiSession.SessionVBox box, float x, float y, float maxW) {
    return layoutVBox(box, x, y, maxW, -1f);
  }

  float layoutVBox(UiSession.SessionVBox box, float x, float y, float maxW, float remainingH) {
    float pad = session.padOf(box.padLogical, session.uiScale);
    float innerX = x + pad;
    float innerY = y + pad;
    float innerW = Math.max(0f, maxW - 2f * pad);
    float innerRemainingH =
        remainingH > 0f ? Math.max(0f, remainingH - 2f * pad) : remainingH;
    float gap = session.gapOf(box);
    int n = box.children.size();
    float[] naturals = new float[n];
    int expandCount = 0;
    float naturalSum = 0f;
    int visibleCount = 0;
    for (int i = 0; i < n; i++) {
      UiSession.SessionRoot child = box.children.get(i);
      if (!child.visible) {
        naturals[i] = 0f;
        continue;
      }
      visibleCount++;
      float h = naturalMainHeight(child, innerW);
      naturals[i] = h;
      naturalSum += h;
      if (box.expands(child)) {
        expandCount++;
      }
    }
    float gaps = visibleCount > 1 ? gap * (visibleCount - 1) : 0f;
    float leftover = 0f;
    if (expandCount > 0 && innerRemainingH > 0f) {
      leftover = Math.max(0f, innerRemainingH - naturalSum - gaps);
    }
    float extra = expandCount > 0 ? leftover / expandCount : 0f;

    float cursor = innerY;
    float maxChildW = 0f;
    for (int i = 0; i < n; i++) {
      UiSession.SessionRoot child = box.children.get(i);
      if (!child.visible) {
        child.bounds = null;
        continue;
      }
      float main = naturals[i] + (box.expands(child) ? extra : 0f);
      float after = layoutVBoxChild(box, child, innerX, cursor, innerW, main, box.align);
      if (child.bounds != null) {
        maxChildW = Math.max(maxChildW, child.bounds.width);
      }
      cursor = after;
    }
    if (visibleCount > 0) {
      cursor -= gap;
    }
    float height = Math.max(0f, cursor - innerY);
    float contentW = maxChildW + 2f * pad;
    float boxW = contentW;
    if (maxW > 0f && maxW < Float.POSITIVE_INFINITY) {
      boxW = Math.max(contentW, maxW);
    }
    box.bounds =
        new UiBounds(
            x,
            y,
            Math.max(session.minHit(), boxW),
            Math.max(0f, height + 2f * pad));
    session.recorder.onLayout(box.id, box.bounds.x, box.bounds.y, box.bounds.width, box.bounds.height);
    return cursor + pad + gap;
  }

  float layoutVBoxChild(
      UiSession.SessionVBox box, UiSession.SessionRoot child, float x, float y, float maxW, float mainH, Align align) {
    float gap = session.gapOf(box);
    if (child instanceof UiSession.SessionButton) {
      UiSession.SessionButton btn = (UiSession.SessionButton) child;
      btn.resolveIcon();
      float natural = buttonWidth(btn);
      float bw = Math.min(maxW, natural);
      float bh = Math.max(session.minHit(), box.expands(child) ? mainH : buttonHeight(btn));
      bw = Math.max(session.minHit(), bw);
      btn.ellipsize = bw + 0.01f < natural;
      float cx = crossAxisX(x, maxW, bw, align);
      btn.bounds = new UiBounds(cx, y, bw, bh);
      session.recorder.onLayout(btn.id, btn.bounds.x, btn.bounds.y, btn.bounds.width, btn.bounds.height);
      return y + bh + gap;
    }
    if (child instanceof UiSession.SessionLabel) {
      UiSession.SessionLabel lbl = (UiSession.SessionLabel) child;
      float natural = labelWidth(lbl);
      float lw = Math.min(maxW, natural);
      float lh = box.expands(child) ? mainH : labelHeightFor(lbl, maxW);
      lbl.ellipsize = !lbl.wrap && lw + 0.01f < natural;
      float cx = crossAxisX(x, maxW, lw, align);
      lbl.bounds = new UiBounds(cx, y, lw, lh);
      session.recorder.onLayout(lbl.id, lbl.bounds.x, lbl.bounds.y, lbl.bounds.width, lbl.bounds.height);
      return y + lh + gap;
    }
    if (child instanceof UiSession.SessionToggle) {
      UiSession.SessionToggle toggle = (UiSession.SessionToggle) child;
      float tw = Math.min(maxW, toggleWidth());
      float th = Math.max(session.minHit(), box.expands(child) ? mainH : toggleHeight());
      tw = Math.max(session.minHit(), tw);
      float cx = crossAxisX(x, maxW, tw, align);
      toggle.bounds = new UiBounds(cx, y, tw, th);
      session.recorder.onLayout(
          toggle.id, toggle.bounds.x, toggle.bounds.y, toggle.bounds.width, toggle.bounds.height);
      return y + th + gap;
    }
    if (child instanceof UiSession.SessionSlider) {
      UiSession.SessionSlider slider = (UiSession.SessionSlider) child;
      slider.validateRange();
      float sw = Math.min(maxW, sliderWidth());
      float sh = Math.max(session.minHit(), box.expands(child) ? mainH : sliderHeight());
      sw = Math.max(session.minHit(), sw);
      float cx = crossAxisX(x, maxW, sw, align);
      slider.bounds = new UiBounds(cx, y, sw, sh);
      session.recorder.onLayout(
          slider.id, slider.bounds.x, slider.bounds.y, slider.bounds.width, slider.bounds.height);
      return y + sh + gap;
    }
    if (child instanceof UiSession.SessionTextField) {
      UiSession.SessionTextField field = (UiSession.SessionTextField) child;
      float fw = Math.min(maxW, textFieldWidth());
      float fh = Math.max(session.minHit(), box.expands(child) ? mainH : textFieldHeight());
      fw = Math.max(session.minHit(), fw);
      float cx = crossAxisX(x, maxW, fw, align);
      field.bounds = new UiBounds(cx, y, fw, fh);
      session.recorder.onLayout(
          field.id, field.bounds.x, field.bounds.y, field.bounds.width, field.bounds.height);
      return y + fh + gap;
    }
    if (child instanceof UiSession.SessionProgressBar) {
      UiSession.SessionProgressBar progress = (UiSession.SessionProgressBar) child;
      progress.validateRange();
      float pw = Math.min(maxW, progressWidth());
      float ph = Math.max(session.minHit(), box.expands(child) ? mainH : progressHeight());
      pw = Math.max(session.minHit(), pw);
      float cx = crossAxisX(x, maxW, pw, align);
      progress.bounds = new UiBounds(cx, y, pw, ph);
      session.recorder.onLayout(
          progress.id,
          progress.bounds.x,
          progress.bounds.y,
          progress.bounds.width,
          progress.bounds.height);
      return y + ph + gap;
    }
    if (child instanceof UiSession.SessionImage) {
      UiSession.SessionImage image = (UiSession.SessionImage) child;
      float iw = image.widthPx();
      float ih = image.heightPx();
      Align place = align == Align.STRETCH || align == null ? Align.START : align;
      float cx = crossAxisX(x, maxW, iw, place);
      placeImage(image, cx, y);
      return y + ih + gap;
    }
    if (child instanceof UiSession.SessionColorRect) {
      UiSession.SessionColorRect fill = (UiSession.SessionColorRect) child;
      float fw = fill.widthPx();
      float fh = fill.heightPx();
      Align place = align == Align.STRETCH || align == null ? Align.START : align;
      float cx = crossAxisX(x, maxW, fw, place);
      placeColorRect(fill, cx, y);
      return y + fh + gap;
    }
    if (child instanceof UiSession.SessionCheckBox) {
      UiSession.SessionCheckBox checkBox = (UiSession.SessionCheckBox) child;
      float natural = checkBoxWidth(checkBox);
      float cw = Math.min(maxW, natural);
      float ch = Math.max(session.minHit(), box.expands(child) ? mainH : checkBoxHeight(checkBox));
      cw = Math.max(session.minHit(), cw);
      float cx = crossAxisX(x, maxW, cw, align);
      checkBox.bounds = new UiBounds(cx, y, cw, ch);
      session.recorder.onLayout(
          checkBox.id,
          checkBox.bounds.x,
          checkBox.bounds.y,
          checkBox.bounds.width,
          checkBox.bounds.height);
      return y + ch + gap;
    }
    if (child instanceof UiSession.SessionRadioGroup) {
      float after = layoutRadioGroup((UiSession.SessionRadioGroup) child, x, y, maxW);
      return after - session.flowGap() + gap;
    }
    if (child instanceof UiSession.SessionDropdown) {
      float after = layoutDropdown((UiSession.SessionDropdown) child, x, y, maxW);
      return after + gap;
    }
    if (child instanceof UiSession.SessionList) {
      float after = layoutList((UiSession.SessionList) child, x, y, maxW, mainH);
      return after + gap;
    }
    if (child instanceof UiSession.SessionTabs) {
      float after = layoutTabs((UiSession.SessionTabs) child, x, y, maxW, mainH);
      return after + gap;
    }
    if (child instanceof UiSession.SessionRadio) {
      throw new EngineException("Radio must be under a RadioGroup");
    }
    if (child instanceof UiSession.SessionHBox) {
      UiSession.SessionHBox nested = (UiSession.SessionHBox) child;
      float after = layoutHBox(nested, x, y, maxW);
      return after - session.gapOf(nested) + gap;
    }
    if (child instanceof UiSession.SessionVBox) {
      UiSession.SessionVBox nested = (UiSession.SessionVBox) child;
      float after = layoutVBox(nested, x, y, maxW);
      return after - session.gapOf(nested) + gap;
    }
    if (child instanceof UiSession.SessionGrid) {
      UiSession.SessionGrid nested = (UiSession.SessionGrid) child;
      float after = layoutGrid(nested, x, y, maxW);
      return after - session.gapOf(nested) + gap;
    }
    if (child instanceof UiSession.SessionScroll) {
      float viewportH = box.expands(child) ? Math.max(session.minHit(), mainH) : Math.max(session.minHit(), maxW);
      float after = layoutScroll((UiSession.SessionScroll) child, x, y, maxW, viewportH);
      return after - session.flowGap() + gap;
    }
    if (child instanceof UiSession.SessionSpacer) {
      UiSession.SessionSpacer spacer = (UiSession.SessionSpacer) child;
      float h = mainH;
      spacer.bounds = new UiBounds(x, y, 0f, h);
      session.recorder.onLayout(
          spacer.id, spacer.bounds.x, spacer.bounds.y, spacer.bounds.width, spacer.bounds.height);
      return y + h + gap;
    }
    if (child instanceof UiSession.SessionPanel) {
      float after = layoutNestedPanel((UiSession.SessionPanel) child, x, y, maxW);
      return after + gap;
    }
    if (child instanceof UiSession.SessionModal) {
      throw new EngineException("nested Modal is not allowed");
    }
    throw UiSession.unknownChild(child);
  }

  float layoutRadioGroup(UiSession.SessionRadioGroup group, float x, float y, float maxW) {
    if (group.wrap && group.orientation == RadioGroup.Orientation.VERTICAL) {
      throw new EngineException("RadioGroup wrap requires HORIZONTAL orientation");
    }
    if (group.orientation == RadioGroup.Orientation.HORIZONTAL) {
      if (group.wrap) {
        return layoutWrappedRadioGroup(group, x, y, maxW);
      }
      return layoutHorizontalRadioGroup(group, x, y, maxW);
    }
    float cursor = y;
    float gap = UiSession.CHILD_GAP * session.uiScale;
    float maxChildW = 0f;
    for (UiSession.SessionRadio radio : group.radios) {
      if (!radio.visible) {
        radio.bounds = null;
        continue;
      }
      float natural = radioWidth(radio);
      float rw = radio.variation != null ? natural : Math.min(maxW, natural);
      float rh = radioHeight(radio);
      rw = Math.max(session.minHit(), rw);
      rh = Math.max(session.minHit(), rh);
      radio.bounds = new UiBounds(x, cursor, rw, rh);
      session.recorder.onLayout(
          radio.id, radio.bounds.x, radio.bounds.y, radio.bounds.width, radio.bounds.height);
      maxChildW = Math.max(maxChildW, rw);
      cursor += rh + gap;
    }
    if (!group.radios.isEmpty()) {
      cursor -= gap;
    }
    float height = Math.max(0f, cursor - y);
    group.bounds = new UiBounds(x, y, Math.max(session.minHit(), maxChildW), Math.max(0f, height));
    session.recorder.onLayout(
        group.id, group.bounds.x, group.bounds.y, group.bounds.width, group.bounds.height);
    return cursor + gap;
  }

  float layoutHorizontalRadioGroup(
      UiSession.SessionRadioGroup group, float x, float y, float maxW) {
    float gap = UiSession.CHILD_GAP * session.uiScale;
    float cursorX = x;
    float rowH = 0f;
    float usedW = 0f;
    boolean any = false;
    for (UiSession.SessionRadio radio : group.radios) {
      if (!radio.visible) {
        radio.bounds = null;
        continue;
      }
      float rw = Math.max(session.minHit(), radioWidth(radio));
      float rh = Math.max(session.minHit(), radioHeight(radio));
      if (any) {
        cursorX += gap;
      }
      radio.bounds = new UiBounds(cursorX, y, rw, rh);
      session.recorder.onLayout(
          radio.id, radio.bounds.x, radio.bounds.y, radio.bounds.width, radio.bounds.height);
      cursorX += rw;
      rowH = Math.max(rowH, rh);
      usedW = cursorX - x;
      any = true;
    }
    group.bounds =
        new UiBounds(x, y, Math.max(session.minHit(), usedW), Math.max(0f, rowH));
    session.recorder.onLayout(
        group.id, group.bounds.x, group.bounds.y, group.bounds.width, group.bounds.height);
    return y + rowH + gap;
  }

  float layoutWrappedRadioGroup(
      UiSession.SessionRadioGroup group, float x, float y, float maxW) {
    float gap = UiSession.CHILD_GAP * session.uiScale;
    float cursorX = x;
    float cursorY = y;
    float rowH = 0f;
    float maxRight = x;
    boolean rowOpen = false;
    for (UiSession.SessionRadio radio : group.radios) {
      if (!radio.visible) {
        radio.bounds = null;
        continue;
      }
      float rw = Math.max(session.minHit(), radioWidth(radio));
      float rh = Math.max(session.minHit(), radioHeight(radio));
      if (rowOpen && cursorX + rw > x + maxW + 0.01f) {
        cursorY += rowH + gap;
        cursorX = x;
        rowH = 0f;
        rowOpen = false;
      }
      radio.bounds = new UiBounds(cursorX, cursorY, rw, rh);
      session.recorder.onLayout(
          radio.id, radio.bounds.x, radio.bounds.y, radio.bounds.width, radio.bounds.height);
      cursorX += rw + gap;
      rowH = Math.max(rowH, rh);
      maxRight = Math.max(maxRight, radio.bounds.x + radio.bounds.width);
      rowOpen = true;
    }
    float height = rowOpen ? (cursorY + rowH - y) : 0f;
    float width = Math.max(session.minHit(), maxRight - x);
    group.bounds = new UiBounds(x, y, width, Math.max(0f, height));
    session.recorder.onLayout(
        group.id, group.bounds.x, group.bounds.y, group.bounds.width, group.bounds.height);
    return y + height + gap;
  }

  float layoutHBox(UiSession.SessionHBox box, float x, float y, float maxW) {
    float pad = session.padOf(box.padLogical, session.uiScale);
    float innerX = x + pad;
    float innerY = y + pad;
    float innerW = Math.max(0f, maxW - 2f * pad);
    float gap = session.gapOf(box);
    float rowH = measureHBoxHeight(box);
    int n = box.children.size();
    float[] naturals = new float[n];
    int expandCount = 0;
    float naturalSum = 0f;
    int visibleCount = 0;
    for (int i = 0; i < n; i++) {
      UiSession.SessionRoot child = box.children.get(i);
      if (!child.visible) {
        naturals[i] = 0f;
        continue;
      }
      visibleCount++;
      float w = naturalMainWidth(child);
      naturals[i] = w;
      naturalSum += w;
      if (box.expands(child)) {
        expandCount++;
      }
    }
    float gaps = visibleCount > 1 ? gap * (visibleCount - 1) : 0f;
    float leftover = expandCount > 0 ? Math.max(0f, innerW - naturalSum - gaps) : 0f;
    float extra = expandCount > 0 ? leftover / expandCount : 0f;

    float cursor = innerX;
    for (int i = 0; i < n; i++) {
      UiSession.SessionRoot child = box.children.get(i);
      if (!child.visible) {
        child.bounds = null;
        continue;
      }
      float main = naturals[i] + (box.expands(child) ? extra : 0f);
      layoutHBoxChild(
          box, child, cursor, innerY, main, rowH, innerW - (cursor - innerX), box.align);
      float used = child.bounds != null ? child.bounds.width : main;
      cursor += used + gap;
    }
    if (visibleCount > 0) {
      cursor -= gap;
    }
    float innerWidth =
        expandCount > 0
            ? Math.max(innerW, Math.max(0f, cursor - innerX))
            : Math.max(0f, cursor - innerX);
    box.bounds = new UiBounds(x, y, innerWidth + 2f * pad, rowH + 2f * pad);
    session.recorder.onLayout(box.id, box.bounds.x, box.bounds.y, box.bounds.width, box.bounds.height);
    return y + rowH + 2f * pad + gap;
  }

  void layoutHBoxChild(
      UiSession.SessionHBox box,
      UiSession.SessionRoot child,
      float x,
      float y,
      float mainW,
      float rowH,
      float nestedMaxW,
      Align align) {
    if (child instanceof UiSession.SessionButton) {
      UiSession.SessionButton btn = (UiSession.SessionButton) child;
      btn.resolveIcon();
      float bw = Math.max(session.minHit(), mainW);
      float naturalH = buttonHeight(btn);
      float bh = crossAxisSize(rowH, naturalH, align);
      float cy = crossAxisY(y, rowH, bh, align);
      btn.ellipsize = false;
      btn.bounds = new UiBounds(x, cy, bw, bh);
      session.recorder.onLayout(btn.id, btn.bounds.x, btn.bounds.y, btn.bounds.width, btn.bounds.height);
      return;
    }
    if (child instanceof UiSession.SessionLabel) {
      UiSession.SessionLabel lbl = (UiSession.SessionLabel) child;
      float lw = mainW;
      float naturalH = labelHeight(lbl);
      float lh = crossAxisSize(rowH, naturalH, align);
      float cy = crossAxisY(y, rowH, lh, align);
      lbl.ellipsize = false;
      lbl.bounds = new UiBounds(x, cy, lw, lh);
      session.recorder.onLayout(lbl.id, lbl.bounds.x, lbl.bounds.y, lbl.bounds.width, lbl.bounds.height);
      return;
    }
    if (child instanceof UiSession.SessionToggle) {
      UiSession.SessionToggle toggle = (UiSession.SessionToggle) child;
      float tw = Math.max(session.minHit(), mainW);
      float naturalH = toggleHeight();
      float th = crossAxisSize(rowH, naturalH, align);
      float cy = crossAxisY(y, rowH, th, align);
      toggle.bounds = new UiBounds(x, cy, tw, th);
      session.recorder.onLayout(
          toggle.id, toggle.bounds.x, toggle.bounds.y, toggle.bounds.width, toggle.bounds.height);
      return;
    }
    if (child instanceof UiSession.SessionSlider) {
      UiSession.SessionSlider slider = (UiSession.SessionSlider) child;
      slider.validateRange();
      float sw = Math.max(session.minHit(), mainW);
      float naturalH = sliderHeight();
      float sh = crossAxisSize(rowH, naturalH, align);
      float cy = crossAxisY(y, rowH, sh, align);
      slider.bounds = new UiBounds(x, cy, sw, sh);
      session.recorder.onLayout(
          slider.id, slider.bounds.x, slider.bounds.y, slider.bounds.width, slider.bounds.height);
      return;
    }
    if (child instanceof UiSession.SessionTextField) {
      UiSession.SessionTextField field = (UiSession.SessionTextField) child;
      float fw = Math.max(session.minHit(), mainW);
      float naturalH = textFieldHeight();
      float fh = crossAxisSize(rowH, naturalH, align);
      float cy = crossAxisY(y, rowH, fh, align);
      field.bounds = new UiBounds(x, cy, fw, fh);
      session.recorder.onLayout(
          field.id, field.bounds.x, field.bounds.y, field.bounds.width, field.bounds.height);
      return;
    }
    if (child instanceof UiSession.SessionProgressBar) {
      UiSession.SessionProgressBar progress = (UiSession.SessionProgressBar) child;
      progress.validateRange();
      float pw = Math.max(session.minHit(), mainW);
      float naturalH = progressHeight();
      float ph = crossAxisSize(rowH, naturalH, align);
      float cy = crossAxisY(y, rowH, ph, align);
      progress.bounds = new UiBounds(x, cy, pw, ph);
      session.recorder.onLayout(
          progress.id,
          progress.bounds.x,
          progress.bounds.y,
          progress.bounds.width,
          progress.bounds.height);
      return;
    }
    if (child instanceof UiSession.SessionImage) {
      UiSession.SessionImage image = (UiSession.SessionImage) child;
      float ih = image.heightPx();
      Align place = align == Align.STRETCH || align == null ? Align.START : align;
      float cy = crossAxisY(y, rowH, ih, place);
      placeImage(image, x, cy);
      return;
    }
    if (child instanceof UiSession.SessionColorRect) {
      UiSession.SessionColorRect fill = (UiSession.SessionColorRect) child;
      float fh = fill.heightPx();
      Align place = align == Align.STRETCH || align == null ? Align.START : align;
      float cy = crossAxisY(y, rowH, fh, place);
      placeColorRect(fill, x, cy);
      return;
    }
    if (child instanceof UiSession.SessionCheckBox) {
      UiSession.SessionCheckBox checkBox = (UiSession.SessionCheckBox) child;
      float cw = Math.max(session.minHit(), mainW);
      float naturalH = checkBoxHeight(checkBox);
      float ch = crossAxisSize(rowH, naturalH, align);
      float cy = crossAxisY(y, rowH, ch, align);
      checkBox.bounds = new UiBounds(x, cy, cw, ch);
      session.recorder.onLayout(
          checkBox.id,
          checkBox.bounds.x,
          checkBox.bounds.y,
          checkBox.bounds.width,
          checkBox.bounds.height);
      return;
    }
    if (child instanceof UiSession.SessionRadioGroup) {
      layoutRadioGroup(
          (UiSession.SessionRadioGroup) child, x, y, Math.max(0f, Math.min(nestedMaxW, mainW)));
      return;
    }
    if (child instanceof UiSession.SessionDropdown) {
      layoutDropdown(
          (UiSession.SessionDropdown) child, x, y, Math.max(0f, Math.min(nestedMaxW, mainW)));
      return;
    }
    if (child instanceof UiSession.SessionList) {
      layoutList(
          (UiSession.SessionList) child, x, y, Math.max(0f, Math.min(nestedMaxW, mainW)), rowH);
      return;
    }
    if (child instanceof UiSession.SessionTabs) {
      layoutTabs(
          (UiSession.SessionTabs) child, x, y, Math.max(0f, Math.min(nestedMaxW, mainW)), rowH);
      return;
    }
    if (child instanceof UiSession.SessionRadio) {
      throw new EngineException("Radio must be under a RadioGroup");
    }
    if (child instanceof UiSession.SessionVBox) {
      layoutVBox((UiSession.SessionVBox) child, x, y, Math.max(0f, Math.min(nestedMaxW, mainW)));
      return;
    }
    if (child instanceof UiSession.SessionHBox) {
      layoutHBox((UiSession.SessionHBox) child, x, y, Math.max(0f, Math.min(nestedMaxW, mainW)));
      return;
    }
    if (child instanceof UiSession.SessionGrid) {
      layoutGrid((UiSession.SessionGrid) child, x, y, Math.max(0f, Math.min(nestedMaxW, mainW)));
      return;
    }
    if (child instanceof UiSession.SessionSpacer) {
      UiSession.SessionSpacer spacer = (UiSession.SessionSpacer) child;
      spacer.bounds = new UiBounds(x, y, mainW, 0f);
      session.recorder.onLayout(
          spacer.id, spacer.bounds.x, spacer.bounds.y, spacer.bounds.width, spacer.bounds.height);
      return;
    }
    if (child instanceof UiSession.SessionPanel) {
      layoutNestedPanel(
          (UiSession.SessionPanel) child, x, y, Math.max(0f, Math.min(nestedMaxW, mainW)));
      return;
    }
    if (child instanceof UiSession.SessionScroll) {
      return;
    }
    if (child instanceof UiSession.SessionModal) {
      throw new EngineException("nested Modal is not allowed");
    }
    throw UiSession.unknownChild(child);
  }

  float naturalMainWidth(UiSession.SessionRoot child) {
    if (child == null || !child.visible) {
      return 0f;
    }
    if (child instanceof UiSession.SessionButton) {
      return Math.max(session.minHit(), buttonWidth((UiSession.SessionButton) child));
    }
    if (child instanceof UiSession.SessionLabel) {
      return labelWidth((UiSession.SessionLabel) child);
    }
    if (child instanceof UiSession.SessionToggle) {
      return Math.max(session.minHit(), toggleWidth());
    }
    if (child instanceof UiSession.SessionSlider) {
      ((UiSession.SessionSlider) child).validateRange();
      return Math.max(session.minHit(), sliderWidth());
    }
    if (child instanceof UiSession.SessionTextField) {
      return Math.max(session.minHit(), textFieldWidth());
    }
    if (child instanceof UiSession.SessionProgressBar) {
      ((UiSession.SessionProgressBar) child).validateRange();
      return Math.max(session.minHit(), progressWidth());
    }
    if (child instanceof UiSession.SessionImage) {
      return ((UiSession.SessionImage) child).widthPx();
    }
    if (child instanceof UiSession.SessionColorRect) {
      return ((UiSession.SessionColorRect) child).widthPx();
    }
    if (child instanceof UiSession.SessionCheckBox) {
      return Math.max(session.minHit(), checkBoxWidth((UiSession.SessionCheckBox) child));
    }
    if (child instanceof UiSession.SessionRadioGroup) {
      return measureRadioGroupWidth((UiSession.SessionRadioGroup) child);
    }
    if (child instanceof UiSession.SessionDropdown) {
      return dropdownWidth((UiSession.SessionDropdown) child);
    }
    if (child instanceof UiSession.SessionList) {
      return measureListWidth((UiSession.SessionList) child);
    }
    if (child instanceof UiSession.SessionTabs) {
      return measureTabsWidth((UiSession.SessionTabs) child);
    }
    if (child instanceof UiSession.SessionRadio) {
      return Math.max(session.minHit(), radioWidth((UiSession.SessionRadio) child));
    }
    if (child instanceof UiSession.SessionVBox) {
      return measureVBoxWidth((UiSession.SessionVBox) child);
    }
    if (child instanceof UiSession.SessionHBox) {
      return measureHBoxWidth((UiSession.SessionHBox) child);
    }
    if (child instanceof UiSession.SessionGrid) {
      return measureGridWidth((UiSession.SessionGrid) child);
    }
    if (child instanceof UiSession.SessionSpacer) {
      return ((UiSession.SessionSpacer) child).mainPx();
    }
    if (child instanceof UiSession.SessionPanel) {
      return measureNestedPanelWidth((UiSession.SessionPanel) child);
    }
    return session.minHit();
  }

  float naturalMainHeight(UiSession.SessionRoot child, float maxW) {
    if (child == null || !child.visible) {
      return 0f;
    }
    if (child instanceof UiSession.SessionButton) {
      return Math.max(session.minHit(), buttonHeight((UiSession.SessionButton) child));
    }
    if (child instanceof UiSession.SessionLabel) {
      return labelHeightFor((UiSession.SessionLabel) child, maxW);
    }
    if (child instanceof UiSession.SessionToggle) {
      return Math.max(session.minHit(), toggleHeight());
    }
    if (child instanceof UiSession.SessionSlider) {
      return Math.max(session.minHit(), sliderHeight());
    }
    if (child instanceof UiSession.SessionTextField) {
      return Math.max(session.minHit(), textFieldHeight());
    }
    if (child instanceof UiSession.SessionProgressBar) {
      return Math.max(session.minHit(), progressHeight());
    }
    if (child instanceof UiSession.SessionImage) {
      return ((UiSession.SessionImage) child).heightPx();
    }
    if (child instanceof UiSession.SessionColorRect) {
      return ((UiSession.SessionColorRect) child).heightPx();
    }
    if (child instanceof UiSession.SessionCheckBox) {
      return Math.max(session.minHit(), checkBoxHeight((UiSession.SessionCheckBox) child));
    }
    if (child instanceof UiSession.SessionRadioGroup) {
      return measureRadioGroupHeight((UiSession.SessionRadioGroup) child, maxW);
    }
    if (child instanceof UiSession.SessionDropdown) {
      return dropdownHeight();
    }
    if (child instanceof UiSession.SessionList) {
      return measureListHeight((UiSession.SessionList) child);
    }
    if (child instanceof UiSession.SessionTabs) {
      return measureTabsHeight((UiSession.SessionTabs) child, maxW);
    }
    if (child instanceof UiSession.SessionRadio) {
      return Math.max(session.minHit(), radioHeight((UiSession.SessionRadio) child));
    }
    if (child instanceof UiSession.SessionVBox) {
      return measureVBoxHeight((UiSession.SessionVBox) child, maxW);
    }
    if (child instanceof UiSession.SessionHBox) {
      UiSession.SessionHBox row = (UiSession.SessionHBox) child;
      return measureHBoxHeight(row) + 2f * session.padOf(row.padLogical, session.uiScale);
    }
    if (child instanceof UiSession.SessionGrid) {
      return measureGridHeight((UiSession.SessionGrid) child);
    }
    if (child instanceof UiSession.SessionScroll) {
      UiSession.SessionScroll scroll = (UiSession.SessionScroll) child;
      if (scroll.requestedViewportHeight > 0f) {
        return Math.max(session.minHit(), scroll.requestedViewportHeight * session.uiScale);
      }
      return session.minHit();
    }
    if (child instanceof UiSession.SessionSpacer) {
      return ((UiSession.SessionSpacer) child).mainPx();
    }
    if (child instanceof UiSession.SessionPanel) {
      return measureNestedPanelHeight((UiSession.SessionPanel) child, maxW);
    }
    return session.minHit();
  }

  void requireGridColumns(UiSession.SessionGrid grid) {
    if (grid.columns == null || grid.columns.intValue() < 1) {
      throw new EngineException("Grid columns must be set to >= 1 before layout");
    }
  }

  float measureGridWidth(UiSession.SessionGrid grid) {
    requireGridColumns(grid);
    int cols = grid.columns.intValue();
    float pad = session.padOf(grid.padLogical, session.uiScale);
    float gap = session.gapOf(grid);
    int n = grid.children.size();
    if (n == 0) {
      return 2f * pad;
    }
    float[] colW = computeGridColumnWidths(grid, cols, n);
    float w = 0f;
    for (int c = 0; c < cols; c++) {
      if (c > 0) {
        w += gap;
      }
      w += colW[c];
    }
    return w + 2f * pad;
  }

  float measureGridHeight(UiSession.SessionGrid grid) {
    requireGridColumns(grid);
    int cols = grid.columns.intValue();
    float pad = session.padOf(grid.padLogical, session.uiScale);
    float gap = session.gapOf(grid);
    int n = grid.children.size();
    if (n == 0) {
      return 2f * pad;
    }
    int rows = (n + cols - 1) / cols;
    float[] colW = computeGridColumnWidths(grid, cols, n);
    float[] rowH = computeGridRowHeights(grid, cols, n, rows, colW);
    float h = 0f;
    for (int r = 0; r < rows; r++) {
      if (r > 0) {
        h += gap;
      }
      h += rowH[r];
    }
    return h + 2f * pad;
  }

  float[] computeGridColumnWidths(UiSession.SessionGrid grid, int cols, int n) {
    float[] colW = new float[cols];
    if (grid.cellSizeLogical != null) {
      float cell = grid.cellSizeLogical * session.uiScale;
      for (int c = 0; c < cols; c++) {
        colW[c] = cell;
      }
      return colW;
    }
    for (int i = 0; i < n; i++) {
      int c = i % cols;
      colW[c] = Math.max(colW[c], naturalMainWidth(grid.children.get(i)));
    }
    return colW;
  }

  float[] computeGridRowHeights(
      UiSession.SessionGrid grid, int cols, int n, int rows, float[] colW) {
    float[] rowH = new float[rows];
    if (grid.cellSizeLogical != null) {
      float cell = grid.cellSizeLogical * session.uiScale;
      for (int r = 0; r < rows; r++) {
        rowH[r] = cell;
      }
      return rowH;
    }
    for (int i = 0; i < n; i++) {
      int c = i % cols;
      int r = i / cols;
      rowH[r] = Math.max(rowH[r], naturalMainHeight(grid.children.get(i), colW[c]));
    }
    return rowH;
  }

  float layoutGrid(UiSession.SessionGrid grid, float x, float y, float maxW) {
    requireGridColumns(grid);
    int cols = grid.columns.intValue();
    float pad = session.padOf(grid.padLogical, session.uiScale);
    float gap = session.gapOf(grid);
    float innerX = x + pad;
    float innerY = y + pad;
    int n = grid.children.size();
    int rows = n == 0 ? 0 : (n + cols - 1) / cols;
    float[] colW = computeGridColumnWidths(grid, cols, n);
    float[] rowH = n == 0 ? new float[0] : computeGridRowHeights(grid, cols, n, rows, colW);

    float cursorY = innerY;
    for (int r = 0; r < rows; r++) {
      float cursorX = innerX;
      for (int c = 0; c < cols; c++) {
        int i = r * cols + c;
        if (i >= n) {
          break;
        }
        UiSession.SessionRoot gridChild = grid.children.get(i);
        if (gridChild.visible) {
          placeGridChild(gridChild, cursorX, cursorY, colW[c], rowH[r]);
        } else {
          gridChild.bounds = null;
        }
        cursorX += colW[c] + gap;
      }
      cursorY += rowH[r] + gap;
    }
    if (rows > 0) {
      cursorY -= gap;
    }

    float contentW = 0f;
    for (int c = 0; c < cols; c++) {
      if (c > 0) {
        contentW += gap;
      }
      contentW += colW[c];
    }
    float contentH = Math.max(0f, cursorY - innerY);
    float boxW = contentW + 2f * pad;
    if (maxW > 0f && maxW < Float.POSITIVE_INFINITY) {
      boxW = Math.max(boxW, maxW);
    }
    grid.bounds = new UiBounds(x, y, Math.max(0f, boxW), contentH + 2f * pad);
    session.recorder.onLayout(grid.id, grid.bounds.x, grid.bounds.y, grid.bounds.width, grid.bounds.height);
    return y + grid.bounds.height + gap;
  }

  void placeGridChild(UiSession.SessionRoot child, float x, float y, float cellW, float cellH) {
    if (child instanceof UiSession.SessionVBox) {
      layoutVBox((UiSession.SessionVBox) child, x, y, cellW);
      return;
    }
    if (child instanceof UiSession.SessionHBox) {
      layoutHBox((UiSession.SessionHBox) child, x, y, cellW);
      return;
    }
    if (child instanceof UiSession.SessionGrid) {
      layoutGrid((UiSession.SessionGrid) child, x, y, cellW);
      return;
    }
    if (child instanceof UiSession.SessionScroll) {
      layoutScroll((UiSession.SessionScroll) child, x, y, cellW, cellH);
      return;
    }
    if (child instanceof UiSession.SessionRadioGroup) {
      layoutRadioGroup((UiSession.SessionRadioGroup) child, x, y, cellW);
      return;
    }
    if (child instanceof UiSession.SessionDropdown) {
      layoutDropdown((UiSession.SessionDropdown) child, x, y, cellW);
      return;
    }
    if (child instanceof UiSession.SessionList) {
      layoutList((UiSession.SessionList) child, x, y, cellW, cellH);
      return;
    }
    if (child instanceof UiSession.SessionTabs) {
      layoutTabs((UiSession.SessionTabs) child, x, y, cellW, cellH);
      return;
    }
    if (child instanceof UiSession.SessionRadio) {
      throw new EngineException("Radio must be under a RadioGroup");
    }
    if (child instanceof UiSession.SessionButton) {
      UiSession.SessionButton btn = (UiSession.SessionButton) child;
      btn.resolveIcon();
      btn.ellipsize = buttonWidth(btn) > cellW + 0.01f;
      btn.bounds = new UiBounds(x, y, cellW, cellH);
      session.recorder.onLayout(btn.id, btn.bounds.x, btn.bounds.y, btn.bounds.width, btn.bounds.height);
      return;
    }
    if (child instanceof UiSession.SessionLabel) {
      UiSession.SessionLabel lbl = (UiSession.SessionLabel) child;
      lbl.ellipsize = !lbl.wrap && labelWidth(lbl) > cellW + 0.01f;
      lbl.bounds = new UiBounds(x, y, cellW, cellH);
      session.recorder.onLayout(lbl.id, lbl.bounds.x, lbl.bounds.y, lbl.bounds.width, lbl.bounds.height);
      return;
    }
    if (child instanceof UiSession.SessionToggle) {
      UiSession.SessionToggle toggle = (UiSession.SessionToggle) child;
      toggle.bounds = new UiBounds(x, y, cellW, cellH);
      session.recorder.onLayout(
          toggle.id, toggle.bounds.x, toggle.bounds.y, toggle.bounds.width, toggle.bounds.height);
      return;
    }
    if (child instanceof UiSession.SessionSlider) {
      UiSession.SessionSlider slider = (UiSession.SessionSlider) child;
      slider.validateRange();
      slider.bounds = new UiBounds(x, y, cellW, cellH);
      session.recorder.onLayout(
          slider.id, slider.bounds.x, slider.bounds.y, slider.bounds.width, slider.bounds.height);
      return;
    }
    if (child instanceof UiSession.SessionTextField) {
      UiSession.SessionTextField field = (UiSession.SessionTextField) child;
      field.bounds = new UiBounds(x, y, cellW, cellH);
      session.recorder.onLayout(
          field.id, field.bounds.x, field.bounds.y, field.bounds.width, field.bounds.height);
      return;
    }
    if (child instanceof UiSession.SessionProgressBar) {
      UiSession.SessionProgressBar progress = (UiSession.SessionProgressBar) child;
      progress.validateRange();
      progress.bounds = new UiBounds(x, y, cellW, cellH);
      session.recorder.onLayout(
          progress.id,
          progress.bounds.x,
          progress.bounds.y,
          progress.bounds.width,
          progress.bounds.height);
      return;
    }
    if (child instanceof UiSession.SessionImage) {
      placeImage((UiSession.SessionImage) child, x, y);
      return;
    }
    if (child instanceof UiSession.SessionColorRect) {
      placeColorRect((UiSession.SessionColorRect) child, x, y);
      return;
    }
    if (child instanceof UiSession.SessionCheckBox) {
      UiSession.SessionCheckBox checkBox = (UiSession.SessionCheckBox) child;
      checkBox.bounds = new UiBounds(x, y, cellW, cellH);
      session.recorder.onLayout(
          checkBox.id,
          checkBox.bounds.x,
          checkBox.bounds.y,
          checkBox.bounds.width,
          checkBox.bounds.height);
      return;
    }
    if (child instanceof UiSession.SessionSpacer) {
      UiSession.SessionSpacer spacer = (UiSession.SessionSpacer) child;
      spacer.bounds = new UiBounds(x, y, cellW, cellH);
      session.recorder.onLayout(
          spacer.id, spacer.bounds.x, spacer.bounds.y, spacer.bounds.width, spacer.bounds.height);
      return;
    }
    if (child instanceof UiSession.SessionPanel) {
      layoutNestedPanel((UiSession.SessionPanel) child, x, y, cellW);
      return;
    }
    if (child instanceof UiSession.SessionModal) {
      throw new EngineException("nested Modal is not allowed");
    }
    throw UiSession.unknownChild(child);
  }

  float measureHBoxWidth(UiSession.SessionHBox box) {
    float gap = session.gapOf(box);
    float w = 0f;
    for (int i = 0; i < box.children.size(); i++) {
      if (i > 0) {
        w += gap;
      }
      w += naturalMainWidth(box.children.get(i));
    }
    return w + 2f * session.padOf(box.padLogical, session.uiScale);
  }

  float measureVBoxWidth(UiSession.SessionVBox box) {
    float w = 0f;
    for (UiSession.SessionRoot child : box.children) {
      if (child instanceof UiSession.SessionSpacer) {
        continue;
      }
      w = Math.max(w, naturalMainWidth(child));
    }
    return Math.max(session.minHit(), w + 2f * session.padOf(box.padLogical, session.uiScale));
  }

  float crossAxisSize(float rowOrCol, float natural, Align align) {
    if (align == Align.STRETCH || align == null) {
      return Math.max(session.minHit(), rowOrCol);
    }
    return natural;
  }

  static float crossAxisY(float rowY, float rowH, float childH, Align align) {
    if (align == Align.CENTER) {
      return rowY + Math.max(0f, (rowH - childH) * 0.5f);
    }
    if (align == Align.END) {
      return rowY + Math.max(0f, rowH - childH);
    }
    return rowY;
  }

  static float crossAxisX(float colX, float colW, float childW, Align align) {
    if (align == Align.STRETCH || align == null || align == Align.START) {
      return colX;
    }
    if (align == Align.CENTER) {
      return colX + Math.max(0f, (colW - childW) * 0.5f);
    }
    if (align == Align.END) {
      return colX + Math.max(0f, colW - childW);
    }
    return colX;
  }

  float placeSpacer(UiSession.SessionSpacer spacer, float x, float y, boolean vertical) {
    float main = spacer.mainPx();
    float w = vertical ? 0f : main;
    float h = vertical ? main : 0f;
    spacer.bounds = new UiBounds(x, y, w, h);
    session.recorder.onLayout(
        spacer.id, spacer.bounds.x, spacer.bounds.y, spacer.bounds.width, spacer.bounds.height);
    return y + h;
  }

  float layoutButton(UiSession.SessionButton button, float x, float y) {
    button.resolveIcon();
    float bw = buttonWidth(button);
    float bh = buttonHeight(button);
    button.ellipsize = false;
    button.bounds = new UiBounds(x, y, bw, bh);
    session.recorder.onLayout(
        button.id, button.bounds.x, button.bounds.y, button.bounds.width, button.bounds.height);
    return y + bh;
  }

  float layoutLabel(UiSession.SessionLabel label, float x, float y) {
    float lw = labelWidth(label);
    float lh = labelHeight(label);
    label.ellipsize = false;
    label.bounds = new UiBounds(x, y, lw, lh);
    session.recorder.onLayout(
        label.id, label.bounds.x, label.bounds.y, label.bounds.width, label.bounds.height);
    return y + lh;
  }

  float layoutToggle(UiSession.SessionToggle toggle, float x, float y) {
    float tw = toggleWidth();
    float th = toggleHeight();
    toggle.bounds = new UiBounds(x, y, tw, th);
    session.recorder.onLayout(
        toggle.id, toggle.bounds.x, toggle.bounds.y, toggle.bounds.width, toggle.bounds.height);
    return y + th;
  }

  float layoutSlider(UiSession.SessionSlider slider, float x, float y) {
    slider.validateRange();
    float sw = sliderWidth();
    float sh = sliderHeight();
    slider.bounds = new UiBounds(x, y, sw, sh);
    session.recorder.onLayout(
        slider.id, slider.bounds.x, slider.bounds.y, slider.bounds.width, slider.bounds.height);
    return y + sh;
  }

  float layoutTextField(UiSession.SessionTextField field, float x, float y) {
    float fw = textFieldWidth();
    float fh = textFieldHeight();
    field.bounds = new UiBounds(x, y, fw, fh);
    field.keepCaretVisible();
    session.recorder.onLayout(
        field.id, field.bounds.x, field.bounds.y, field.bounds.width, field.bounds.height);
    return y + fh;
  }

  float layoutProgress(UiSession.SessionProgressBar progress, float x, float y) {
    progress.validateRange();
    float pw = progressWidth();
    float ph = progressHeight();
    progress.bounds = new UiBounds(x, y, pw, ph);
    session.recorder.onLayout(
        progress.id,
        progress.bounds.x,
        progress.bounds.y,
        progress.bounds.width,
        progress.bounds.height);
    return y + ph;
  }

  float layoutCheckBox(UiSession.SessionCheckBox checkBox, float x, float y) {
    float cw = checkBoxWidth(checkBox);
    float ch = checkBoxHeight(checkBox);
    checkBox.bounds = new UiBounds(x, y, cw, ch);
    session.recorder.onLayout(
        checkBox.id,
        checkBox.bounds.x,
        checkBox.bounds.y,
        checkBox.bounds.width,
        checkBox.bounds.height);
    return y + ch;
  }

  float layoutScroll(
      UiSession.SessionScroll scroll, float x, float y, float maxW, float remainingHeight) {
    if (scroll.axis == Scroll.Axis.HORIZONTAL) {
      return layoutScrollHorizontal(scroll, x, y, maxW, remainingHeight);
    }
    float viewportH = scroll.requestedViewportHeight;
    if (viewportH <= 0f) {
      viewportH = Math.max(session.minHit(), remainingHeight);
    }
    viewportH = Math.max(session.minHit(), viewportH);
    scroll.bounds = new UiBounds(x, y, Math.max(session.minHit(), maxW), viewportH);
    session.recorder.onLayout(
        scroll.id, scroll.bounds.x, scroll.bounds.y, scroll.bounds.width, scroll.bounds.height);

    UiSession.SessionRoot child = scroll.child;
    if (child != null && child.visible) {
      layoutScrollChild(scroll, x, y, maxW, viewportH, 0f);
      scroll.contentHeight = measureContentHeight(child, maxW);
      clampScrollMainOffset(scroll);
      layoutScrollChild(scroll, x, y, maxW, viewportH, scroll.mainOffset);
    } else {
      scroll.contentHeight = 0f;
      scroll.mainOffset = 0f;
    }
    return y + viewportH + UiSession.CHILD_GAP * session.uiScale;
  }

  float layoutScrollHorizontal(
      UiSession.SessionScroll scroll, float x, float y, float maxW, float remainingHeight) {
    float viewportW = scroll.requestedViewportWidth;
    if (viewportW <= 0f) {
      viewportW = Math.max(session.minHit(), maxW);
    }
    viewportW = Math.max(session.minHit(), viewportW);
    float viewportH = Math.max(session.minHit(), remainingHeight);
    scroll.bounds = new UiBounds(x, y, viewportW, viewportH);
    session.recorder.onLayout(
        scroll.id, scroll.bounds.x, scroll.bounds.y, scroll.bounds.width, scroll.bounds.height);

    UiSession.SessionRoot child = scroll.child;
    if (child != null) {
      float layoutMaxW = Math.max(maxW, viewportW * 4f);
      layoutScrollChildHorizontal(scroll, x, y, layoutMaxW, viewportH, 0f);
      scroll.contentWidth = measureContentWidth(child);
      clampScrollMainOffset(scroll);
      layoutScrollChildHorizontal(scroll, x, y, layoutMaxW, viewportH, scroll.mainOffset);
    } else {
      scroll.contentWidth = 0f;
      scroll.mainOffset = 0f;
    }
    scroll.contentHeight = viewportH;
    return y + viewportH + UiSession.CHILD_GAP * session.uiScale;
  }

  void clampScrollMainOffset(UiSession.SessionScroll scroll) {
    if (scroll.bounds == null) {
      return;
    }
    float maxOffset;
    if (scroll.axis == Scroll.Axis.HORIZONTAL) {
      maxOffset =
          Math.max(
              0f, scroll.contentWidth - scroll.bounds.width + 2f * FOCUS_RING_PAD);
    } else {
      maxOffset = Math.max(0f, scroll.contentHeight - scroll.bounds.height);
    }
    if (scroll.mainOffset < 0f) {
      scroll.mainOffset = 0f;
    } else if (scroll.mainOffset > maxOffset) {
      scroll.mainOffset = maxOffset;
    }
  }

  void layoutScrollChild(
      UiSession.SessionScroll scroll, float x, float y, float maxW, float viewportH, float offset) {
    if (scroll.axis == Scroll.Axis.HORIZONTAL) {
      layoutScrollChildHorizontal(scroll, x, y, maxW, viewportH, offset);
      return;
    }
    UiSession.SessionRoot child = scroll.child;
    if (child == null) {
      return;
    }
    float contentTop = y - offset;
    if (child instanceof UiSession.SessionVBox) {
      layoutVBox((UiSession.SessionVBox) child, x, contentTop, maxW);
    } else if (child instanceof UiSession.SessionHBox) {
      layoutHBox((UiSession.SessionHBox) child, x, contentTop, maxW);
    } else if (child instanceof UiSession.SessionGrid) {
      layoutGrid((UiSession.SessionGrid) child, x, contentTop, maxW);
    } else if (child instanceof UiSession.SessionButton) {
      layoutButton((UiSession.SessionButton) child, x, contentTop);
    } else if (child instanceof UiSession.SessionLabel) {
      layoutLabel((UiSession.SessionLabel) child, x, contentTop);
    } else if (child instanceof UiSession.SessionToggle) {
      layoutToggle((UiSession.SessionToggle) child, x, contentTop);
    } else if (child instanceof UiSession.SessionSlider) {
      layoutSlider((UiSession.SessionSlider) child, x, contentTop);
    } else if (child instanceof UiSession.SessionTextField) {
      layoutTextField((UiSession.SessionTextField) child, x, contentTop);
    } else if (child instanceof UiSession.SessionProgressBar) {
      layoutProgress((UiSession.SessionProgressBar) child, x, contentTop);
    } else if (child instanceof UiSession.SessionImage) {
      placeImage((UiSession.SessionImage) child, x, contentTop);
    } else if (child instanceof UiSession.SessionColorRect) {
      placeColorRect((UiSession.SessionColorRect) child, x, contentTop);
    } else if (child instanceof UiSession.SessionCheckBox) {
      layoutCheckBox((UiSession.SessionCheckBox) child, x, contentTop);
    } else if (child instanceof UiSession.SessionRadioGroup) {
      layoutRadioGroup((UiSession.SessionRadioGroup) child, x, contentTop, maxW);
    } else if (child instanceof UiSession.SessionDropdown) {
      layoutDropdown((UiSession.SessionDropdown) child, x, contentTop, maxW);
    } else if (child instanceof UiSession.SessionList) {
      layoutList((UiSession.SessionList) child, x, contentTop, maxW, viewportH);
    } else if (child instanceof UiSession.SessionTabs) {
      layoutTabs((UiSession.SessionTabs) child, x, contentTop, maxW, viewportH);
    } else if (child instanceof UiSession.SessionRadio) {
      throw new EngineException("Radio must be under a RadioGroup");
    } else if (child instanceof UiSession.SessionScroll) {
      layoutScroll((UiSession.SessionScroll) child, x, contentTop, maxW, viewportH);
    } else if (child instanceof UiSession.SessionSpacer) {
      placeSpacer((UiSession.SessionSpacer) child, x, contentTop, true);
    } else if (child instanceof UiSession.SessionPanel) {
      layoutNestedPanel((UiSession.SessionPanel) child, x, contentTop, maxW);
    } else if (child instanceof UiSession.SessionModal) {
      throw new EngineException("nested Modal is not allowed");
    } else {
      throw UiSession.unknownChild(child);
    }
  }

  void layoutScrollChildHorizontal(
      UiSession.SessionScroll scroll, float x, float y, float maxW, float viewportH, float offset) {
    UiSession.SessionRoot child = scroll.child;
    if (child == null) {
      return;
    }
    float contentLeft = x - offset;
    if (child instanceof UiSession.SessionHBox) {
      layoutHBox((UiSession.SessionHBox) child, contentLeft, y, maxW);
    } else if (child instanceof UiSession.SessionVBox) {
      layoutVBox((UiSession.SessionVBox) child, contentLeft, y, maxW);
    } else if (child instanceof UiSession.SessionGrid) {
      layoutGrid((UiSession.SessionGrid) child, contentLeft, y, maxW);
    } else if (child instanceof UiSession.SessionButton) {
      layoutButton((UiSession.SessionButton) child, contentLeft, y);
    } else if (child instanceof UiSession.SessionLabel) {
      layoutLabel((UiSession.SessionLabel) child, contentLeft, y);
    } else if (child instanceof UiSession.SessionToggle) {
      layoutToggle((UiSession.SessionToggle) child, contentLeft, y);
    } else if (child instanceof UiSession.SessionSlider) {
      layoutSlider((UiSession.SessionSlider) child, contentLeft, y);
    } else if (child instanceof UiSession.SessionTextField) {
      layoutTextField((UiSession.SessionTextField) child, contentLeft, y);
    } else if (child instanceof UiSession.SessionProgressBar) {
      layoutProgress((UiSession.SessionProgressBar) child, contentLeft, y);
    } else if (child instanceof UiSession.SessionImage) {
      placeImage((UiSession.SessionImage) child, contentLeft, y);
    } else if (child instanceof UiSession.SessionColorRect) {
      placeColorRect((UiSession.SessionColorRect) child, contentLeft, y);
    } else if (child instanceof UiSession.SessionCheckBox) {
      layoutCheckBox((UiSession.SessionCheckBox) child, contentLeft, y);
    } else if (child instanceof UiSession.SessionRadioGroup) {
      layoutRadioGroup((UiSession.SessionRadioGroup) child, contentLeft, y, maxW);
    } else if (child instanceof UiSession.SessionDropdown) {
      layoutDropdown((UiSession.SessionDropdown) child, contentLeft, y, maxW);
    } else if (child instanceof UiSession.SessionList) {
      layoutList((UiSession.SessionList) child, contentLeft, y, maxW, viewportH);
    } else if (child instanceof UiSession.SessionTabs) {
      layoutTabs((UiSession.SessionTabs) child, contentLeft, y, maxW, viewportH);
    } else if (child instanceof UiSession.SessionRadio) {
      throw new EngineException("Radio must be under a RadioGroup");
    } else if (child instanceof UiSession.SessionScroll) {
      layoutScroll((UiSession.SessionScroll) child, contentLeft, y, maxW, viewportH);
    } else if (child instanceof UiSession.SessionSpacer) {
      placeSpacer((UiSession.SessionSpacer) child, contentLeft, y, false);
    } else if (child instanceof UiSession.SessionPanel) {
      layoutNestedPanel((UiSession.SessionPanel) child, contentLeft, y, maxW);
    } else if (child instanceof UiSession.SessionModal) {
      throw new EngineException("nested Modal is not allowed");
    } else {
      throw UiSession.unknownChild(child);
    }
  }

  float measureContentHeight(UiSession.SessionRoot node, float maxW) {
    if (node instanceof UiSession.SessionButton) {
      return buttonHeight((UiSession.SessionButton) node);
    }
    if (node instanceof UiSession.SessionLabel) {
      return labelHeight((UiSession.SessionLabel) node);
    }
    if (node instanceof UiSession.SessionToggle) {
      return toggleHeight();
    }
    if (node instanceof UiSession.SessionSlider) {
      return sliderHeight();
    }
    if (node instanceof UiSession.SessionProgressBar) {
      return progressHeight();
    }
    if (node instanceof UiSession.SessionImage) {
      return ((UiSession.SessionImage) node).heightPx();
    }
    if (node instanceof UiSession.SessionColorRect) {
      return ((UiSession.SessionColorRect) node).heightPx();
    }
    if (node instanceof UiSession.SessionCheckBox) {
      return checkBoxHeight((UiSession.SessionCheckBox) node);
    }
    if (node instanceof UiSession.SessionRadioGroup) {
      return measureRadioGroupHeight((UiSession.SessionRadioGroup) node, maxW);
    }
    if (node instanceof UiSession.SessionDropdown) {
      return dropdownHeight();
    }
    if (node instanceof UiSession.SessionList) {
      return measureListHeight((UiSession.SessionList) node);
    }
    if (node instanceof UiSession.SessionTabs) {
      return measureTabsHeight((UiSession.SessionTabs) node, maxW);
    }
    if (node instanceof UiSession.SessionRadio) {
      return radioHeight((UiSession.SessionRadio) node);
    }
    if (node instanceof UiSession.SessionVBox) {
      return measureVBoxHeight((UiSession.SessionVBox) node, maxW);
    }
    if (node instanceof UiSession.SessionHBox) {
      return measureHBoxHeight((UiSession.SessionHBox) node);
    }
    if (node instanceof UiSession.SessionGrid) {
      return measureGridHeight((UiSession.SessionGrid) node);
    }
    if (node instanceof UiSession.SessionScroll) {
      UiSession.SessionScroll nested = (UiSession.SessionScroll) node;
      return nested.bounds != null ? nested.bounds.height : session.minHit();
    }
    if (node instanceof UiSession.SessionSpacer) {
      return ((UiSession.SessionSpacer) node).mainPx();
    }
    if (node instanceof UiSession.SessionPanel) {
      return measureNestedPanelHeight((UiSession.SessionPanel) node, maxW);
    }
    return 0f;
  }

  float measureContentWidth(UiSession.SessionRoot node) {
    if (node.bounds != null) {
      return node.bounds.width;
    }
    if (node instanceof UiSession.SessionHBox) {
      return measureHBoxWidth((UiSession.SessionHBox) node);
    }
    if (node instanceof UiSession.SessionVBox) {
      return measureVBoxWidth((UiSession.SessionVBox) node);
    }
    if (node instanceof UiSession.SessionGrid) {
      return measureGridWidth((UiSession.SessionGrid) node);
    }
    if (node instanceof UiSession.SessionButton) {
      return buttonWidth((UiSession.SessionButton) node);
    }
    if (node instanceof UiSession.SessionLabel) {
      return naturalMainWidth(node);
    }
    if (node instanceof UiSession.SessionScroll) {
      UiSession.SessionScroll nested = (UiSession.SessionScroll) node;
      return nested.bounds != null ? nested.bounds.width : session.minHit();
    }
    if (node instanceof UiSession.SessionPanel) {
      return measureNestedPanelWidth((UiSession.SessionPanel) node);
    }
    return naturalMainWidth(node);
  }

  void placeImage(UiSession.SessionImage image, float x, float y) {
    float w = image.widthPx();
    float h = image.heightPx();
    image.bounds = new UiBounds(x, y, w, h);
    session.recorder.onLayout(
        image.id, image.bounds.x, image.bounds.y, image.bounds.width, image.bounds.height);
  }

  void placeColorRect(UiSession.SessionColorRect fill, float x, float y) {
    float w = fill.widthPx();
    float h = fill.heightPx();
    fill.bounds = new UiBounds(x, y, w, h);
    session.recorder.onLayout(
        fill.id, fill.bounds.x, fill.bounds.y, fill.bounds.width, fill.bounds.height);
  }

  /** Clamp and re-apply content positions after an offset change without full session layout. */
  void applyScrollOffset(UiSession.SessionScroll scroll) {
    if (scroll.bounds == null) {
      return;
    }
    clampScrollMainOffset(scroll);
    UiSession.SessionRoot child = scroll.child;
    if (child == null) {
      return;
    }
    if (scroll.axis == Scroll.Axis.HORIZONTAL) {
      float layoutMaxW =
          Math.max(scroll.bounds.width * 4f, scroll.contentWidth + scroll.mainOffset + 1f);
      layoutScrollChildHorizontal(
          scroll,
          scroll.bounds.x,
          scroll.bounds.y,
          layoutMaxW,
          scroll.bounds.height,
          scroll.mainOffset);
      return;
    }
    float contentTop = scroll.bounds.y - scroll.mainOffset;
    float maxW = scroll.bounds.width;
    if (child instanceof UiSession.SessionVBox) {
      layoutVBox((UiSession.SessionVBox) child, scroll.bounds.x, contentTop, maxW);
    } else if (child instanceof UiSession.SessionHBox) {
      layoutHBox((UiSession.SessionHBox) child, scroll.bounds.x, contentTop, maxW);
    } else if (child instanceof UiSession.SessionGrid) {
      layoutGrid((UiSession.SessionGrid) child, scroll.bounds.x, contentTop, maxW);
    } else if (child instanceof UiSession.SessionButton) {
      layoutButton((UiSession.SessionButton) child, scroll.bounds.x, contentTop);
    } else if (child instanceof UiSession.SessionLabel) {
      layoutLabel((UiSession.SessionLabel) child, scroll.bounds.x, contentTop);
    } else if (child instanceof UiSession.SessionToggle) {
      layoutToggle((UiSession.SessionToggle) child, scroll.bounds.x, contentTop);
    } else if (child instanceof UiSession.SessionSlider) {
      layoutSlider((UiSession.SessionSlider) child, scroll.bounds.x, contentTop);
    } else if (child instanceof UiSession.SessionTextField) {
      layoutTextField((UiSession.SessionTextField) child, scroll.bounds.x, contentTop);
    } else if (child instanceof UiSession.SessionProgressBar) {
      layoutProgress((UiSession.SessionProgressBar) child, scroll.bounds.x, contentTop);
    } else if (child instanceof UiSession.SessionImage) {
      placeImage((UiSession.SessionImage) child, scroll.bounds.x, contentTop);
    } else if (child instanceof UiSession.SessionColorRect) {
      placeColorRect((UiSession.SessionColorRect) child, scroll.bounds.x, contentTop);
    } else if (child instanceof UiSession.SessionCheckBox) {
      layoutCheckBox((UiSession.SessionCheckBox) child, scroll.bounds.x, contentTop);
    } else if (child instanceof UiSession.SessionRadioGroup) {
      layoutRadioGroup((UiSession.SessionRadioGroup) child, scroll.bounds.x, contentTop, maxW);
    } else if (child instanceof UiSession.SessionDropdown) {
      layoutDropdown((UiSession.SessionDropdown) child, scroll.bounds.x, contentTop, maxW);
    } else if (child instanceof UiSession.SessionList) {
      layoutList((UiSession.SessionList) child, scroll.bounds.x, contentTop, maxW, scroll.bounds.height);
    } else if (child instanceof UiSession.SessionTabs) {
      layoutTabs((UiSession.SessionTabs) child, scroll.bounds.x, contentTop, maxW, scroll.bounds.height);
    } else if (child instanceof UiSession.SessionRadio) {
      throw new EngineException("Radio must be under a RadioGroup");
    } else if (child instanceof UiSession.SessionScroll) {
      layoutScroll((UiSession.SessionScroll) child, scroll.bounds.x, contentTop, maxW, scroll.bounds.height);
    } else if (child instanceof UiSession.SessionSpacer) {
      placeSpacer((UiSession.SessionSpacer) child, scroll.bounds.x, contentTop, true);
    } else if (child instanceof UiSession.SessionPanel) {
      layoutNestedPanel((UiSession.SessionPanel) child, scroll.bounds.x, contentTop, maxW);
    } else if (child instanceof UiSession.SessionModal) {
      throw new EngineException("nested Modal is not allowed");
    } else {
      throw UiSession.unknownChild(child);
    }
  }

  void followFocusIntoView(Focusable focused) {
    if (focused == null) {
      return;
    }
    UiSession.SessionRoot node = asSessionRoot(focused);
    if (node == null || node.bounds == null) {
      return;
    }
    UiSession.SessionList list = findAncestorList(node);
    if (list != null && list.followFocus && list.bounds != null && node.bounds != null) {
      UiBounds view = list.bounds;
      UiBounds child = node.bounds;
      float newOffset = list.mainOffset;
      if (child.y < view.y) {
        newOffset -= (view.y - child.y);
      } else if (child.y + child.height > view.y + view.height) {
        newOffset += (child.y + child.height) - (view.y + view.height);
      }
      float maxOffset = Math.max(0f, list.contentHeight - list.bounds.height);
      if (newOffset < 0f) {
        newOffset = 0f;
      } else if (newOffset > maxOffset) {
        newOffset = maxOffset;
      }
      if (Math.abs(newOffset - list.mainOffset) >= 0.01f) {
        list.mainOffset = newOffset;
        session.laidOut = false;
      }
      return;
    }
    UiSession.SessionScroll scroll = findAncestorScroll(node);
    if (scroll == null || !scroll.followFocus || scroll.bounds == null) {
      return;
    }
    UiBounds view = scroll.bounds;
    UiBounds child = node.bounds;
    float newOffset = scroll.mainOffset;
    if (scroll.axis == Scroll.Axis.HORIZONTAL) {
      float childLeft = child.x - FOCUS_RING_PAD;
      float childRight = child.x + child.width + FOCUS_RING_PAD;
      if (childLeft < view.x) {
        newOffset -= (view.x - childLeft);
      } else if (childRight > view.x + view.width) {
        newOffset += childRight - (view.x + view.width);
      } else {
        return;
      }
    } else if (child.y < view.y) {
      newOffset -= (view.y - child.y);
    } else if (child.y + child.height > view.y + view.height) {
      newOffset += (child.y + child.height) - (view.y + view.height);
    } else {
      return;
    }
    if (Math.abs(newOffset - scroll.mainOffset) < 0.01f) {
      return;
    }
    scroll.mainOffset = newOffset;
    applyScrollOffset(scroll);
  }

  UiSession.SessionRoot asSessionRoot(Focusable focusable) {
    if (focusable instanceof UiSession.SessionRoot) {
      return (UiSession.SessionRoot) focusable;
    }
    return null;
  }

  UiSession.SessionList findAncestorList(UiSession.SessionRoot node) {
    UiSession.SessionRoot cursor = session.parentOfRoot(node);
    while (cursor != null) {
      if (cursor instanceof UiSession.SessionList) {
        return (UiSession.SessionList) cursor;
      }
      cursor = session.parentOfRoot(cursor);
    }
    return null;
  }

  UiSession.SessionScroll findAncestorScroll(UiSession.SessionRoot node) {
    UiSession.SessionRoot cursor = session.parentOfRoot(node);
    while (cursor != null) {
      if (cursor instanceof UiSession.SessionScroll) {
        return (UiSession.SessionScroll) cursor;
      }
      cursor = session.parentOfRoot(cursor);
    }
    return null;
  }

  void layoutModal(
      UiSession.SessionModal modal, float left, float top, float contentW, float contentH) {
    float pad = 12f * session.uiScale;
    float modalW = Math.min(contentW * 0.85f, 300f * session.uiScale);
    float innerW = Math.max(0f, modalW - 2f * pad);
    float bodyH = 0f;
    boolean anyBody = false;
    for (int i = 0; i < modal.children.size(); i++) {
      UiSession.SessionRoot child = modal.children.get(i);
      if (!child.visible) {
        continue;
      }
      if (anyBody) {
        bodyH += session.flowGap();
      }
      bodyH += measureBodyRootHeight(child, innerW);
      anyBody = true;
    }
    float dismissH = 0f;
    if (modal.dismiss != null) {
      dismissH = Math.max(session.minHit(), 48f * session.uiScale);
    }
    float neededH = 2f * pad + bodyH;
    if (modal.dismiss != null) {
      neededH += (bodyH > 0f ? session.flowGap() : 0f) + dismissH;
    }
    float defaultH = Math.min(contentH * 0.45f, 220f * session.uiScale);
    float modalH = Math.max(defaultH, neededH);
    modalH = Math.min(modalH, Math.max(session.minHit(), contentH));
    modalW = Math.max(modalW, session.minHit());
    modalH = Math.max(modalH, session.minHit());
    float mx = left + (contentW - modalW) * 0.5f;
    float my = top + (contentH - modalH) * 0.5f;
    modal.bounds = new UiBounds(mx, my, modalW, modalH);
    session.recorder.onLayout(
        modal.id, modal.bounds.x, modal.bounds.y, modal.bounds.width, modal.bounds.height);
    float cursorY = my + pad;
    for (UiSession.SessionRoot child : modal.children) {
      if (!child.visible) {
        session.clearBounds(child);
        continue;
      }
      cursorY = layoutBodyRoot(child, mx + pad, cursorY, innerW, Math.max(0f, modalH - 2f * pad));
    }
    if (modal.dismiss != null) {
      float dw =
          Math.max(
              session.minHit(),
              session.measure.advance(modal.dismiss.labelText, modal.dismiss.role)
                  + UiSession.BUTTON_PAD * 2f * session.uiScale);
      float dh = Math.max(session.minHit(), 48f * session.uiScale);
      modal.dismiss.ellipsize = false;
      modal.dismiss.bounds =
          new UiBounds(mx + (modalW - dw) * 0.5f, my + modalH - dh - pad, dw, dh);
      session.recorder.onLayout(
          modal.dismiss.id,
          modal.dismiss.bounds.x,
          modal.dismiss.bounds.y,
          modal.dismiss.bounds.width,
          modal.dismiss.bounds.height);
    }
  }

  float layoutNestedPanel(UiSession.SessionPanel panel, float x, float y, float maxW) {
    float pad = session.padOf(panel.padLogical, session.uiScale);
    float innerX = x + pad;
    float innerY = y + pad;
    float innerW = Math.max(0f, (maxW > 0f && maxW < Float.POSITIVE_INFINITY ? maxW : 0f) - 2f * pad);
    if (!(maxW > 0f) || maxW == Float.POSITIVE_INFINITY) {
      innerW = Math.max(innerW, measureNestedPanelWidth(panel) - 2f * pad);
    }
    float gap = session.flowGap();
    float cursor = innerY;
    float maxChildW = 0f;
    for (int i = 0; i < panel.children.size(); i++) {
      UiSession.SessionRoot child = panel.children.get(i);
      if (!child.visible) {
        session.clearBounds(child);
        continue;
      }
      layoutPanelChild(child, innerX, cursor, Math.max(0f, innerW));
      if (child.bounds != null) {
        maxChildW = Math.max(maxChildW, child.bounds.width);
        cursor = child.bounds.y + child.bounds.height;
      }
      if (i < panel.children.size() - 1) {
        cursor += gap;
      }
    }
    float width = maxW;
    if (!(maxW > 0f) || maxW == Float.POSITIVE_INFINITY) {
      width = Math.max(session.minHit(), maxChildW + 2f * pad);
    } else {
      width = Math.max(session.minHit(), maxW);
    }
    float height = Math.max(2f * pad, cursor - y + pad);
    panel.bounds = new UiBounds(x, y, width, height);
    session.recorder.onLayout(
        panel.id, panel.bounds.x, panel.bounds.y, panel.bounds.width, panel.bounds.height);
    return y + panel.bounds.height;
  }

  void layoutPanelChild(UiSession.SessionRoot child, float x, float y, float maxW) {
    if (child instanceof UiSession.SessionButton) {
      layoutButton((UiSession.SessionButton) child, x, y);
    } else if (child instanceof UiSession.SessionLabel) {
      layoutLabel((UiSession.SessionLabel) child, x, y);
    } else if (child instanceof UiSession.SessionToggle) {
      layoutToggle((UiSession.SessionToggle) child, x, y);
    } else if (child instanceof UiSession.SessionSlider) {
      layoutSlider((UiSession.SessionSlider) child, x, y);
    } else if (child instanceof UiSession.SessionTextField) {
      layoutTextField((UiSession.SessionTextField) child, x, y);
    } else if (child instanceof UiSession.SessionProgressBar) {
      layoutProgress((UiSession.SessionProgressBar) child, x, y);
    } else if (child instanceof UiSession.SessionImage) {
      placeImage((UiSession.SessionImage) child, x, y);
    } else if (child instanceof UiSession.SessionColorRect) {
      placeColorRect((UiSession.SessionColorRect) child, x, y);
    } else if (child instanceof UiSession.SessionCheckBox) {
      layoutCheckBox((UiSession.SessionCheckBox) child, x, y);
    } else if (child instanceof UiSession.SessionRadioGroup) {
      layoutRadioGroup((UiSession.SessionRadioGroup) child, x, y, maxW);
    } else if (child instanceof UiSession.SessionDropdown) {
      layoutDropdown((UiSession.SessionDropdown) child, x, y, maxW);
    } else if (child instanceof UiSession.SessionList) {
      layoutList((UiSession.SessionList) child, x, y, maxW, session.minHit());
    } else if (child instanceof UiSession.SessionTabs) {
      layoutTabs((UiSession.SessionTabs) child, x, y, maxW, session.minHit());
    } else if (child instanceof UiSession.SessionRadio) {
      throw new EngineException("Radio must be under a RadioGroup");
    } else if (child instanceof UiSession.SessionVBox) {
      layoutVBox((UiSession.SessionVBox) child, x, y, maxW);
    } else if (child instanceof UiSession.SessionHBox) {
      layoutHBox((UiSession.SessionHBox) child, x, y, maxW);
    } else if (child instanceof UiSession.SessionGrid) {
      layoutGrid((UiSession.SessionGrid) child, x, y, maxW);
    } else if (child instanceof UiSession.SessionScroll) {
      layoutScroll((UiSession.SessionScroll) child, x, y, maxW, session.minHit());
    } else if (child instanceof UiSession.SessionSpacer) {
      placeSpacer((UiSession.SessionSpacer) child, x, y, true);
    } else if (child instanceof UiSession.SessionPanel) {
      layoutNestedPanel((UiSession.SessionPanel) child, x, y, maxW);
    } else if (child instanceof UiSession.SessionModal) {
      throw new EngineException("nested Modal is not allowed");
    } else {
      throw UiSession.unknownChild(child);
    }
  }

  float measureNestedPanelHeight(UiSession.SessionPanel panel, float maxW) {
    float pad = session.padOf(panel.padLogical, session.uiScale);
    float innerW = Math.max(0f, maxW - 2f * pad);
    float gap = session.flowGap();
    float height = 0f;
    boolean any = false;
    for (UiSession.SessionRoot child : panel.children) {
      if (any) {
        height += gap;
      }
      height += naturalMainHeight(child, innerW);
      any = true;
    }
    return height + 2f * pad;
  }

  float measureNestedPanelWidth(UiSession.SessionPanel panel) {
    float w = 0f;
    for (UiSession.SessionRoot child : panel.children) {
      w = Math.max(w, naturalMainWidth(child));
    }
    return Math.max(session.minHit(), w + 2f * session.padOf(panel.padLogical, session.uiScale));
  }

  float dropdownHeight() {
    return session.minHit();
  }

  float dropdownWidth(UiSession.SessionDropdown dropdown) {
    float textW =
        session.measure.advance(dropdown.selected(), TextStyle.Role.BODY)
            + UiSession.BUTTON_PAD * 2f * session.uiScale;
    return Math.max(session.minHit(), textW);
  }

  float layoutDropdown(UiSession.SessionDropdown dropdown, float x, float y, float maxW) {
    float dw = Math.min(Math.max(session.minHit(), maxW), dropdownWidth(dropdown));
    if (maxW > 0f && maxW < Float.POSITIVE_INFINITY) {
      dw = Math.max(session.minHit(), Math.min(maxW, Math.max(dw, maxW)));
    }
    dw = Math.max(session.minHit(), dw);
    float dh = dropdownHeight();
    dropdown.bounds = new UiBounds(x, y, dw, dh);
    session.recorder.onLayout(
        dropdown.id, dropdown.bounds.x, dropdown.bounds.y, dropdown.bounds.width, dropdown.bounds.height);
    return y + dh;
  }

  void layoutOpenDropdownPopup(float left, float top, float contentW, float contentH) {
    UiSession.SessionDropdown dropdown = session.openDropdown;
    if (dropdown == null || !dropdown.open || dropdown.bounds == null) {
      return;
    }
    float itemH = session.minHit();
    float popupW = Math.max(dropdown.bounds.width, session.minHit());
    for (UiSession.SessionDropdownItem item : dropdown.items) {
      float iw =
          session.measure.advance(item.labelText, TextStyle.Role.BODY)
              + UiSession.BUTTON_PAD * 2f * session.uiScale;
      popupW = Math.max(popupW, iw);
    }
    popupW = Math.min(popupW, Math.max(session.minHit(), contentW));
    dropdown.popupContentHeight =
        dropdown.items.isEmpty() ? itemH : dropdown.items.size() * itemH;
    float maxPopupH = Math.max(itemH, Math.min(contentH * 0.5f, 6f * itemH));
    float popupH = Math.min(dropdown.popupContentHeight, maxPopupH);
    popupH = Math.max(itemH, popupH);
    float px = dropdown.bounds.x;
    if (px + popupW > left + contentW) {
      px = Math.max(left, left + contentW - popupW);
    }
    float py = dropdown.bounds.y + dropdown.bounds.height;
    if (py + popupH > top + contentH) {
      py = Math.max(top, dropdown.bounds.y - popupH);
    }
    dropdown.popupBounds = new UiBounds(px, py, popupW, popupH);
    float maxOffset = Math.max(0f, dropdown.popupContentHeight - popupH);
    if (dropdown.popupOffset < 0f) {
      dropdown.popupOffset = 0f;
    } else if (dropdown.popupOffset > maxOffset) {
      dropdown.popupOffset = maxOffset;
    }
    float cursor = py - dropdown.popupOffset;
    for (UiSession.SessionDropdownItem item : dropdown.items) {
      if (!item.visible) {
        item.bounds = null;
        continue;
      }
      item.bounds = new UiBounds(px, cursor, popupW, itemH);
      session.recorder.onLayout(
          item.id, item.bounds.x, item.bounds.y, item.bounds.width, item.bounds.height);
      cursor += itemH;
    }
  }

  float measureListHeight(UiSession.SessionList list) {
    if (list.requestedViewportHeight > 0f) {
      return Math.max(session.minHit(), list.requestedViewportHeight * session.uiScale);
    }
    float content = Math.max(session.minHit(), list.items.size() * session.minHit());
    return content;
  }

  float measureListWidth(UiSession.SessionList list) {
    float w = session.minHit();
    for (UiSession.SessionListItem item : list.items) {
      float iw =
          session.measure.advance(item.labelText, TextStyle.Role.BODY)
              + UiSession.BUTTON_PAD * 2f * session.uiScale;
      w = Math.max(w, iw);
    }
    return w;
  }

  float layoutList(UiSession.SessionList list, float x, float y, float maxW, float remainingH) {
    float viewportH;
    if (list.requestedViewportHeight > 0f) {
      viewportH = Math.max(session.minHit(), list.requestedViewportHeight * session.uiScale);
    } else if (remainingH > 0f && remainingH < Float.POSITIVE_INFINITY) {
      viewportH = Math.max(session.minHit(), remainingH);
    } else {
      viewportH = measureListHeight(list);
    }
    float width = Math.max(session.minHit(), maxW > 0f ? maxW : measureListWidth(list));
    list.bounds = new UiBounds(x, y, width, viewportH);
    session.recorder.onLayout(
        list.id, list.bounds.x, list.bounds.y, list.bounds.width, list.bounds.height);
    list.contentHeight = list.items.size() * session.minHit();
    float maxOffset = Math.max(0f, list.contentHeight - viewportH);
    if (list.mainOffset < 0f) {
      list.mainOffset = 0f;
    } else if (list.mainOffset > maxOffset) {
      list.mainOffset = maxOffset;
    }
    float cursor = y - list.mainOffset;
    for (UiSession.SessionListItem item : list.items) {
      if (!item.visible) {
        item.bounds = null;
        continue;
      }
      item.bounds = new UiBounds(x, cursor, width, session.minHit());
      session.recorder.onLayout(
          item.id, item.bounds.x, item.bounds.y, item.bounds.width, item.bounds.height);
      cursor += session.minHit();
    }
    UiSession.SessionRoot focused = null;
    String focusedId = session.focusScope.focusedId();
    if (focusedId != null) {
      focused = session.findById(focusedId);
    }
    if (list.followFocus && focused instanceof UiSession.SessionListItem) {
      UiSession.SessionListItem item = (UiSession.SessionListItem) focused;
      if (item.list == list && item.bounds != null) {
        float newOffset = list.mainOffset;
        if (item.bounds.y < list.bounds.y) {
          newOffset -= (list.bounds.y - item.bounds.y);
        } else if (item.bounds.y + item.bounds.height > list.bounds.y + list.bounds.height) {
          newOffset += (item.bounds.y + item.bounds.height) - (list.bounds.y + list.bounds.height);
        }
        if (newOffset < 0f) {
          newOffset = 0f;
        } else if (newOffset > maxOffset) {
          newOffset = maxOffset;
        }
        if (Math.abs(newOffset - list.mainOffset) >= 0.01f) {
          list.mainOffset = newOffset;
          cursor = y - list.mainOffset;
          for (UiSession.SessionListItem again : list.items) {
            if (!again.visible) {
              again.bounds = null;
              continue;
            }
            again.bounds = new UiBounds(x, cursor, width, session.minHit());
            session.recorder.onLayout(
                again.id, again.bounds.x, again.bounds.y, again.bounds.width, again.bounds.height);
            cursor += session.minHit();
          }
        }
      }
    }
    return y + viewportH;
  }

  float tabWidth(UiSession.SessionTab tab) {
    float textW =
        session.measure.advance(tab.labelText, TextStyle.Role.BODY)
            + UiSession.BUTTON_PAD * 2f * session.uiScale;
    return Math.max(session.minHit(), textW);
  }

  float measureTabsWidth(UiSession.SessionTabs tabs) {
    tabs.applyPageVisibility();
    float gap = session.flowGap();
    float bar = 0f;
    for (int i = 0; i < tabs.tabs.size(); i++) {
      if (i > 0) {
        bar += gap;
      }
      bar += tabWidth(tabs.tabs.get(i));
    }
    float pageW = 0f;
    UiSession.SessionRoot page = tabs.selectedPage();
    if (page != null && page.visible) {
      pageW = naturalMainWidth(page);
    }
    return Math.max(session.minHit(), Math.max(bar, pageW));
  }

  float measureTabsHeight(UiSession.SessionTabs tabs, float maxW) {
    tabs.applyPageVisibility();
    float height = session.minHit();
    UiSession.SessionRoot page = tabs.selectedPage();
    if (page != null && page.visible) {
      height += session.flowGap() + naturalMainHeight(page, maxW);
    }
    return height;
  }

  float layoutTabs(UiSession.SessionTabs tabs, float x, float y, float maxW, float remainingH) {
    tabs.applyPageVisibility();
    float gap = session.flowGap();
    float barH = session.minHit();
    float cursorX = x;
    float barW = 0f;
    for (int i = 0; i < tabs.tabs.size(); i++) {
      UiSession.SessionTab tab = tabs.tabs.get(i);
      if (i > 0) {
        cursorX += gap;
        barW += gap;
      }
      float tw = tabWidth(tab);
      tab.bounds = new UiBounds(cursorX, y, tw, barH);
      session.recorder.onLayout(tab.id, tab.bounds.x, tab.bounds.y, tab.bounds.width, tab.bounds.height);
      cursorX += tw;
      barW += tw;
    }
    float width = Math.max(session.minHit(), maxW > 0f && maxW < Float.POSITIVE_INFINITY ? maxW : Math.max(barW, session.minHit()));
    float pageTop = y + barH;
    float pageH = 0f;
    UiSession.SessionRoot page = tabs.selectedPage();
    if (page != null && page.visible) {
      pageTop += gap;
      float pageRemain =
          remainingH > 0f && remainingH < Float.POSITIVE_INFINITY
              ? Math.max(0f, remainingH - barH - gap)
              : Float.POSITIVE_INFINITY;
      layoutBodyRoot(page, x, pageTop, width, pageRemain);
      if (page.bounds != null) {
        pageH = page.bounds.height;
        width = Math.max(width, page.bounds.width);
      }
    }
    for (UiSession.SessionTab tab : tabs.tabs) {
      if (tab.page != null && tab.page != page) {
        session.clearBounds(tab.page);
      }
    }
    float height = barH + (pageH > 0f ? gap + pageH : 0f);
    tabs.bounds = new UiBounds(x, y, width, Math.max(barH, height));
    session.recorder.onLayout(
        tabs.id, tabs.bounds.x, tabs.bounds.y, tabs.bounds.width, tabs.bounds.height);
    return y + tabs.bounds.height;
  }

}
