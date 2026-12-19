package io.github.worldsmiths.core.ui;

import io.github.worldsmiths.core.Clock;
import io.github.worldsmiths.core.Draw2D;
import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.Font;
import io.github.worldsmiths.core.Input;
import io.github.worldsmiths.core.Localization;
import io.github.worldsmiths.core.Textures;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Shared retained-tree session: layout, hit, focus, and draw for Default and Fake kits. */
final class UiSession {

  static final float MIN_HIT = 48f;
  private static final float PANEL_BAND = 40f;
  private static final float BUTTON_PAD = 16f;
  private static final float CHILD_GAP = 8f;

  private float minHit() {
    return MIN_HIT * uiScale;
  }

  /** Default rhythm between roots and inside boxes that have not called {@code gap}. */
  private float flowGap() {
    return CHILD_GAP * uiScale;
  }

  private float gapOf(SessionVBox box) {
    float logical = box.gapLogical == null ? CHILD_GAP : box.gapLogical;
    return logical * uiScale;
  }

  private float gapOf(SessionHBox box) {
    float logical = box.gapLogical == null ? CHILD_GAP : box.gapLogical;
    return logical * uiScale;
  }

  private float gapOf(SessionGrid box) {
    float logical = box.gapLogical == null ? CHILD_GAP : box.gapLogical;
    return logical * uiScale;
  }

  private static float padOf(float padLogical, float uiScale) {
    return padLogical * uiScale;
  }

  private UiMeasure measure;
  private Textures textures;
  private Input input;
  private Clock clock;
  private final UiRecorder recorder;
  private final SessionFocusScope focusScope;

  private Theme theme = Theme.defaults();
  private int viewportWidth;
  private int viewportHeight;
  private Insets insets = Insets.ZERO;
  private float uiScale = 1f;

  private final List<SessionRoot> roots = new ArrayList<SessionRoot>();
  private boolean laidOut;

  UiSession(UiMeasure measure, UiRecorder recorder) {
    this.measure = measure;
    this.recorder = recorder == null ? UiRecorder.NONE : recorder;
    this.focusScope = new SessionFocusScope();
  }

  void bindTextures(Textures textures) {
    this.textures = textures;
  }

  /** Wire the bag {@link Input} so focused TextFields can request/release text focus. */
  void bindInput(Input input) {
    this.input = input;
  }

  /** Optional draw-time clock for TextField caret blink; falls back to wall millis when null. */
  void bindClock(Clock clock) {
    this.clock = clock;
  }

  void bindMeasure(UiMeasure next) {
    this.measure = Objects.requireNonNull(next, "measure");
    laidOut = false;
  }

  void unbindMeasure() {
    this.measure = null;
    laidOut = false;
  }

  SessionFocusScope focusScope() {
    return focusScope;
  }

  void setTheme(Theme theme) {
    if (theme != null) {
      this.theme = theme;
      laidOut = false;
    }
  }

  Theme theme() {
    return theme;
  }

  float uiScale() {
    return uiScale;
  }

  void setViewport(int width, int height, Insets insets, float uiScale) {
    this.viewportWidth = Math.max(0, width);
    this.viewportHeight = Math.max(0, height);
    this.insets = insets == null ? Insets.ZERO : insets;
    this.uiScale = uiScale <= 0f ? 1f : uiScale;
    laidOut = false;
  }

  void clear() {
    for (SessionRoot root : roots) {
      disposeTree(root);
    }
    roots.clear();
    focusScope.reset();
    resetPointerGesture();
    laidOut = false;
  }

  private void disposeTree(SessionRoot root) {
    if (root instanceof SessionVBox) {
      for (SessionRoot child : ((SessionVBox) root).children) {
        disposeTree(child);
      }
    } else if (root instanceof SessionHBox) {
      for (SessionRoot child : ((SessionHBox) root).children) {
        disposeTree(child);
      }
    } else if (root instanceof SessionGrid) {
      for (SessionRoot child : ((SessionGrid) root).children) {
        disposeTree(child);
      }
    } else if (root instanceof SessionScroll) {
      SessionRoot child = ((SessionScroll) root).child;
      if (child != null) {
        disposeTree(child);
      }
    } else if (root instanceof SessionPanel) {
      for (SessionLabel child : ((SessionPanel) root).labels) {
        recorder.onDispose(child.id);
      }
    } else if (root instanceof SessionModal) {
      SessionModal modal = (SessionModal) root;
      if (modal.dismiss != null) {
        recorder.onDispose(modal.dismiss.id);
      }
    }
    if (root instanceof SessionToggle) {
      ((SessionToggle) root).unlinkLabel();
    }
    if (root instanceof SessionSlider) {
      ((SessionSlider) root).unlinkLabel();
    }
    if (root instanceof SessionTextField) {
      ((SessionTextField) root).unlinkLabel();
    }
    recorder.onDispose(root.id);
  }

  SessionButton button(String id, String label) {
    SessionButton btn = new SessionButton(id, label == null ? "" : label, null);
    addRoot(btn, UiLeafType.BUTTON);
    return btn;
  }

  SessionButton buttonKey(String id, String key) {
    SessionButton btn = new SessionButton(id, "", key == null ? "" : key);
    addRoot(btn, UiLeafType.BUTTON);
    return btn;
  }

  SessionLabel label(String id, String text) {
    SessionLabel leaf = new SessionLabel(id, text == null ? "" : text, null);
    addRoot(leaf, UiLeafType.LABEL);
    return leaf;
  }

  SessionLabel labelKey(String id, String key) {
    SessionLabel leaf = new SessionLabel(id, "", key == null ? "" : key);
    addRoot(leaf, UiLeafType.LABEL);
    return leaf;
  }

  SessionToggle toggle(String id) {
    SessionToggle leaf = new SessionToggle(id);
    addRoot(leaf, UiLeafType.TOGGLE);
    return leaf;
  }

  SessionSlider slider(String id) {
    SessionSlider leaf = new SessionSlider(id);
    addRoot(leaf, UiLeafType.SLIDER);
    return leaf;
  }

  SessionTextField textField(String id) {
    SessionTextField leaf = new SessionTextField(id, null);
    addRoot(leaf, UiLeafType.TEXTFIELD);
    return leaf;
  }

  SessionTextField textFieldKey(String id, String key) {
    SessionTextField leaf = new SessionTextField(id, key == null ? "" : key);
    addRoot(leaf, UiLeafType.TEXTFIELD);
    return leaf;
  }

  SessionProgressBar progress(String id) {
    SessionProgressBar leaf = new SessionProgressBar(id);
    addRoot(leaf, UiLeafType.PROGRESS);
    return leaf;
  }

  SessionImage image(String id, String path) {
    SessionImage leaf = new SessionImage(id, path);
    addRoot(leaf, UiLeafType.IMAGE);
    return leaf;
  }

  SessionCheckBox checkbox(String id, String label) {
    SessionCheckBox leaf = new SessionCheckBox(id, label == null ? "" : label, null);
    addRoot(leaf, UiLeafType.CHECKBOX);
    return leaf;
  }

  SessionCheckBox checkboxKey(String id, String key) {
    SessionCheckBox leaf = new SessionCheckBox(id, "", key == null ? "" : key);
    addRoot(leaf, UiLeafType.CHECKBOX);
    return leaf;
  }

  SessionRadioGroup radioGroup(String id) {
    SessionRadioGroup group = new SessionRadioGroup(id);
    addRoot(group, UiLeafType.RADIO_GROUP);
    return group;
  }

  SessionRadio radio(String id, String label) {
    SessionRadio leaf = new SessionRadio(id, label == null ? "" : label, null);
    addRoot(leaf, UiLeafType.RADIO);
    return leaf;
  }

  SessionRadio radioKey(String id, String key) {
    SessionRadio leaf = new SessionRadio(id, "", key == null ? "" : key);
    addRoot(leaf, UiLeafType.RADIO);
    return leaf;
  }

  /** New roots are not in the last layout, so the next draw/hit must lay out again. */
  private void addRoot(SessionRoot root, UiLeafType type) {
    roots.add(root);
    recorder.onCreate(root.id, type);
    laidOut = false;
  }

  void refreshLocalized(Localization localization) {
    Objects.requireNonNull(localization, "localization");
    for (SessionRoot root : roots) {
      refreshLocalizedNode(root, localization);
    }
    laidOut = false;
  }

  private void refreshLocalizedNode(SessionRoot root, Localization localization) {
    if (root instanceof SessionButton) {
      ((SessionButton) root).refreshLocalized(localization);
    } else if (root instanceof SessionLabel) {
      ((SessionLabel) root).refreshLocalized(localization);
    } else if (root instanceof SessionTextField) {
      ((SessionTextField) root).refreshLocalized(localization);
    } else if (root instanceof SessionCheckBox) {
      ((SessionCheckBox) root).refreshLocalized(localization);
    } else if (root instanceof SessionRadio) {
      ((SessionRadio) root).refreshLocalized(localization);
    } else if (root instanceof SessionRadioGroup) {
      for (SessionRadio child : ((SessionRadioGroup) root).radios) {
        child.refreshLocalized(localization);
      }
    } else if (root instanceof SessionVBox) {
      for (SessionRoot child : ((SessionVBox) root).children) {
        refreshLocalizedNode(child, localization);
      }
    } else if (root instanceof SessionHBox) {
      for (SessionRoot child : ((SessionHBox) root).children) {
        refreshLocalizedNode(child, localization);
      }
    } else if (root instanceof SessionGrid) {
      for (SessionRoot child : ((SessionGrid) root).children) {
        refreshLocalizedNode(child, localization);
      }
    } else if (root instanceof SessionScroll) {
      SessionRoot child = ((SessionScroll) root).child;
      if (child != null) {
        refreshLocalizedNode(child, localization);
      }
    } else if (root instanceof SessionPanel) {
      for (SessionLabel child : ((SessionPanel) root).labels) {
        child.refreshLocalized(localization);
      }
    } else if (root instanceof SessionModal) {
      SessionModal modal = (SessionModal) root;
      if (modal.dismiss != null) {
        modal.dismiss.refreshLocalized(localization);
      }
    }
  }

  SessionPanel panel(String id) {
    SessionPanel panel = new SessionPanel(id);
    addRoot(panel, UiLeafType.PANEL);
    return panel;
  }

  SessionVBox vbox(String id) {
    SessionVBox box = new SessionVBox(id);
    addRoot(box, UiLeafType.VBOX);
    return box;
  }

  SessionHBox hbox(String id) {
    SessionHBox box = new SessionHBox(id);
    addRoot(box, UiLeafType.HBOX);
    return box;
  }

  SessionGrid grid(String id) {
    SessionGrid grid = new SessionGrid(id);
    addRoot(grid, UiLeafType.GRID);
    return grid;
  }

  SessionSpacer spacer(String id) {
    SessionSpacer leaf = new SessionSpacer(id);
    roots.add(leaf);
    recorder.onCreate(id, UiLeafType.SPACER);
    return leaf;
  }

  SessionScroll scroll(String id) {
    SessionScroll scroll = new SessionScroll(id);
    addRoot(scroll, UiLeafType.SCROLL);
    return scroll;
  }

  SessionModal modalOverlay(String id) {
    SessionModal modal = new SessionModal(id);
    addRoot(modal, UiLeafType.MODAL);
    return modal;
  }

  void dock(UiNode node, Dock dock) {
    Objects.requireNonNull(node, "node");
    Objects.requireNonNull(dock, "dock");
    if (!(node instanceof SessionRoot)) {
      throw new EngineException("dock requires a session UiNode");
    }
    SessionRoot root = (SessionRoot) node;
    if (!roots.contains(root)) {
      throw new EngineException("dock requires a root node; nested children cannot be docked");
    }
    root.dock = dock;
    laidOut = false;
  }

  private void reparent(SessionRoot child, SessionRoot container) {
    roots.remove(child);
    child.dock = null;
    if (child instanceof SessionButton) {
      ((SessionButton) child).parentContainer = container;
    } else if (child instanceof SessionLabel) {
      ((SessionLabel) child).parentContainer = container;
    } else if (child instanceof SessionToggle) {
      ((SessionToggle) child).parentContainer = container;
    } else if (child instanceof SessionSlider) {
      ((SessionSlider) child).parentContainer = container;
    } else if (child instanceof SessionTextField) {
      ((SessionTextField) child).parentContainer = container;
    } else if (child instanceof SessionProgressBar) {
      ((SessionProgressBar) child).parentContainer = container;
    } else if (child instanceof SessionImage) {
      ((SessionImage) child).parentContainer = container;
    } else if (child instanceof SessionCheckBox) {
      ((SessionCheckBox) child).parentContainer = container;
    } else if (child instanceof SessionRadio) {
      ((SessionRadio) child).parentContainer = container;
    } else if (child instanceof SessionRadioGroup) {
      ((SessionRadioGroup) child).parentContainer = container;
    } else if (child instanceof SessionVBox) {
      ((SessionVBox) child).parentContainer = container;
    } else if (child instanceof SessionHBox) {
      ((SessionHBox) child).parentContainer = container;
    } else if (child instanceof SessionGrid) {
      ((SessionGrid) child).parentContainer = container;
    } else if (child instanceof SessionScroll) {
      ((SessionScroll) child).parentContainer = container;
    } else if (child instanceof SessionSpacer) {
      ((SessionSpacer) child).parentContainer = container;
    }
  }

  private void addChild(SessionRoot container, List<SessionRoot> children, UiNode node) {
    if (!(node instanceof SessionRoot)) {
      return;
    }
    SessionRoot child = (SessionRoot) node;
    if (child instanceof SessionRadio && !(container instanceof SessionRadioGroup)) {
      throw new EngineException("Radio must be added to a RadioGroup");
    }
    reparent(child, container);
    if (!children.contains(child)) {
      children.add(child);
    }
    laidOut = false;
  }

  void layout() {
    if (measure == null) {
      throw new EngineException("UiKit measure unbound; call bindMeasure(Font) before layout");
    }
    float left = insets.left;
    float top = insets.top;
    float contentW = Math.max(0, viewportWidth - insets.left - insets.right);
    float contentH = Math.max(0, viewportHeight - insets.top - insets.bottom);

    int bareRootButtons = 0;
    for (SessionRoot root : roots) {
      if (root instanceof SessionButton) {
        bareRootButtons++;
      }
    }
    if (bareRootButtons > 1) {
      throw new EngineException(
          "multiple root buttons require a VBox/HBox container; got "
              + bareRootButtons
              + " bare root buttons");
    }

    SessionPanel panel = null;
    SessionModal modal = null;
    List<SessionRoot> bodyRoots = new ArrayList<SessionRoot>();
    for (SessionRoot root : roots) {
      if (root instanceof SessionPanel) {
        panel = (SessionPanel) root;
      } else if (root instanceof SessionModal) {
        modal = (SessionModal) root;
      } else {
        bodyRoots.add(root);
      }
    }

    // Multi-root same-edge: last-wins — earlier same-edge docks fall back to undocked top-pack.
    SessionRoot topDocked = null;
    SessionRoot bottomDocked = null;
    SessionRoot leftDocked = null;
    SessionRoot rightDocked = null;
    List<SessionRoot> flowRoots = new ArrayList<SessionRoot>();
    for (SessionRoot root : bodyRoots) {
      if (root.dock == Dock.TOP) {
        if (topDocked != null) {
          flowRoots.add(topDocked);
        }
        topDocked = root;
      } else if (root.dock == Dock.BOTTOM) {
        if (bottomDocked != null) {
          flowRoots.add(bottomDocked);
        }
        bottomDocked = root;
      } else if (root.dock == Dock.LEFT) {
        if (leftDocked != null) {
          flowRoots.add(leftDocked);
        }
        leftDocked = root;
      } else if (root.dock == Dock.RIGHT) {
        if (rightDocked != null) {
          flowRoots.add(rightDocked);
        }
        rightDocked = root;
      } else {
        flowRoots.add(root);
      }
    }

    float yCursor = top;
    if (panel != null) {
      float h = PANEL_BAND * uiScale;
      float panelPad = padOf(panel.padLogical, uiScale);
      panel.bounds = new UiBounds(left, yCursor, contentW, h);
      recorder.onLayout(panel.id, panel.bounds.x, panel.bounds.y, panel.bounds.width, panel.bounds.height);
      for (SessionLabel child : panel.labels) {
        float cw = measure.advance(child.text, child.role) + BUTTON_PAD * uiScale;
        float ch = measure.lineHeight(child.role);
        child.bounds =
            new UiBounds(
                panel.bounds.x + panelPad,
                panel.bounds.y + panelPad,
                cw,
                ch);
        recorder.onLayout(
            child.id, child.bounds.x, child.bounds.y, child.bounds.width, child.bounds.height);
      }
      yCursor += h + CHILD_GAP * uiScale;
    }

    float insetX = left + BUTTON_PAD * uiScale;
    float bodyMaxW = contentW - BUTTON_PAD * 2f * uiScale;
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
    for (SessionRoot root : flowRoots) {
      y = layoutBodyRoot(root, flowX, y, flowW, flowH);
    }

    if (modal != null) {
      float modalW = Math.min(contentW * 0.85f, 300f * uiScale);
      float modalH = Math.min(contentH * 0.45f, 220f * uiScale);
      modalW = Math.max(modalW, minHit());
      modalH = Math.max(modalH, minHit());
      float mx = left + (contentW - modalW) * 0.5f;
      float my = top + (contentH - modalH) * 0.5f;
      modal.bounds = new UiBounds(mx, my, modalW, modalH);
      recorder.onLayout(
          modal.id, modal.bounds.x, modal.bounds.y, modal.bounds.width, modal.bounds.height);
      if (modal.dismiss != null) {
        float dw =
            Math.max(
                minHit(),
                measure.advance(modal.dismiss.labelText, modal.dismiss.role)
                    + BUTTON_PAD * 2f * uiScale);
        float dh = Math.max(minHit(), 48f * uiScale);
        modal.dismiss.ellipsize = false;
        modal.dismiss.bounds =
            new UiBounds(mx + (modalW - dw) * 0.5f, my + modalH - dh - 12f * uiScale, dw, dh);
        recorder.onLayout(
            modal.dismiss.id,
            modal.dismiss.bounds.x,
            modal.dismiss.bounds.y,
            modal.dismiss.bounds.width,
            modal.dismiss.bounds.height);
      }
    }

    laidOut = true;
  }

  /** Layout one body root at {@code (x,y)}; returns next flow y (after gap). */
  private float layoutBodyRoot(SessionRoot root, float x, float y, float maxW, float remainingH) {
    if (root instanceof SessionVBox) {
      SessionVBox box = (SessionVBox) root;
      return layoutVBox(box, x, y, maxW, remainingH) - gapOf(box) + flowGap();
    }
    if (root instanceof SessionHBox) {
      SessionHBox box = (SessionHBox) root;
      return layoutHBox(box, x, y, maxW) - gapOf(box) + flowGap();
    }
    if (root instanceof SessionGrid) {
      SessionGrid grid = (SessionGrid) root;
      return layoutGrid(grid, x, y, maxW) - gapOf(grid) + flowGap();
    }
    if (root instanceof SessionScroll) {
      return layoutScroll((SessionScroll) root, x, y, maxW, remainingH);
    }
    if (root instanceof SessionButton) {
      return layoutButton((SessionButton) root, x, y) + CHILD_GAP * uiScale;
    }
    if (root instanceof SessionLabel) {
      return layoutLabel((SessionLabel) root, x, y) + CHILD_GAP * uiScale;
    }
    if (root instanceof SessionToggle) {
      return layoutToggle((SessionToggle) root, x, y) + CHILD_GAP * uiScale;
    }
    if (root instanceof SessionSlider) {
      return layoutSlider((SessionSlider) root, x, y) + CHILD_GAP * uiScale;
    }
    if (root instanceof SessionTextField) {
      return layoutTextField((SessionTextField) root, x, y) + CHILD_GAP * uiScale;
    }
    if (root instanceof SessionProgressBar) {
      return layoutProgress((SessionProgressBar) root, x, y) + CHILD_GAP * uiScale;
    }
    if (root instanceof SessionImage) {
      SessionImage image = (SessionImage) root;
      placeImage(image, x, y);
      return y + image.bounds.height + CHILD_GAP * uiScale;
    }
    if (root instanceof SessionCheckBox) {
      return layoutCheckBox((SessionCheckBox) root, x, y) + CHILD_GAP * uiScale;
    }
    if (root instanceof SessionRadioGroup) {
      return layoutRadioGroup((SessionRadioGroup) root, x, y, maxW);
    }
    if (root instanceof SessionRadio) {
      throw new EngineException("Radio must be under a RadioGroup");
    }
    if (root instanceof SessionSpacer) {
      return placeSpacer((SessionSpacer) root, x, y, true) + flowGap();
    }
    return y;
  }

  private float measureBodyRootHeight(SessionRoot root, float maxW) {
    if (root instanceof SessionVBox) {
      return measureVBoxHeight((SessionVBox) root, maxW);
    }
    if (root instanceof SessionHBox) {
      return measureHBoxHeight((SessionHBox) root);
    }
    if (root instanceof SessionGrid) {
      return measureGridHeight((SessionGrid) root);
    }
    if (root instanceof SessionScroll) {
      return measureDockedScrollHeight((SessionScroll) root, maxW);
    }
    if (root instanceof SessionButton) {
      return buttonHeight((SessionButton) root);
    }
    if (root instanceof SessionLabel) {
      return labelHeight((SessionLabel) root);
    }
    if (root instanceof SessionToggle) {
      return toggleHeight();
    }
    if (root instanceof SessionSlider) {
      return sliderHeight();
    }
    if (root instanceof SessionTextField) {
      return textFieldHeight();
    }
    if (root instanceof SessionProgressBar) {
      return progressHeight();
    }
    if (root instanceof SessionImage) {
      return ((SessionImage) root).heightPx();
    }
    if (root instanceof SessionCheckBox) {
      return checkBoxHeight((SessionCheckBox) root);
    }
    if (root instanceof SessionRadioGroup) {
      return measureRadioGroupHeight((SessionRadioGroup) root);
    }
    if (root instanceof SessionRadio) {
      return radioHeight((SessionRadio) root);
    }
    if (root instanceof SessionSpacer) {
      return ((SessionSpacer) root).mainPx();
    }
    return 0f;
  }

  private float measureDockedScrollHeight(SessionScroll scroll, float maxW) {
    if (scroll.axis == Scroll.Axis.HORIZONTAL) {
      SessionRoot child = scroll.child;
      if (child != null) {
        return Math.max(minHit(), measureContentHeight(child, maxW));
      }
      return minHit();
    }
    if (scroll.requestedViewportHeight > 0f) {
      return Math.max(minHit(), scroll.requestedViewportHeight * uiScale);
    }
    return minHit();
  }

  private float measureDockedScrollWidth(SessionScroll scroll) {
    if (scroll.axis == Scroll.Axis.HORIZONTAL) {
      if (scroll.requestedViewportWidth > 0f) {
        return Math.max(minHit(), scroll.requestedViewportWidth * uiScale);
      }
      SessionRoot child = scroll.child;
      if (child != null) {
        return Math.max(minHit(), measureContentWidth(child));
      }
      return minHit();
    }
    SessionRoot child = scroll.child;
    if (child != null) {
      return Math.max(minHit(), measureContentWidth(child));
    }
    return minHit();
  }

  private float measureBodyRootWidth(SessionRoot root, float maxH) {
    if (root instanceof SessionVBox) {
      return measureVBoxWidth((SessionVBox) root);
    }
    if (root instanceof SessionHBox) {
      return measureHBoxWidth((SessionHBox) root);
    }
    if (root instanceof SessionGrid) {
      return measureGridWidth((SessionGrid) root);
    }
    if (root instanceof SessionScroll) {
      return measureDockedScrollWidth((SessionScroll) root);
    }
    if (root instanceof SessionRadioGroup) {
      return measureRadioGroupWidth((SessionRadioGroup) root);
    }
    return naturalMainWidth(root);
  }

  private float measureHBoxHeight(SessionHBox box) {
    float h = 0f;
    for (SessionRoot child : box.children) {
      if (child instanceof SessionButton) {
        h = Math.max(h, buttonHeight((SessionButton) child));
      } else if (child instanceof SessionLabel) {
        h = Math.max(h, labelHeight((SessionLabel) child));
      } else if (child instanceof SessionToggle) {
        h = Math.max(h, toggleHeight());
      } else if (child instanceof SessionSlider) {
        h = Math.max(h, sliderHeight());
      } else if (child instanceof SessionTextField) {
        h = Math.max(h, textFieldHeight());
      } else if (child instanceof SessionProgressBar) {
        h = Math.max(h, progressHeight());
      } else if (child instanceof SessionImage) {
        h = Math.max(h, ((SessionImage) child).heightPx());
      } else if (child instanceof SessionCheckBox) {
        h = Math.max(h, checkBoxHeight((SessionCheckBox) child));
      } else if (child instanceof SessionRadioGroup) {
        h = Math.max(h, measureRadioGroupHeight((SessionRadioGroup) child));
      } else if (child instanceof SessionVBox) {
        h = Math.max(h, measureVBoxHeight((SessionVBox) child, Float.POSITIVE_INFINITY));
      } else if (child instanceof SessionHBox) {
        h = Math.max(h, measureHBoxHeight((SessionHBox) child));
      } else if (child instanceof SessionGrid) {
        h = Math.max(h, measureGridHeight((SessionGrid) child));
      } else if (child instanceof SessionScroll) {
        SessionScroll scroll = (SessionScroll) child;
        h = Math.max(h, scroll.bounds != null ? scroll.bounds.height : minHit());
      }
    }
    return h;
  }

  private float measureVBoxHeight(SessionVBox box, float maxW) {
    float pad = padOf(box.padLogical, uiScale);
    float innerW = Math.max(0f, maxW - 2f * pad);
    float gap = gapOf(box);
    float height = 0f;
    boolean any = false;
    for (SessionRoot child : box.children) {
      if (any) {
        height += gap;
      }
      if (child instanceof SessionButton) {
        height += buttonHeight((SessionButton) child);
      } else if (child instanceof SessionLabel) {
        height += labelHeightFor((SessionLabel) child, innerW);
      } else if (child instanceof SessionToggle) {
        height += toggleHeight();
      } else if (child instanceof SessionSlider) {
        height += sliderHeight();
      } else if (child instanceof SessionTextField) {
        height += textFieldHeight();
      } else if (child instanceof SessionProgressBar) {
        height += progressHeight();
      } else if (child instanceof SessionImage) {
        height += ((SessionImage) child).heightPx();
      } else if (child instanceof SessionCheckBox) {
        height += checkBoxHeight((SessionCheckBox) child);
      } else if (child instanceof SessionRadioGroup) {
        height += measureRadioGroupHeight((SessionRadioGroup) child);
      } else if (child instanceof SessionHBox) {
        SessionHBox row = (SessionHBox) child;
        height += measureHBoxHeight(row) + 2f * padOf(row.padLogical, uiScale);
      } else if (child instanceof SessionVBox) {
        height += measureVBoxHeight((SessionVBox) child, innerW);
      } else if (child instanceof SessionGrid) {
        height += measureGridHeight((SessionGrid) child);
      } else if (child instanceof SessionScroll) {
        SessionScroll scroll = (SessionScroll) child;
        height += scroll.bounds != null ? scroll.bounds.height : minHit();
      } else if (child instanceof SessionSpacer) {
        height += ((SessionSpacer) child).mainPx();
      }
      any = true;
    }
    return height + 2f * pad;
  }

  private float buttonHeight(SessionButton button) {
    // Glyph metrics already include uiScale via FontUiMeasure; only chrome pad scales here.
    return Math.max(minHit(), measure.lineHeight(button.role) + BUTTON_PAD * uiScale);
  }

  private float buttonWidth(SessionButton button) {
    float textW = measure.advance(button.labelText, button.role) + BUTTON_PAD * 2f * uiScale;
    return Math.max(minHit(), textW);
  }

  private float labelHeight(SessionLabel label) {
    return measure.lineHeight(label.role);
  }

  /**
   * Single-line height, or wrapped line count times line height when {@code wrap} is on and {@code
   * maxW} is narrower than the natural advance plus pad.
   */
  private float labelHeightFor(SessionLabel label, float maxW) {
    float line = measure.lineHeight(label.role);
    if (!label.wrap) {
      return line;
    }
    float natural = labelWidth(label);
    float assigned = Math.min(maxW, natural);
    if (!(assigned + 0.01f < natural)) {
      return line;
    }
    float contentW = Math.max(0f, assigned - BUTTON_PAD * uiScale);
    return line * Math.max(1, wrapLines(label.text, label.role, contentW).size());
  }

  private List<String> wrapLines(String text, TextStyle.Role role, float maxWidth) {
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

  private void wrapParagraph(String paragraph, TextStyle.Role role, float maxWidth, List<String> lines) {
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
      if (measure.advance(candidate, role) <= maxWidth + 0.01f) {
        current.setLength(0);
        current.append(candidate);
        continue;
      }
      if (current.length() > 0) {
        lines.add(current.toString());
        current.setLength(0);
      }
      if (measure.advance(word, role) <= maxWidth + 0.01f) {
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

  private int longestPrefix(String text, TextStyle.Role role, float maxWidth) {
    int lo = 0;
    int hi = text.length();
    while (lo < hi) {
      int mid = (lo + hi + 1) / 2;
      if (measure.advance(text.substring(0, mid), role) <= maxWidth + 0.01f) {
        lo = mid;
      } else {
        hi = mid - 1;
      }
    }
    return lo;
  }

  private static String joinLines(List<String> lines) {
    StringBuilder joined = new StringBuilder();
    for (int i = 0; i < lines.size(); i++) {
      if (i > 0) {
        joined.append('\n');
      }
      joined.append(lines.get(i));
    }
    return joined.toString();
  }

  private float labelWidth(SessionLabel label) {
    return measure.advance(label.text, label.role) + BUTTON_PAD * uiScale;
  }

  private float textSizePx(TextStyle.Role role) {
    TextStyle.Role safe = role == null ? TextStyle.Role.BODY : role;
    return theme.styleFor(safe).size * uiScale;
  }

  private float toggleHeight() {
    return MIN_HIT * uiScale;
  }

  private float toggleWidth() {
    return Math.max(minHit(), 72f * uiScale);
  }

  private float sliderHeight() {
    return MIN_HIT * uiScale;
  }

  private float sliderWidth() {
    return Math.max(minHit(), 160f * uiScale);
  }

  private float textFieldHeight() {
    return MIN_HIT * uiScale;
  }

  private float textFieldWidth() {
    return Math.max(minHit(), 200f * uiScale);
  }

  private float progressHeight() {
    return sliderHeight();
  }

  private float progressWidth() {
    return sliderWidth();
  }

  private float measureRadioGroupHeight(SessionRadioGroup group) {
    float gap = CHILD_GAP * uiScale;
    float height = 0f;
    boolean any = false;
    for (SessionRadio radio : group.radios) {
      if (any) {
        height += gap;
      }
      height += radioHeight(radio);
      any = true;
    }
    return height;
  }

  private float measureRadioGroupWidth(SessionRadioGroup group) {
    float w = 0f;
    for (SessionRadio radio : group.radios) {
      w = Math.max(w, radioWidth(radio));
    }
    return Math.max(minHit(), w);
  }

  private float checkBoxHeight(SessionCheckBox checkBox) {
    return Math.max(minHit(), measure.lineHeight(TextStyle.Role.BODY) + BUTTON_PAD * uiScale);
  }

  private float checkBoxWidth(SessionCheckBox checkBox) {
    float box = 24f * uiScale;
    float gap = CHILD_GAP * uiScale;
    float textW = measure.advance(checkBox.labelText, TextStyle.Role.BODY) + BUTTON_PAD * uiScale;
    return Math.max(minHit(), box + gap + textW);
  }

  private float radioHeight(SessionRadio radio) {
    return Math.max(minHit(), measure.lineHeight(TextStyle.Role.BODY) + BUTTON_PAD * uiScale);
  }

  private float radioWidth(SessionRadio radio) {
    float box = 24f * uiScale;
    float gap = CHILD_GAP * uiScale;
    float textW = measure.advance(radio.labelText, TextStyle.Role.BODY) + BUTTON_PAD * uiScale;
    return Math.max(minHit(), box + gap + textW);
  }

  private float layoutVBox(SessionVBox box, float x, float y, float maxW) {
    return layoutVBox(box, x, y, maxW, -1f);
  }

  private float layoutVBox(SessionVBox box, float x, float y, float maxW, float remainingH) {
    float pad = padOf(box.padLogical, uiScale);
    float innerX = x + pad;
    float innerY = y + pad;
    float innerW = Math.max(0f, maxW - 2f * pad);
    float innerRemainingH =
        remainingH > 0f ? Math.max(0f, remainingH - 2f * pad) : remainingH;
    float gap = gapOf(box);
    int n = box.children.size();
    float[] naturals = new float[n];
    int expandCount = 0;
    float naturalSum = 0f;
    for (int i = 0; i < n; i++) {
      SessionRoot child = box.children.get(i);
      float h = naturalMainHeight(child, innerW);
      naturals[i] = h;
      naturalSum += h;
      if (box.expands(child)) {
        expandCount++;
      }
    }
    float gaps = n > 1 ? gap * (n - 1) : 0f;
    float leftover = 0f;
    if (expandCount > 0 && innerRemainingH > 0f) {
      leftover = Math.max(0f, innerRemainingH - naturalSum - gaps);
    }
    float extra = expandCount > 0 ? leftover / expandCount : 0f;

    float cursor = innerY;
    float maxChildW = 0f;
    for (int i = 0; i < n; i++) {
      SessionRoot child = box.children.get(i);
      float main = naturals[i] + (box.expands(child) ? extra : 0f);
      float after = layoutVBoxChild(box, child, innerX, cursor, innerW, main, box.align);
      if (child.bounds != null) {
        maxChildW = Math.max(maxChildW, child.bounds.width);
      }
      cursor = after;
    }
    if (n > 0) {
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
            Math.max(minHit(), boxW),
            Math.max(0f, height + 2f * pad));
    recorder.onLayout(box.id, box.bounds.x, box.bounds.y, box.bounds.width, box.bounds.height);
    return cursor + pad + gap;
  }

  private float layoutVBoxChild(
      SessionVBox box, SessionRoot child, float x, float y, float maxW, float mainH, Align align) {
    float gap = gapOf(box);
    if (child instanceof SessionButton) {
      SessionButton btn = (SessionButton) child;
      float natural = buttonWidth(btn);
      float bw = Math.min(maxW, natural);
      float bh = Math.max(minHit(), box.expands(child) ? mainH : buttonHeight(btn));
      bw = Math.max(minHit(), bw);
      btn.ellipsize = bw + 0.01f < natural;
      float cx = crossAxisX(x, maxW, bw, align);
      btn.bounds = new UiBounds(cx, y, bw, bh);
      recorder.onLayout(btn.id, btn.bounds.x, btn.bounds.y, btn.bounds.width, btn.bounds.height);
      return y + bh + gap;
    }
    if (child instanceof SessionLabel) {
      SessionLabel lbl = (SessionLabel) child;
      float natural = labelWidth(lbl);
      float lw = Math.min(maxW, natural);
      float lh = box.expands(child) ? mainH : labelHeightFor(lbl, maxW);
      lbl.ellipsize = !lbl.wrap && lw + 0.01f < natural;
      float cx = crossAxisX(x, maxW, lw, align);
      lbl.bounds = new UiBounds(cx, y, lw, lh);
      recorder.onLayout(lbl.id, lbl.bounds.x, lbl.bounds.y, lbl.bounds.width, lbl.bounds.height);
      return y + lh + gap;
    }
    if (child instanceof SessionToggle) {
      SessionToggle toggle = (SessionToggle) child;
      float tw = Math.min(maxW, toggleWidth());
      float th = Math.max(minHit(), box.expands(child) ? mainH : toggleHeight());
      tw = Math.max(minHit(), tw);
      float cx = crossAxisX(x, maxW, tw, align);
      toggle.bounds = new UiBounds(cx, y, tw, th);
      recorder.onLayout(
          toggle.id, toggle.bounds.x, toggle.bounds.y, toggle.bounds.width, toggle.bounds.height);
      return y + th + gap;
    }
    if (child instanceof SessionSlider) {
      SessionSlider slider = (SessionSlider) child;
      slider.validateRange();
      float sw = Math.min(maxW, sliderWidth());
      float sh = Math.max(minHit(), box.expands(child) ? mainH : sliderHeight());
      sw = Math.max(minHit(), sw);
      float cx = crossAxisX(x, maxW, sw, align);
      slider.bounds = new UiBounds(cx, y, sw, sh);
      recorder.onLayout(
          slider.id, slider.bounds.x, slider.bounds.y, slider.bounds.width, slider.bounds.height);
      return y + sh + gap;
    }
    if (child instanceof SessionTextField) {
      SessionTextField field = (SessionTextField) child;
      float fw = Math.min(maxW, textFieldWidth());
      float fh = Math.max(minHit(), box.expands(child) ? mainH : textFieldHeight());
      fw = Math.max(minHit(), fw);
      float cx = crossAxisX(x, maxW, fw, align);
      field.bounds = new UiBounds(cx, y, fw, fh);
      recorder.onLayout(
          field.id, field.bounds.x, field.bounds.y, field.bounds.width, field.bounds.height);
      return y + fh + gap;
    }
    if (child instanceof SessionProgressBar) {
      SessionProgressBar progress = (SessionProgressBar) child;
      progress.validateRange();
      float pw = Math.min(maxW, progressWidth());
      float ph = Math.max(minHit(), box.expands(child) ? mainH : progressHeight());
      pw = Math.max(minHit(), pw);
      float cx = crossAxisX(x, maxW, pw, align);
      progress.bounds = new UiBounds(cx, y, pw, ph);
      recorder.onLayout(
          progress.id,
          progress.bounds.x,
          progress.bounds.y,
          progress.bounds.width,
          progress.bounds.height);
      return y + ph + gap;
    }
    if (child instanceof SessionImage) {
      SessionImage image = (SessionImage) child;
      float iw = image.widthPx();
      float ih = image.heightPx();
      Align place = align == Align.STRETCH || align == null ? Align.START : align;
      float cx = crossAxisX(x, maxW, iw, place);
      placeImage(image, cx, y);
      return y + ih + gap;
    }
    if (child instanceof SessionCheckBox) {
      SessionCheckBox checkBox = (SessionCheckBox) child;
      float natural = checkBoxWidth(checkBox);
      float cw = Math.min(maxW, natural);
      float ch = Math.max(minHit(), box.expands(child) ? mainH : checkBoxHeight(checkBox));
      cw = Math.max(minHit(), cw);
      float cx = crossAxisX(x, maxW, cw, align);
      checkBox.bounds = new UiBounds(cx, y, cw, ch);
      recorder.onLayout(
          checkBox.id,
          checkBox.bounds.x,
          checkBox.bounds.y,
          checkBox.bounds.width,
          checkBox.bounds.height);
      return y + ch + gap;
    }
    if (child instanceof SessionRadioGroup) {
      float after = layoutRadioGroup((SessionRadioGroup) child, x, y, maxW);
      return after - flowGap() + gap;
    }
    if (child instanceof SessionRadio) {
      throw new EngineException("Radio must be under a RadioGroup");
    }
    if (child instanceof SessionHBox) {
      SessionHBox nested = (SessionHBox) child;
      float after = layoutHBox(nested, x, y, maxW);
      return after - gapOf(nested) + gap;
    }
    if (child instanceof SessionVBox) {
      SessionVBox nested = (SessionVBox) child;
      float after = layoutVBox(nested, x, y, maxW);
      return after - gapOf(nested) + gap;
    }
    if (child instanceof SessionGrid) {
      SessionGrid nested = (SessionGrid) child;
      float after = layoutGrid(nested, x, y, maxW);
      return after - gapOf(nested) + gap;
    }
    if (child instanceof SessionScroll) {
      float viewportH = box.expands(child) ? Math.max(minHit(), mainH) : Math.max(minHit(), maxW);
      float after = layoutScroll((SessionScroll) child, x, y, maxW, viewportH);
      return after - flowGap() + gap;
    }
    if (child instanceof SessionSpacer) {
      SessionSpacer spacer = (SessionSpacer) child;
      float h = mainH;
      spacer.bounds = new UiBounds(x, y, 0f, h);
      recorder.onLayout(
          spacer.id, spacer.bounds.x, spacer.bounds.y, spacer.bounds.width, spacer.bounds.height);
      return y + h + gap;
    }
    return y + gap;
  }

  private float layoutRadioGroup(SessionRadioGroup group, float x, float y, float maxW) {
    float cursor = y;
    float gap = CHILD_GAP * uiScale;
    float maxChildW = 0f;
    for (SessionRadio radio : group.radios) {
      float natural = radioWidth(radio);
      float rw = Math.min(maxW, natural);
      float rh = radioHeight(radio);
      rw = Math.max(minHit(), rw);
      rh = Math.max(minHit(), rh);
      radio.bounds = new UiBounds(x, cursor, rw, rh);
      recorder.onLayout(
          radio.id, radio.bounds.x, radio.bounds.y, radio.bounds.width, radio.bounds.height);
      maxChildW = Math.max(maxChildW, rw);
      cursor += rh + gap;
    }
    if (!group.radios.isEmpty()) {
      cursor -= gap;
    }
    float height = Math.max(0f, cursor - y);
    group.bounds = new UiBounds(x, y, Math.max(minHit(), maxChildW), Math.max(0f, height));
    recorder.onLayout(
        group.id, group.bounds.x, group.bounds.y, group.bounds.width, group.bounds.height);
    return cursor + gap;
  }

  private float layoutHBox(SessionHBox box, float x, float y, float maxW) {
    float pad = padOf(box.padLogical, uiScale);
    float innerX = x + pad;
    float innerY = y + pad;
    float innerW = Math.max(0f, maxW - 2f * pad);
    float gap = gapOf(box);
    float rowH = measureHBoxHeight(box);
    int n = box.children.size();
    float[] naturals = new float[n];
    int expandCount = 0;
    float naturalSum = 0f;
    for (int i = 0; i < n; i++) {
      SessionRoot child = box.children.get(i);
      float w = naturalMainWidth(child);
      naturals[i] = w;
      naturalSum += w;
      if (box.expands(child)) {
        expandCount++;
      }
    }
    float gaps = n > 1 ? gap * (n - 1) : 0f;
    float leftover = expandCount > 0 ? Math.max(0f, innerW - naturalSum - gaps) : 0f;
    float extra = expandCount > 0 ? leftover / expandCount : 0f;

    float cursor = innerX;
    for (int i = 0; i < n; i++) {
      SessionRoot child = box.children.get(i);
      float main = naturals[i] + (box.expands(child) ? extra : 0f);
      layoutHBoxChild(
          box, child, cursor, innerY, main, rowH, innerW - (cursor - innerX), box.align);
      float used = child.bounds != null ? child.bounds.width : main;
      cursor += used + gap;
    }
    if (n > 0) {
      cursor -= gap;
    }
    float innerWidth =
        expandCount > 0
            ? Math.max(innerW, Math.max(0f, cursor - innerX))
            : Math.max(0f, cursor - innerX);
    box.bounds = new UiBounds(x, y, innerWidth + 2f * pad, rowH + 2f * pad);
    recorder.onLayout(box.id, box.bounds.x, box.bounds.y, box.bounds.width, box.bounds.height);
    return y + rowH + 2f * pad + gap;
  }

  private void layoutHBoxChild(
      SessionHBox box,
      SessionRoot child,
      float x,
      float y,
      float mainW,
      float rowH,
      float nestedMaxW,
      Align align) {
    if (child instanceof SessionButton) {
      SessionButton btn = (SessionButton) child;
      float bw = Math.max(minHit(), mainW);
      float naturalH = buttonHeight(btn);
      float bh = crossAxisSize(rowH, naturalH, align);
      float cy = crossAxisY(y, rowH, bh, align);
      btn.ellipsize = false;
      btn.bounds = new UiBounds(x, cy, bw, bh);
      recorder.onLayout(btn.id, btn.bounds.x, btn.bounds.y, btn.bounds.width, btn.bounds.height);
      return;
    }
    if (child instanceof SessionLabel) {
      SessionLabel lbl = (SessionLabel) child;
      float lw = mainW;
      float naturalH = labelHeight(lbl);
      float lh = crossAxisSize(rowH, naturalH, align);
      float cy = crossAxisY(y, rowH, lh, align);
      lbl.ellipsize = false;
      lbl.bounds = new UiBounds(x, cy, lw, lh);
      recorder.onLayout(lbl.id, lbl.bounds.x, lbl.bounds.y, lbl.bounds.width, lbl.bounds.height);
      return;
    }
    if (child instanceof SessionToggle) {
      SessionToggle toggle = (SessionToggle) child;
      float tw = Math.max(minHit(), mainW);
      float naturalH = toggleHeight();
      float th = crossAxisSize(rowH, naturalH, align);
      float cy = crossAxisY(y, rowH, th, align);
      toggle.bounds = new UiBounds(x, cy, tw, th);
      recorder.onLayout(
          toggle.id, toggle.bounds.x, toggle.bounds.y, toggle.bounds.width, toggle.bounds.height);
      return;
    }
    if (child instanceof SessionSlider) {
      SessionSlider slider = (SessionSlider) child;
      slider.validateRange();
      float sw = Math.max(minHit(), mainW);
      float naturalH = sliderHeight();
      float sh = crossAxisSize(rowH, naturalH, align);
      float cy = crossAxisY(y, rowH, sh, align);
      slider.bounds = new UiBounds(x, cy, sw, sh);
      recorder.onLayout(
          slider.id, slider.bounds.x, slider.bounds.y, slider.bounds.width, slider.bounds.height);
      return;
    }
    if (child instanceof SessionTextField) {
      SessionTextField field = (SessionTextField) child;
      float fw = Math.max(minHit(), mainW);
      float naturalH = textFieldHeight();
      float fh = crossAxisSize(rowH, naturalH, align);
      float cy = crossAxisY(y, rowH, fh, align);
      field.bounds = new UiBounds(x, cy, fw, fh);
      recorder.onLayout(
          field.id, field.bounds.x, field.bounds.y, field.bounds.width, field.bounds.height);
      return;
    }
    if (child instanceof SessionProgressBar) {
      SessionProgressBar progress = (SessionProgressBar) child;
      progress.validateRange();
      float pw = Math.max(minHit(), mainW);
      float naturalH = progressHeight();
      float ph = crossAxisSize(rowH, naturalH, align);
      float cy = crossAxisY(y, rowH, ph, align);
      progress.bounds = new UiBounds(x, cy, pw, ph);
      recorder.onLayout(
          progress.id,
          progress.bounds.x,
          progress.bounds.y,
          progress.bounds.width,
          progress.bounds.height);
      return;
    }
    if (child instanceof SessionImage) {
      SessionImage image = (SessionImage) child;
      float ih = image.heightPx();
      Align place = align == Align.STRETCH || align == null ? Align.START : align;
      float cy = crossAxisY(y, rowH, ih, place);
      placeImage(image, x, cy);
      return;
    }
    if (child instanceof SessionCheckBox) {
      SessionCheckBox checkBox = (SessionCheckBox) child;
      float cw = Math.max(minHit(), mainW);
      float naturalH = checkBoxHeight(checkBox);
      float ch = crossAxisSize(rowH, naturalH, align);
      float cy = crossAxisY(y, rowH, ch, align);
      checkBox.bounds = new UiBounds(x, cy, cw, ch);
      recorder.onLayout(
          checkBox.id,
          checkBox.bounds.x,
          checkBox.bounds.y,
          checkBox.bounds.width,
          checkBox.bounds.height);
      return;
    }
    if (child instanceof SessionRadioGroup) {
      layoutRadioGroup(
          (SessionRadioGroup) child, x, y, Math.max(0f, Math.min(nestedMaxW, mainW)));
      return;
    }
    if (child instanceof SessionRadio) {
      throw new EngineException("Radio must be under a RadioGroup");
    }
    if (child instanceof SessionVBox) {
      layoutVBox((SessionVBox) child, x, y, Math.max(0f, Math.min(nestedMaxW, mainW)));
      return;
    }
    if (child instanceof SessionHBox) {
      layoutHBox((SessionHBox) child, x, y, Math.max(0f, Math.min(nestedMaxW, mainW)));
      return;
    }
    if (child instanceof SessionGrid) {
      layoutGrid((SessionGrid) child, x, y, Math.max(0f, Math.min(nestedMaxW, mainW)));
      return;
    }
    if (child instanceof SessionSpacer) {
      SessionSpacer spacer = (SessionSpacer) child;
      spacer.bounds = new UiBounds(x, y, mainW, 0f);
      recorder.onLayout(
          spacer.id, spacer.bounds.x, spacer.bounds.y, spacer.bounds.width, spacer.bounds.height);
    }
  }

  private float naturalMainWidth(SessionRoot child) {
    if (child instanceof SessionButton) {
      return Math.max(minHit(), buttonWidth((SessionButton) child));
    }
    if (child instanceof SessionLabel) {
      return labelWidth((SessionLabel) child);
    }
    if (child instanceof SessionToggle) {
      return Math.max(minHit(), toggleWidth());
    }
    if (child instanceof SessionSlider) {
      ((SessionSlider) child).validateRange();
      return Math.max(minHit(), sliderWidth());
    }
    if (child instanceof SessionTextField) {
      return Math.max(minHit(), textFieldWidth());
    }
    if (child instanceof SessionProgressBar) {
      ((SessionProgressBar) child).validateRange();
      return Math.max(minHit(), progressWidth());
    }
    if (child instanceof SessionImage) {
      return ((SessionImage) child).widthPx();
    }
    if (child instanceof SessionCheckBox) {
      return Math.max(minHit(), checkBoxWidth((SessionCheckBox) child));
    }
    if (child instanceof SessionRadioGroup) {
      return measureRadioGroupWidth((SessionRadioGroup) child);
    }
    if (child instanceof SessionRadio) {
      return Math.max(minHit(), radioWidth((SessionRadio) child));
    }
    if (child instanceof SessionVBox) {
      return measureVBoxWidth((SessionVBox) child);
    }
    if (child instanceof SessionHBox) {
      return measureHBoxWidth((SessionHBox) child);
    }
    if (child instanceof SessionGrid) {
      return measureGridWidth((SessionGrid) child);
    }
    if (child instanceof SessionSpacer) {
      return ((SessionSpacer) child).mainPx();
    }
    return minHit();
  }

  private float naturalMainHeight(SessionRoot child, float maxW) {
    if (child instanceof SessionButton) {
      return Math.max(minHit(), buttonHeight((SessionButton) child));
    }
    if (child instanceof SessionLabel) {
      return labelHeightFor((SessionLabel) child, maxW);
    }
    if (child instanceof SessionToggle) {
      return Math.max(minHit(), toggleHeight());
    }
    if (child instanceof SessionSlider) {
      return Math.max(minHit(), sliderHeight());
    }
    if (child instanceof SessionTextField) {
      return Math.max(minHit(), textFieldHeight());
    }
    if (child instanceof SessionProgressBar) {
      return Math.max(minHit(), progressHeight());
    }
    if (child instanceof SessionImage) {
      return ((SessionImage) child).heightPx();
    }
    if (child instanceof SessionCheckBox) {
      return Math.max(minHit(), checkBoxHeight((SessionCheckBox) child));
    }
    if (child instanceof SessionRadioGroup) {
      return measureRadioGroupHeight((SessionRadioGroup) child);
    }
    if (child instanceof SessionRadio) {
      return Math.max(minHit(), radioHeight((SessionRadio) child));
    }
    if (child instanceof SessionVBox) {
      return measureVBoxHeight((SessionVBox) child, maxW);
    }
    if (child instanceof SessionHBox) {
      SessionHBox row = (SessionHBox) child;
      return measureHBoxHeight(row) + 2f * padOf(row.padLogical, uiScale);
    }
    if (child instanceof SessionGrid) {
      return measureGridHeight((SessionGrid) child);
    }
    if (child instanceof SessionScroll) {
      SessionScroll scroll = (SessionScroll) child;
      if (scroll.requestedViewportHeight > 0f) {
        return Math.max(minHit(), scroll.requestedViewportHeight * uiScale);
      }
      return minHit();
    }
    if (child instanceof SessionSpacer) {
      return ((SessionSpacer) child).mainPx();
    }
    return minHit();
  }

  private void requireGridColumns(SessionGrid grid) {
    if (grid.columns == null || grid.columns.intValue() < 1) {
      throw new EngineException("Grid columns must be set to >= 1 before layout");
    }
  }

  private float measureGridWidth(SessionGrid grid) {
    requireGridColumns(grid);
    int cols = grid.columns.intValue();
    float pad = padOf(grid.padLogical, uiScale);
    float gap = gapOf(grid);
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

  private float measureGridHeight(SessionGrid grid) {
    requireGridColumns(grid);
    int cols = grid.columns.intValue();
    float pad = padOf(grid.padLogical, uiScale);
    float gap = gapOf(grid);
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

  private float[] computeGridColumnWidths(SessionGrid grid, int cols, int n) {
    float[] colW = new float[cols];
    if (grid.cellSizeLogical != null) {
      float cell = grid.cellSizeLogical * uiScale;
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

  private float[] computeGridRowHeights(
      SessionGrid grid, int cols, int n, int rows, float[] colW) {
    float[] rowH = new float[rows];
    if (grid.cellSizeLogical != null) {
      float cell = grid.cellSizeLogical * uiScale;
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

  private float layoutGrid(SessionGrid grid, float x, float y, float maxW) {
    requireGridColumns(grid);
    int cols = grid.columns.intValue();
    float pad = padOf(grid.padLogical, uiScale);
    float gap = gapOf(grid);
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
        placeGridChild(grid.children.get(i), cursorX, cursorY, colW[c], rowH[r]);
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
    recorder.onLayout(grid.id, grid.bounds.x, grid.bounds.y, grid.bounds.width, grid.bounds.height);
    return y + grid.bounds.height + gap;
  }

  private void placeGridChild(SessionRoot child, float x, float y, float cellW, float cellH) {
    if (child instanceof SessionVBox) {
      layoutVBox((SessionVBox) child, x, y, cellW);
      return;
    }
    if (child instanceof SessionHBox) {
      layoutHBox((SessionHBox) child, x, y, cellW);
      return;
    }
    if (child instanceof SessionGrid) {
      layoutGrid((SessionGrid) child, x, y, cellW);
      return;
    }
    if (child instanceof SessionScroll) {
      layoutScroll((SessionScroll) child, x, y, cellW, cellH);
      return;
    }
    if (child instanceof SessionRadioGroup) {
      layoutRadioGroup((SessionRadioGroup) child, x, y, cellW);
      return;
    }
    if (child instanceof SessionRadio) {
      throw new EngineException("Radio must be under a RadioGroup");
    }
    if (child instanceof SessionButton) {
      SessionButton btn = (SessionButton) child;
      btn.ellipsize = buttonWidth(btn) > cellW + 0.01f;
      btn.bounds = new UiBounds(x, y, cellW, cellH);
      recorder.onLayout(btn.id, btn.bounds.x, btn.bounds.y, btn.bounds.width, btn.bounds.height);
      return;
    }
    if (child instanceof SessionLabel) {
      SessionLabel lbl = (SessionLabel) child;
      lbl.ellipsize = !lbl.wrap && labelWidth(lbl) > cellW + 0.01f;
      lbl.bounds = new UiBounds(x, y, cellW, cellH);
      recorder.onLayout(lbl.id, lbl.bounds.x, lbl.bounds.y, lbl.bounds.width, lbl.bounds.height);
      return;
    }
    if (child instanceof SessionToggle) {
      SessionToggle toggle = (SessionToggle) child;
      toggle.bounds = new UiBounds(x, y, cellW, cellH);
      recorder.onLayout(
          toggle.id, toggle.bounds.x, toggle.bounds.y, toggle.bounds.width, toggle.bounds.height);
      return;
    }
    if (child instanceof SessionSlider) {
      SessionSlider slider = (SessionSlider) child;
      slider.validateRange();
      slider.bounds = new UiBounds(x, y, cellW, cellH);
      recorder.onLayout(
          slider.id, slider.bounds.x, slider.bounds.y, slider.bounds.width, slider.bounds.height);
      return;
    }
    if (child instanceof SessionTextField) {
      SessionTextField field = (SessionTextField) child;
      field.bounds = new UiBounds(x, y, cellW, cellH);
      recorder.onLayout(
          field.id, field.bounds.x, field.bounds.y, field.bounds.width, field.bounds.height);
      return;
    }
    if (child instanceof SessionProgressBar) {
      SessionProgressBar progress = (SessionProgressBar) child;
      progress.validateRange();
      progress.bounds = new UiBounds(x, y, cellW, cellH);
      recorder.onLayout(
          progress.id,
          progress.bounds.x,
          progress.bounds.y,
          progress.bounds.width,
          progress.bounds.height);
      return;
    }
    if (child instanceof SessionImage) {
      placeImage((SessionImage) child, x, y);
      return;
    }
    if (child instanceof SessionCheckBox) {
      SessionCheckBox checkBox = (SessionCheckBox) child;
      checkBox.bounds = new UiBounds(x, y, cellW, cellH);
      recorder.onLayout(
          checkBox.id,
          checkBox.bounds.x,
          checkBox.bounds.y,
          checkBox.bounds.width,
          checkBox.bounds.height);
      return;
    }
    if (child instanceof SessionSpacer) {
      SessionSpacer spacer = (SessionSpacer) child;
      spacer.bounds = new UiBounds(x, y, cellW, cellH);
      recorder.onLayout(
          spacer.id, spacer.bounds.x, spacer.bounds.y, spacer.bounds.width, spacer.bounds.height);
    }
  }

  private float measureHBoxWidth(SessionHBox box) {
    float gap = gapOf(box);
    float w = 0f;
    for (int i = 0; i < box.children.size(); i++) {
      if (i > 0) {
        w += gap;
      }
      w += naturalMainWidth(box.children.get(i));
    }
    return w + 2f * padOf(box.padLogical, uiScale);
  }

  private float measureVBoxWidth(SessionVBox box) {
    float w = 0f;
    for (SessionRoot child : box.children) {
      if (child instanceof SessionSpacer) {
        continue;
      }
      w = Math.max(w, naturalMainWidth(child));
    }
    return Math.max(minHit(), w + 2f * padOf(box.padLogical, uiScale));
  }

  private float crossAxisSize(float rowOrCol, float natural, Align align) {
    if (align == Align.STRETCH || align == null) {
      return Math.max(minHit(), rowOrCol);
    }
    return natural;
  }

  private static float crossAxisY(float rowY, float rowH, float childH, Align align) {
    if (align == Align.CENTER) {
      return rowY + Math.max(0f, (rowH - childH) * 0.5f);
    }
    if (align == Align.END) {
      return rowY + Math.max(0f, rowH - childH);
    }
    return rowY;
  }

  private static float crossAxisX(float colX, float colW, float childW, Align align) {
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

  private float placeSpacer(SessionSpacer spacer, float x, float y, boolean vertical) {
    float main = spacer.mainPx();
    float w = vertical ? 0f : main;
    float h = vertical ? main : 0f;
    spacer.bounds = new UiBounds(x, y, w, h);
    recorder.onLayout(
        spacer.id, spacer.bounds.x, spacer.bounds.y, spacer.bounds.width, spacer.bounds.height);
    return y + h;
  }

  private float layoutButton(SessionButton button, float x, float y) {
    float bw = buttonWidth(button);
    float bh = buttonHeight(button);
    button.ellipsize = false;
    button.bounds = new UiBounds(x, y, bw, bh);
    recorder.onLayout(
        button.id, button.bounds.x, button.bounds.y, button.bounds.width, button.bounds.height);
    return y + bh;
  }

  private float layoutLabel(SessionLabel label, float x, float y) {
    float lw = labelWidth(label);
    float lh = labelHeight(label);
    label.ellipsize = false;
    label.bounds = new UiBounds(x, y, lw, lh);
    recorder.onLayout(
        label.id, label.bounds.x, label.bounds.y, label.bounds.width, label.bounds.height);
    return y + lh;
  }

  private float layoutToggle(SessionToggle toggle, float x, float y) {
    float tw = toggleWidth();
    float th = toggleHeight();
    toggle.bounds = new UiBounds(x, y, tw, th);
    recorder.onLayout(
        toggle.id, toggle.bounds.x, toggle.bounds.y, toggle.bounds.width, toggle.bounds.height);
    return y + th;
  }

  private float layoutSlider(SessionSlider slider, float x, float y) {
    slider.validateRange();
    float sw = sliderWidth();
    float sh = sliderHeight();
    slider.bounds = new UiBounds(x, y, sw, sh);
    recorder.onLayout(
        slider.id, slider.bounds.x, slider.bounds.y, slider.bounds.width, slider.bounds.height);
    return y + sh;
  }

  private float layoutTextField(SessionTextField field, float x, float y) {
    float fw = textFieldWidth();
    float fh = textFieldHeight();
    field.bounds = new UiBounds(x, y, fw, fh);
    recorder.onLayout(
        field.id, field.bounds.x, field.bounds.y, field.bounds.width, field.bounds.height);
    return y + fh;
  }

  private float layoutProgress(SessionProgressBar progress, float x, float y) {
    progress.validateRange();
    float pw = progressWidth();
    float ph = progressHeight();
    progress.bounds = new UiBounds(x, y, pw, ph);
    recorder.onLayout(
        progress.id,
        progress.bounds.x,
        progress.bounds.y,
        progress.bounds.width,
        progress.bounds.height);
    return y + ph;
  }

  private float layoutCheckBox(SessionCheckBox checkBox, float x, float y) {
    float cw = checkBoxWidth(checkBox);
    float ch = checkBoxHeight(checkBox);
    checkBox.bounds = new UiBounds(x, y, cw, ch);
    recorder.onLayout(
        checkBox.id,
        checkBox.bounds.x,
        checkBox.bounds.y,
        checkBox.bounds.width,
        checkBox.bounds.height);
    return y + ch;
  }

  private static final float FOCUS_RING_PAD = 2f;

  private float layoutScroll(
      SessionScroll scroll, float x, float y, float maxW, float remainingHeight) {
    if (scroll.axis == Scroll.Axis.HORIZONTAL) {
      return layoutScrollHorizontal(scroll, x, y, maxW, remainingHeight);
    }
    float viewportH = scroll.requestedViewportHeight;
    if (viewportH <= 0f) {
      viewportH = Math.max(minHit(), remainingHeight);
    }
    viewportH = Math.max(minHit(), viewportH);
    scroll.bounds = new UiBounds(x, y, Math.max(minHit(), maxW), viewportH);
    recorder.onLayout(
        scroll.id, scroll.bounds.x, scroll.bounds.y, scroll.bounds.width, scroll.bounds.height);

    SessionRoot child = scroll.child;
    if (child != null) {
      layoutScrollChild(scroll, x, y, maxW, viewportH, 0f);
      scroll.contentHeight = measureContentHeight(child, maxW);
      clampScrollMainOffset(scroll);
      layoutScrollChild(scroll, x, y, maxW, viewportH, scroll.mainOffset);
    } else {
      scroll.contentHeight = 0f;
      scroll.mainOffset = 0f;
    }
    return y + viewportH + CHILD_GAP * uiScale;
  }

  private float layoutScrollHorizontal(
      SessionScroll scroll, float x, float y, float maxW, float remainingHeight) {
    float viewportW = scroll.requestedViewportWidth;
    if (viewportW <= 0f) {
      viewportW = Math.max(minHit(), maxW);
    }
    viewportW = Math.max(minHit(), viewportW);
    float viewportH = Math.max(minHit(), remainingHeight);
    scroll.bounds = new UiBounds(x, y, viewportW, viewportH);
    recorder.onLayout(
        scroll.id, scroll.bounds.x, scroll.bounds.y, scroll.bounds.width, scroll.bounds.height);

    SessionRoot child = scroll.child;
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
    return y + viewportH + CHILD_GAP * uiScale;
  }

  private void clampScrollMainOffset(SessionScroll scroll) {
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

  private void layoutScrollChild(
      SessionScroll scroll, float x, float y, float maxW, float viewportH, float offset) {
    if (scroll.axis == Scroll.Axis.HORIZONTAL) {
      layoutScrollChildHorizontal(scroll, x, y, maxW, viewportH, offset);
      return;
    }
    SessionRoot child = scroll.child;
    if (child == null) {
      return;
    }
    float contentTop = y - offset;
    if (child instanceof SessionVBox) {
      layoutVBox((SessionVBox) child, x, contentTop, maxW);
    } else if (child instanceof SessionHBox) {
      layoutHBox((SessionHBox) child, x, contentTop, maxW);
    } else if (child instanceof SessionGrid) {
      layoutGrid((SessionGrid) child, x, contentTop, maxW);
    } else if (child instanceof SessionButton) {
      layoutButton((SessionButton) child, x, contentTop);
    } else if (child instanceof SessionLabel) {
      layoutLabel((SessionLabel) child, x, contentTop);
    } else if (child instanceof SessionToggle) {
      layoutToggle((SessionToggle) child, x, contentTop);
    } else if (child instanceof SessionSlider) {
      layoutSlider((SessionSlider) child, x, contentTop);
    } else if (child instanceof SessionTextField) {
      layoutTextField((SessionTextField) child, x, contentTop);
    } else if (child instanceof SessionProgressBar) {
      layoutProgress((SessionProgressBar) child, x, contentTop);
    } else if (child instanceof SessionImage) {
      placeImage((SessionImage) child, x, contentTop);
    } else if (child instanceof SessionCheckBox) {
      layoutCheckBox((SessionCheckBox) child, x, contentTop);
    } else if (child instanceof SessionRadioGroup) {
      layoutRadioGroup((SessionRadioGroup) child, x, contentTop, maxW);
    } else if (child instanceof SessionRadio) {
      throw new EngineException("Radio must be under a RadioGroup");
    } else if (child instanceof SessionScroll) {
      layoutScroll((SessionScroll) child, x, contentTop, maxW, viewportH);
    } else if (child instanceof SessionSpacer) {
      placeSpacer((SessionSpacer) child, x, contentTop, true);
    }
  }

  private void layoutScrollChildHorizontal(
      SessionScroll scroll, float x, float y, float maxW, float viewportH, float offset) {
    SessionRoot child = scroll.child;
    if (child == null) {
      return;
    }
    float contentLeft = x - offset;
    if (child instanceof SessionHBox) {
      layoutHBox((SessionHBox) child, contentLeft, y, maxW);
    } else if (child instanceof SessionVBox) {
      layoutVBox((SessionVBox) child, contentLeft, y, maxW);
    } else if (child instanceof SessionGrid) {
      layoutGrid((SessionGrid) child, contentLeft, y, maxW);
    } else if (child instanceof SessionButton) {
      layoutButton((SessionButton) child, contentLeft, y);
    } else if (child instanceof SessionLabel) {
      layoutLabel((SessionLabel) child, contentLeft, y);
    } else if (child instanceof SessionToggle) {
      layoutToggle((SessionToggle) child, contentLeft, y);
    } else if (child instanceof SessionSlider) {
      layoutSlider((SessionSlider) child, contentLeft, y);
    } else if (child instanceof SessionTextField) {
      layoutTextField((SessionTextField) child, contentLeft, y);
    } else if (child instanceof SessionProgressBar) {
      layoutProgress((SessionProgressBar) child, contentLeft, y);
    } else if (child instanceof SessionImage) {
      placeImage((SessionImage) child, contentLeft, y);
    } else if (child instanceof SessionCheckBox) {
      layoutCheckBox((SessionCheckBox) child, contentLeft, y);
    } else if (child instanceof SessionRadioGroup) {
      layoutRadioGroup((SessionRadioGroup) child, contentLeft, y, maxW);
    } else if (child instanceof SessionRadio) {
      throw new EngineException("Radio must be under a RadioGroup");
    } else if (child instanceof SessionScroll) {
      layoutScroll((SessionScroll) child, contentLeft, y, maxW, viewportH);
    } else if (child instanceof SessionSpacer) {
      placeSpacer((SessionSpacer) child, contentLeft, y, false);
    }
  }

  private float measureContentHeight(SessionRoot node, float maxW) {
    if (node instanceof SessionButton) {
      return buttonHeight((SessionButton) node);
    }
    if (node instanceof SessionLabel) {
      return labelHeight((SessionLabel) node);
    }
    if (node instanceof SessionToggle) {
      return toggleHeight();
    }
    if (node instanceof SessionSlider) {
      return sliderHeight();
    }
    if (node instanceof SessionProgressBar) {
      return progressHeight();
    }
    if (node instanceof SessionImage) {
      return ((SessionImage) node).heightPx();
    }
    if (node instanceof SessionCheckBox) {
      return checkBoxHeight((SessionCheckBox) node);
    }
    if (node instanceof SessionRadioGroup) {
      return measureRadioGroupHeight((SessionRadioGroup) node);
    }
    if (node instanceof SessionRadio) {
      return radioHeight((SessionRadio) node);
    }
    if (node instanceof SessionVBox) {
      return measureVBoxHeight((SessionVBox) node, maxW);
    }
    if (node instanceof SessionHBox) {
      return measureHBoxHeight((SessionHBox) node);
    }
    if (node instanceof SessionGrid) {
      return measureGridHeight((SessionGrid) node);
    }
    if (node instanceof SessionScroll) {
      SessionScroll nested = (SessionScroll) node;
      return nested.bounds != null ? nested.bounds.height : minHit();
    }
    if (node instanceof SessionSpacer) {
      return ((SessionSpacer) node).mainPx();
    }
    return 0f;
  }

  private float measureContentWidth(SessionRoot node) {
    if (node.bounds != null) {
      return node.bounds.width;
    }
    if (node instanceof SessionHBox) {
      return measureHBoxWidth((SessionHBox) node);
    }
    if (node instanceof SessionVBox) {
      return measureVBoxWidth((SessionVBox) node);
    }
    if (node instanceof SessionGrid) {
      return measureGridWidth((SessionGrid) node);
    }
    if (node instanceof SessionButton) {
      return buttonWidth((SessionButton) node);
    }
    if (node instanceof SessionLabel) {
      return naturalMainWidth(node);
    }
    if (node instanceof SessionScroll) {
      SessionScroll nested = (SessionScroll) node;
      return nested.bounds != null ? nested.bounds.width : minHit();
    }
    return naturalMainWidth(node);
  }

  /** Clamp and re-apply content positions after an offset change without full session layout. */
  void applyScrollOffset(SessionScroll scroll) {
    if (scroll.bounds == null) {
      return;
    }
    clampScrollMainOffset(scroll);
    SessionRoot child = scroll.child;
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
    if (child instanceof SessionVBox) {
      layoutVBox((SessionVBox) child, scroll.bounds.x, contentTop, maxW);
    } else if (child instanceof SessionHBox) {
      layoutHBox((SessionHBox) child, scroll.bounds.x, contentTop, maxW);
    } else if (child instanceof SessionGrid) {
      layoutGrid((SessionGrid) child, scroll.bounds.x, contentTop, maxW);
    } else if (child instanceof SessionButton) {
      layoutButton((SessionButton) child, scroll.bounds.x, contentTop);
    } else if (child instanceof SessionLabel) {
      layoutLabel((SessionLabel) child, scroll.bounds.x, contentTop);
    } else if (child instanceof SessionToggle) {
      layoutToggle((SessionToggle) child, scroll.bounds.x, contentTop);
    } else if (child instanceof SessionSlider) {
      layoutSlider((SessionSlider) child, scroll.bounds.x, contentTop);
    } else if (child instanceof SessionTextField) {
      layoutTextField((SessionTextField) child, scroll.bounds.x, contentTop);
    } else if (child instanceof SessionProgressBar) {
      layoutProgress((SessionProgressBar) child, scroll.bounds.x, contentTop);
    } else if (child instanceof SessionImage) {
      placeImage((SessionImage) child, scroll.bounds.x, contentTop);
    } else if (child instanceof SessionCheckBox) {
      layoutCheckBox((SessionCheckBox) child, scroll.bounds.x, contentTop);
    } else if (child instanceof SessionRadioGroup) {
      layoutRadioGroup((SessionRadioGroup) child, scroll.bounds.x, contentTop, maxW);
    } else if (child instanceof SessionRadio) {
      throw new EngineException("Radio must be under a RadioGroup");
    } else if (child instanceof SessionScroll) {
      layoutScroll((SessionScroll) child, scroll.bounds.x, contentTop, maxW, scroll.bounds.height);
    } else if (child instanceof SessionSpacer) {
      placeSpacer((SessionSpacer) child, scroll.bounds.x, contentTop, true);
    }
  }

  void followFocusIntoView(Focusable focused) {
    if (focused == null) {
      return;
    }
    SessionRoot node = asSessionRoot(focused);
    if (node == null || node.bounds == null) {
      return;
    }
    SessionScroll scroll = findAncestorScroll(node);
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

  private SessionRoot asSessionRoot(Focusable focusable) {
    if (focusable instanceof SessionRoot) {
      return (SessionRoot) focusable;
    }
    return null;
  }

  private SessionScroll findAncestorScroll(SessionRoot node) {
    SessionRoot cursor = parentOfRoot(node);
    while (cursor != null) {
      if (cursor instanceof SessionScroll) {
        return (SessionScroll) cursor;
      }
      cursor = parentOfRoot(cursor);
    }
    return null;
  }

  private SessionRoot parentOfRoot(SessionRoot node) {
    if (node instanceof SessionButton) {
      return ((SessionButton) node).parentContainer;
    }
    if (node instanceof SessionLabel) {
      return ((SessionLabel) node).parentContainer;
    }
    if (node instanceof SessionToggle) {
      return ((SessionToggle) node).parentContainer;
    }
    if (node instanceof SessionSlider) {
      return ((SessionSlider) node).parentContainer;
    }
    if (node instanceof SessionTextField) {
      return ((SessionTextField) node).parentContainer;
    }
    if (node instanceof SessionProgressBar) {
      return ((SessionProgressBar) node).parentContainer;
    }
    if (node instanceof SessionImage) {
      return ((SessionImage) node).parentContainer;
    }
    if (node instanceof SessionCheckBox) {
      return ((SessionCheckBox) node).parentContainer;
    }
    if (node instanceof SessionRadio) {
      return ((SessionRadio) node).parentContainer;
    }
    if (node instanceof SessionRadioGroup) {
      return ((SessionRadioGroup) node).parentContainer;
    }
    if (node instanceof SessionVBox) {
      return ((SessionVBox) node).parentContainer;
    }
    if (node instanceof SessionHBox) {
      return ((SessionHBox) node).parentContainer;
    }
    if (node instanceof SessionGrid) {
      return ((SessionGrid) node).parentContainer;
    }
    if (node instanceof SessionScroll) {
      return ((SessionScroll) node).parentContainer;
    }
    if (node instanceof SessionSpacer) {
      return ((SessionSpacer) node).parentContainer;
    }
    return null;
  }

  UiHit hit(float x, float y) {
    HitTarget target = resolveTargetAt(x, y);
    if (target == null) {
      recorder.onHit(null, false);
      return UiHit.none();
    }
    boolean activated = target.activatable && target.enabled && !suppressActivate;
    if (target.focusable != null) {
      focusScope.focusLeaf(target.focusable);
    }
    if (activated && target.toggle != null) {
      target.toggle.flip(recorder);
    } else if (activated && target.checkBox != null) {
      target.checkBox.flip(recorder);
    } else if (activated && target.radio != null) {
      target.radio.select(recorder);
    } else if (activated && target.slider != null) {
      target.slider.seekFromX(x, recorder);
    }
    recorder.onHit(target.id, activated);
    return new UiHit(target.id, activated);
  }

  /**
   * Spatial id under {@code (x, y)} without activating: no toggle flip, slider seek, or activate
   * record. Focuses focusables under the point so press feedback matches {@link #hit}. Used by
   * {@link UiPointers} to latch / compare same-target release clicks (HLD Q1 probe).
   */
  String probeId(float x, float y) {
    HitTarget target = resolveTargetAt(x, y);
    if (target == null) {
      return null;
    }
    if (target.focusable != null) {
      focusScope.focusLeaf(target.focusable);
    }
    return target.id;
  }

  /** Topmost clip/bounds hit under {@code (x, y)}, or null. Shared by {@link #hit} / {@link #probeId}. */
  private HitTarget resolveTargetAt(float x, float y) {
    if (!laidOut) {
      layout();
    }
    List<HitTarget> targets = collectHitTargets();
    for (int i = targets.size() - 1; i >= 0; i--) {
      HitTarget target = targets.get(i);
      UiBounds hitBounds = target.bounds.expandToMinSize(minHit());
      if (target.clip != null) {
        if (!target.clip.contains(x, y) || !hitBounds.contains(x, y)) {
          continue;
        }
      } else if (!hitBounds.contains(x, y)) {
        continue;
      }
      return target;
    }
    return null;
  }

  /**
   * Thin pointer-drag path for focused/under-finger {@link Slider}. Clamps value in-range only.
   * Returns true when a Slider consumed the drag.
   */
  boolean handlePointer(float x, float y, boolean touched) {
    if (!touched) {
      focusScope.clearPointerDrag();
      return false;
    }
    if (!laidOut) {
      layout();
    }
    SessionSlider dragging = focusScope.pointerDragSlider();
    if (dragging != null && dragging.enabled && dragging.bounds != null) {
      dragging.seekFromX(x, recorder);
      return true;
    }
    List<HitTarget> targets = collectHitTargets();
    for (int i = targets.size() - 1; i >= 0; i--) {
      HitTarget target = targets.get(i);
      if (target.slider == null || !target.enabled || target.bounds == null) {
        continue;
      }
      UiBounds hitBounds = target.bounds.expandToMinSize(minHit());
      if (hitBounds.contains(x, y)) {
        focusScope.focusLeaf(target.slider);
        focusScope.beginPointerDrag(target.slider);
        target.slider.seekFromX(x, recorder);
        return true;
      }
    }
    return false;
  }

  /** When true, the next hit path records the id but does not activate (pan-consumed gesture). */
  private boolean suppressActivate;

  private boolean pointerTracking;
  private boolean pointerPanning;
  private float pointerStartX;
  private float pointerStartY;
  private float pointerLastY;
  private float pointerLastX;
  private SessionScroll pointerScroll;
  private String pointerLatchedId;

  void setSuppressActivate(boolean suppress) {
    this.suppressActivate = suppress;
  }

  boolean suppressActivate() {
    return suppressActivate;
  }

  /**
   * Slider drag, Scroll pan, wheel, and same-target release activate for this session. Gesture
   * fields stay on the session so two kits do not share a drag.
   */
  UiHit pollPointers(Input input) {
    this.input = input;
    float x = input.getX();
    float y = input.getY();
    applyWheel(input, x, y);

    if (!input.isTouched()) {
      if (pointerTracking && input.justReleased()) {
        return finishPointerClick(x, y);
      }
      clearPointerGesture();
      return UiHit.none();
    }

    if (!pointerTracking) {
      pointerTracking = true;
      pointerPanning = false;
      pointerStartX = x;
      pointerStartY = y;
      pointerLastY = y;
      pointerLastX = x;
      pointerScroll = findScrollAt(x, y);
      setSuppressActivate(false);
      pointerLatchedId = probeId(x, y);
      if (pointerScroll == null) {
        handlePointer(x, y, true);
      }
      return UiHit.none();
    }

    float dx = x - pointerStartX;
    float dy = y - pointerStartY;
    if (!pointerPanning
        && pointerScroll != null
        && (Math.abs(dx) >= UiPointers.PAN_THRESHOLD * uiScale
            || Math.abs(dy) >= UiPointers.PAN_THRESHOLD * uiScale)) {
      pointerPanning = true;
      setSuppressActivate(true);
    }
    if (pointerPanning && pointerScroll != null) {
      if (pointerScroll.axis == Scroll.Axis.HORIZONTAL) {
        float deltaX = x - pointerLastX;
        // Drag finger right → content follows → offset decreases (reveal left content).
        pointerScroll.mainOffset -= deltaX;
        applyScrollOffset(pointerScroll);
        pointerLastX = x;
      } else {
        float deltaY = y - pointerLastY;
        // Drag finger down → content follows → offset decreases (reveal upper content).
        pointerScroll.mainOffset -= deltaY;
        applyScrollOffset(pointerScroll);
        pointerLastY = y;
      }
      setSuppressActivate(true);
      return UiHit.none();
    }
    pointerLastY = y;
    pointerLastX = x;
    handlePointer(x, y, true);
    return UiHit.none();
  }

  private UiHit finishPointerClick(float x, float y) {
    boolean wasPan = pointerPanning;
    String downId = pointerLatchedId;
    resetPointerGesture();

    if (wasPan || downId == null) {
      return UiHit.none();
    }
    String upId = probeId(x, y);
    if (!downId.equals(upId)) {
      return UiHit.none();
    }
    return hit(x, y);
  }

  private void clearPointerGesture() {
    resetPointerGesture();
  }

  private void resetPointerGesture() {
    pointerTracking = false;
    pointerPanning = false;
    pointerScroll = null;
    pointerLatchedId = null;
    pointerStartX = 0f;
    pointerStartY = 0f;
    pointerLastY = 0f;
    pointerLastX = 0f;
    setSuppressActivate(false);
    handlePointer(0f, 0f, false);
  }

  private void applyWheel(Input input, float x, float y) {
    SessionScroll scroll = findScrollAt(x, y);
    if (scroll == null) {
      return;
    }
    if (scroll.axis == Scroll.Axis.HORIZONTAL) {
      float scrollX = input.getScrollX();
      if (scrollX == 0f) {
        return;
      }
      scroll.mainOffset += scrollX * UiPointers.WHEEL_STEP * uiScale;
      applyScrollOffset(scroll);
      return;
    }
    float scrollY = input.getScrollY();
    if (scrollY == 0f) {
      return;
    }
    scroll.mainOffset += scrollY * UiPointers.WHEEL_STEP * uiScale;
    applyScrollOffset(scroll);
  }

  /** Innermost Scroll whose viewport contains the point, if any. */
  private SessionScroll findScrollAt(float x, float y) {
    SessionScroll found = null;
    for (SessionScroll scroll : scrolls()) {
      if (scroll.bounds != null && scroll.bounds.contains(x, y)) {
        found = scroll;
      }
    }
    return found;
  }

  List<SessionScroll> scrolls() {
    List<SessionScroll> out = new ArrayList<SessionScroll>();
    collectScrolls(roots, out);
    return out;
  }

  private void collectScrolls(List<SessionRoot> nodes, List<SessionScroll> out) {
    for (SessionRoot root : nodes) {
      if (root instanceof SessionScroll) {
        out.add((SessionScroll) root);
        SessionRoot child = ((SessionScroll) root).child;
        if (child != null) {
          collectScrolls(java.util.Collections.singletonList(child), out);
        }
      } else if (root instanceof SessionVBox) {
        collectScrolls(((SessionVBox) root).children, out);
      } else if (root instanceof SessionHBox) {
        collectScrolls(((SessionHBox) root).children, out);
      } else if (root instanceof SessionGrid) {
        collectScrolls(((SessionGrid) root).children, out);
      } else if (root instanceof SessionRadioGroup) {
        // RadioGroup holds only radios; no nested scrolls.
      }
    }
  }

  void draw(Draw2D draw2d, Font font) {
    if (!laidOut) {
      layout();
    }
    Objects.requireNonNull(draw2d, "draw2d");
    Objects.requireNonNull(font, "font");
    draw2d.setOrtho2D(0f, 0f, viewportWidth, viewportHeight);
    float flip = viewportHeight;

    for (SessionRoot root : roots) {
      drawNode(draw2d, font, root, flip);
    }
    for (SessionRoot root : roots) {
      if (root instanceof SessionModal) {
        drawModal(draw2d, font, (SessionModal) root, flip);
      }
    }
  }

  private void drawNode(Draw2D draw2d, Font font, SessionRoot root, float flipH) {
    if (root instanceof SessionModal) {
      return;
    }
    if (root instanceof SessionPanel) {
      drawPanel(draw2d, font, (SessionPanel) root, flipH);
    } else if (root instanceof SessionVBox) {
      for (SessionRoot child : ((SessionVBox) root).children) {
        drawNode(draw2d, font, child, flipH);
      }
    } else if (root instanceof SessionHBox) {
      for (SessionRoot child : ((SessionHBox) root).children) {
        drawNode(draw2d, font, child, flipH);
      }
    } else if (root instanceof SessionGrid) {
      for (SessionRoot child : ((SessionGrid) root).children) {
        drawNode(draw2d, font, child, flipH);
      }
    } else if (root instanceof SessionButton) {
      drawButton(draw2d, font, (SessionButton) root, flipH, isFocused(root.id));
    } else if (root instanceof SessionLabel) {
      drawLabel(draw2d, font, (SessionLabel) root, flipH);
    } else if (root instanceof SessionToggle) {
      drawToggle(draw2d, (SessionToggle) root, flipH, isFocused(root.id));
    } else if (root instanceof SessionSlider) {
      drawSlider(draw2d, (SessionSlider) root, flipH, isFocused(root.id));
    } else if (root instanceof SessionTextField) {
      drawTextField(draw2d, font, (SessionTextField) root, flipH, isFocused(root.id));
    } else if (root instanceof SessionProgressBar) {
      drawProgress(draw2d, (SessionProgressBar) root, flipH);
    } else if (root instanceof SessionImage) {
      drawImage(draw2d, (SessionImage) root, flipH);
    } else if (root instanceof SessionCheckBox) {
      drawCheckBox(draw2d, font, (SessionCheckBox) root, flipH, isFocused(root.id));
    } else if (root instanceof SessionRadioGroup) {
      for (SessionRadio child : ((SessionRadioGroup) root).radios) {
        drawRadio(draw2d, font, child, flipH, isFocused(child.id));
      }
    } else if (root instanceof SessionRadio) {
      drawRadio(draw2d, font, (SessionRadio) root, flipH, isFocused(root.id));
    } else if (root instanceof SessionScroll) {
      drawScroll(draw2d, font, (SessionScroll) root, flipH);
    }
  }

  private void drawScroll(Draw2D draw2d, Font font, SessionScroll scroll, float flipH) {
    if (scroll.bounds == null) {
      return;
    }
    recorder.onDraw(UiLeafType.SCROLL, scroll.id);
    float x = scroll.bounds.x;
    float y = toDrawY(scroll.bounds, flipH);
    float w = scroll.bounds.width;
    float h = scroll.bounds.height;
    draw2d.setColor(theme.scrollTrackR, theme.scrollTrackG, theme.scrollTrackB, theme.scrollTrackA);
    UiGlyphs.beginFilled(draw2d);
    UiGlyphs.roundedPanel(draw2d, x, y, w, h, 4f);
    draw2d.end();
    draw2d.pushScissor(x, y, w, h);
    if (scroll.child != null) {
      drawNode(draw2d, font, scroll.child, flipH);
    }
    draw2d.popScissor();
  }

  private boolean isFocused(String id) {
    return id.equals(focusScope.focusedId());
  }

  private void drawModal(Draw2D draw2d, Font font, SessionModal modal, float flipH) {
    if (modal.bounds == null) {
      return;
    }
    recorder.onDraw(UiLeafType.MODAL, modal.id);
    float x = modal.bounds.x;
    float y = toDrawY(modal.bounds, flipH);
    draw2d.setColor(theme.panelR, theme.panelG, theme.panelB, theme.panelA);
    UiGlyphs.beginFilled(draw2d);
    UiGlyphs.roundedPanel(draw2d, x, y, modal.bounds.width, modal.bounds.height, 8f);
    draw2d.end();
    if (modal.dismiss != null && modal.dismiss.bounds != null) {
      drawButton(draw2d, font, modal.dismiss, flipH, isFocused(modal.dismiss.id));
    }
  }

  private void drawPanel(Draw2D draw2d, Font font, SessionPanel panel, float flipH) {
    if (panel.bounds == null) {
      return;
    }
    float x = panel.bounds.x;
    float y = toDrawY(panel.bounds, flipH);
    if (theme.hasPanelNine()) {
      // Resolve/paint before DRAW_PANEL so a missing skin fails closed with no successful draw.
      draw2d.setColor(1f, 1f, 1f, 1f);
      draw2d.nineSlice(
          theme.panelNinePath,
          x,
          y,
          panel.bounds.width,
          panel.bounds.height,
          theme.panelNineLeft,
          theme.panelNineRight,
          theme.panelNineTop,
          theme.panelNineBottom);
      recorder.onDraw(UiLeafType.PANEL, panel.id);
    } else {
      recorder.onDraw(UiLeafType.PANEL, panel.id);
      draw2d.setColor(theme.panelR, theme.panelG, theme.panelB, theme.panelA * 0.6f);
      UiGlyphs.beginFilled(draw2d);
      UiGlyphs.roundedPanel(draw2d, x, y, panel.bounds.width, panel.bounds.height, 6f);
      draw2d.end();
    }
    for (SessionLabel child : panel.labels) {
      drawLabel(draw2d, font, child, flipH);
    }
  }

  private void drawButton(
      Draw2D draw2d, Font font, SessionButton button, float flipH, boolean focused) {
    if (button.bounds == null) {
      return;
    }
    recorder.onDraw(UiLeafType.BUTTON, button.id);
    float x = button.bounds.x;
    float y = toDrawY(button.bounds, flipH);
    float alpha = button.enabled ? theme.buttonA : theme.buttonA * 0.4f;
    draw2d.setColor(theme.buttonR, theme.buttonG, theme.buttonB, alpha);
    UiGlyphs.beginFilled(draw2d);
    UiGlyphs.roundedPanel(draw2d, x, y, button.bounds.width, button.bounds.height, 6f);
    draw2d.end();
    if (focused) {
      draw2d.setColor(theme.focusR, theme.focusG, theme.focusB, theme.focusA);
      UiGlyphs.beginLine(draw2d);
      float pad = 2f;
      draw2d.rect(
          x - pad,
          y - pad,
          button.bounds.width + 2f * pad,
          button.bounds.height + 2f * pad);
      draw2d.end();
    }
    float tx = x + BUTTON_PAD * 0.5f;
    float ty = y + button.bounds.height * 0.35f;
    float sizePx = textSizePx(button.role);
    if (button.ellipsize) {
      float contentW = Math.max(0f, button.bounds.width - BUTTON_PAD * 2f * uiScale);
      font.drawString(button.labelText, tx, ty, sizePx, contentW);
    } else {
      font.drawString(button.labelText, tx, ty, sizePx);
    }
  }

  private void drawLabel(Draw2D draw2d, Font font, SessionLabel label, float flipH) {
    if (label.bounds == null) {
      return;
    }
    recorder.onDraw(UiLeafType.LABEL, label.id);
    float x = label.bounds.x;
    float y = toDrawY(label.bounds, flipH);
    float sizePx = textSizePx(label.role);
    if (label.wrap) {
      float contentW = Math.max(0f, label.bounds.width - BUTTON_PAD * uiScale);
      List<String> lines = wrapLines(label.text, label.role, contentW);
      String painted = joinLines(lines);
      float lineH = measure.lineHeight(label.role);
      float baseline = y + label.bounds.height - lineH;
      font.drawString(painted, x, baseline, sizePx);
      return;
    }
    float drawY = y + label.bounds.height * 0.2f;
    if (label.ellipsize) {
      float contentW = Math.max(0f, label.bounds.width - BUTTON_PAD * uiScale);
      font.drawString(label.text, x, drawY, sizePx, contentW);
    } else {
      font.drawString(label.text, x, drawY, sizePx);
    }
  }

  private void drawToggle(Draw2D draw2d, SessionToggle toggle, float flipH, boolean focused) {
    if (toggle.bounds == null) {
      return;
    }
    recorder.onDraw(UiLeafType.TOGGLE, toggle.id);
    float x = toggle.bounds.x;
    float y = toDrawY(toggle.bounds, flipH);
    float alpha = toggle.enabled ? 1f : 0.4f;
    if (toggle.checked) {
      draw2d.setColor(
          theme.toggleOnR, theme.toggleOnG, theme.toggleOnB, theme.toggleOnA * alpha);
    } else {
      draw2d.setColor(
          theme.toggleOffR, theme.toggleOffG, theme.toggleOffB, theme.toggleOffA * alpha);
    }
    UiGlyphs.beginFilled(draw2d);
    UiGlyphs.roundedPanel(draw2d, x, y, toggle.bounds.width, toggle.bounds.height, 12f);
    float knob = Math.min(toggle.bounds.height - 8f, toggle.bounds.width * 0.4f);
    float kx =
        toggle.checked
            ? x + toggle.bounds.width - knob - 4f
            : x + 4f;
    float ky = y + (toggle.bounds.height - knob) * 0.5f;
    draw2d.setColor(theme.sliderThumbR, theme.sliderThumbG, theme.sliderThumbB, alpha);
    UiGlyphs.roundedPanel(draw2d, kx, ky, knob, knob, knob * 0.5f);
    draw2d.end();
    if (focused) {
      draw2d.setColor(theme.focusR, theme.focusG, theme.focusB, theme.focusA);
      UiGlyphs.beginLine(draw2d);
      float pad = 2f;
      draw2d.rect(
          x - pad,
          y - pad,
          toggle.bounds.width + 2f * pad,
          toggle.bounds.height + 2f * pad);
      draw2d.end();
    }
  }

  private void drawTextField(
      Draw2D draw2d, Font font, SessionTextField field, float flipH, boolean focused) {
    if (field.bounds == null) {
      return;
    }
    recorder.onDraw(UiLeafType.TEXTFIELD, field.id);
    float x = field.bounds.x;
    float y = toDrawY(field.bounds, flipH);
    float alpha = field.enabled ? 1f : 0.4f;
    draw2d.setColor(
        theme.fieldFillR, theme.fieldFillG, theme.fieldFillB, theme.fieldFillA * alpha);
    UiGlyphs.beginFilled(draw2d);
    UiGlyphs.roundedPanel(draw2d, x, y, field.bounds.width, field.bounds.height, 6f);
    draw2d.end();
    float pad = BUTTON_PAD * 0.5f * uiScale;
    float tx = x + pad;
    float ty = y + field.bounds.height * 0.35f;
    float sizePx = textSizePx(TextStyle.Role.BODY);
    boolean empty = field.text == null || field.text.isEmpty();
    String painted = empty ? field.placeholder : field.text;
    if (painted != null && !painted.isEmpty()) {
      if (empty) {
        draw2d.setColor(
            theme.fieldPlaceholderR,
            theme.fieldPlaceholderG,
            theme.fieldPlaceholderB,
            theme.fieldPlaceholderA * alpha);
      }
      float contentW = Math.max(0f, field.bounds.width - pad * 2f);
      font.drawString(painted, tx, ty, sizePx, contentW);
    }
    if (focused && field.enabled && caretBlinkVisible()) {
      String before = field.text.substring(0, Math.min(field.caret, field.text.length()));
      float caretX = tx + measure.advance(before, TextStyle.Role.BODY);
      float caretH = Math.max(12f, field.bounds.height * 0.6f);
      float caretY = y + (field.bounds.height - caretH) * 0.5f;
      draw2d.setColor(
          theme.fieldCaretR, theme.fieldCaretG, theme.fieldCaretB, theme.fieldCaretA * alpha);
      UiGlyphs.beginFilled(draw2d);
      UiGlyphs.roundedPanel(draw2d, caretX, caretY, Math.max(2f, 2f * uiScale), caretH, 1f);
      draw2d.end();
    }
    if (focused) {
      draw2d.setColor(theme.focusR, theme.focusG, theme.focusB, theme.focusA);
      UiGlyphs.beginLine(draw2d);
      float focusPad = 2f;
      draw2d.rect(
          x - focusPad,
          y - focusPad,
          field.bounds.width + 2f * focusPad,
          field.bounds.height + 2f * focusPad);
      draw2d.end();
    }
  }

  /** Caret blink from draw-time clock (no {@code UiKit.tick}). */
  private boolean caretBlinkVisible() {
    double seconds;
    if (clock != null) {
      seconds = clock.total();
    } else {
      seconds = System.currentTimeMillis() / 1000.0;
    }
    return ((long) (seconds * 2.0) & 1L) == 0L;
  }

  private void drawSlider(Draw2D draw2d, SessionSlider slider, float flipH, boolean focused) {
    if (slider.bounds == null) {
      return;
    }
    recorder.onDraw(UiLeafType.SLIDER, slider.id);
    float x = slider.bounds.x;
    float y = toDrawY(slider.bounds, flipH);
    float alpha = slider.enabled ? 1f : 0.4f;
    float trackH = Math.max(6f, slider.bounds.height * 0.2f);
    float trackY = y + (slider.bounds.height - trackH) * 0.5f;
    draw2d.setColor(
        theme.sliderTrackR, theme.sliderTrackG, theme.sliderTrackB, theme.sliderTrackA * alpha);
    UiGlyphs.beginFilled(draw2d);
    UiGlyphs.roundedPanel(draw2d, x, trackY, slider.bounds.width, trackH, 3f);
    float t = slider.normalized();
    float fillW = Math.max(0f, slider.bounds.width * t);
    draw2d.setColor(
        theme.sliderFillR, theme.sliderFillG, theme.sliderFillB, theme.sliderFillA * alpha);
    UiGlyphs.roundedPanel(draw2d, x, trackY, fillW, trackH, 3f);
    float thumb = Math.min(slider.bounds.height * 0.7f, 24f * uiScale);
    float tx = x + fillW - thumb * 0.5f;
    float ty = y + (slider.bounds.height - thumb) * 0.5f;
    draw2d.setColor(
        theme.sliderThumbR, theme.sliderThumbG, theme.sliderThumbB, theme.sliderThumbA * alpha);
    UiGlyphs.roundedPanel(draw2d, tx, ty, thumb, thumb, thumb * 0.5f);
    draw2d.end();
    if (focused) {
      draw2d.setColor(theme.focusR, theme.focusG, theme.focusB, theme.focusA);
      UiGlyphs.beginLine(draw2d);
      float pad = 2f;
      draw2d.rect(
          x - pad,
          y - pad,
          slider.bounds.width + 2f * pad,
          slider.bounds.height + 2f * pad);
      draw2d.end();
    }
  }

  private void placeImage(SessionImage image, float x, float y) {
    float w = image.widthPx();
    float h = image.heightPx();
    image.bounds = new UiBounds(x, y, w, h);
    recorder.onLayout(
        image.id, image.bounds.x, image.bounds.y, image.bounds.width, image.bounds.height);
  }

  private void drawImage(Draw2D draw2d, SessionImage image, float flipH) {
    image.requireSize();
    image.resolvePath();
    if (image.bounds == null) {
      return;
    }
    float x = image.bounds.x;
    float y = toDrawY(image.bounds, flipH);
    draw2d.setColor(1f, 1f, 1f, 1f);
    draw2d.texturedRect(image.path, x, y, image.bounds.width, image.bounds.height);
    recorder.onDraw(UiLeafType.IMAGE, image.id);
  }

  private void drawProgress(Draw2D draw2d, SessionProgressBar progress, float flipH) {
    if (progress.bounds == null) {
      return;
    }
    recorder.onDraw(UiLeafType.PROGRESS, progress.id);
    float x = progress.bounds.x;
    float y = toDrawY(progress.bounds, flipH);
    float trackH = Math.max(8f, progress.bounds.height * 0.35f);
    float trackY = y + (progress.bounds.height - trackH) * 0.5f;
    draw2d.setColor(
        theme.progressTrackR,
        theme.progressTrackG,
        theme.progressTrackB,
        theme.progressTrackA);
    UiGlyphs.beginFilled(draw2d);
    UiGlyphs.roundedPanel(draw2d, x, trackY, progress.bounds.width, trackH, 4f);
    float t = progress.normalized();
    float fillW = Math.max(0f, progress.bounds.width * t);
    draw2d.setColor(
        theme.progressFillR, theme.progressFillG, theme.progressFillB, theme.progressFillA);
    UiGlyphs.roundedPanel(draw2d, x, trackY, fillW, trackH, 4f);
    draw2d.end();
  }

  private void drawCheckBox(
      Draw2D draw2d, Font font, SessionCheckBox checkBox, float flipH, boolean focused) {
    if (checkBox.bounds == null) {
      return;
    }
    recorder.onDraw(UiLeafType.CHECKBOX, checkBox.id);
    float x = checkBox.bounds.x;
    float y = toDrawY(checkBox.bounds, flipH);
    float alpha = checkBox.enabled ? 1f : 0.4f;
    float box = Math.min(24f * uiScale, checkBox.bounds.height - 8f * uiScale);
    box = Math.max(12f * uiScale, box);
    float bx = x + 4f * uiScale;
    float by = y + (checkBox.bounds.height - box) * 0.5f;
    draw2d.setColor(
        theme.checkboxBoxR, theme.checkboxBoxG, theme.checkboxBoxB, theme.checkboxBoxA * alpha);
    UiGlyphs.beginFilled(draw2d);
    UiGlyphs.roundedPanel(draw2d, bx, by, box, box, 3f);
    if (checkBox.checked) {
      float inset = box * 0.22f;
      draw2d.setColor(
          theme.checkboxMarkR,
          theme.checkboxMarkG,
          theme.checkboxMarkB,
          theme.checkboxMarkA * alpha);
      UiGlyphs.roundedPanel(
          draw2d, bx + inset, by + inset, box - 2f * inset, box - 2f * inset, 2f);
    }
    draw2d.end();
    if (font != null && checkBox.labelText != null && !checkBox.labelText.isEmpty()) {
      float sizePx = textSizePx(TextStyle.Role.BODY);
      float textX = bx + box + CHILD_GAP * uiScale;
      float textY = y + (checkBox.bounds.height + sizePx) * 0.5f;
      draw2d.setColor(1f, 1f, 1f, alpha);
      font.drawString(checkBox.labelText, textX, textY, sizePx);
    }
    if (focused) {
      draw2d.setColor(theme.focusR, theme.focusG, theme.focusB, theme.focusA);
      UiGlyphs.beginLine(draw2d);
      float pad = 2f;
      draw2d.rect(
          x - pad,
          y - pad,
          checkBox.bounds.width + 2f * pad,
          checkBox.bounds.height + 2f * pad);
      draw2d.end();
    }
  }

  private void drawRadio(
      Draw2D draw2d, Font font, SessionRadio radio, float flipH, boolean focused) {
    if (radio.bounds == null) {
      return;
    }
    recorder.onDraw(UiLeafType.RADIO, radio.id);
    float x = radio.bounds.x;
    float y = toDrawY(radio.bounds, flipH);
    float alpha = radio.enabled ? 1f : 0.4f;
    float box = Math.min(24f * uiScale, radio.bounds.height - 8f * uiScale);
    box = Math.max(12f * uiScale, box);
    float bx = x + 4f * uiScale;
    float by = y + (radio.bounds.height - box) * 0.5f;
    // Radio chrome reuses checkbox Theme roles (ring / selected dot).
    draw2d.setColor(
        theme.checkboxBoxR, theme.checkboxBoxG, theme.checkboxBoxB, theme.checkboxBoxA * alpha);
    UiGlyphs.beginFilled(draw2d);
    UiGlyphs.roundedPanel(draw2d, bx, by, box, box, box * 0.5f);
    if (radio.selected) {
      float inset = box * 0.28f;
      draw2d.setColor(
          theme.checkboxMarkR,
          theme.checkboxMarkG,
          theme.checkboxMarkB,
          theme.checkboxMarkA * alpha);
      UiGlyphs.roundedPanel(
          draw2d,
          bx + inset,
          by + inset,
          box - 2f * inset,
          box - 2f * inset,
          (box - 2f * inset) * 0.5f);
    }
    draw2d.end();
    if (font != null && radio.labelText != null && !radio.labelText.isEmpty()) {
      float sizePx = textSizePx(TextStyle.Role.BODY);
      float textX = bx + box + CHILD_GAP * uiScale;
      float textY = y + (radio.bounds.height + sizePx) * 0.5f;
      draw2d.setColor(1f, 1f, 1f, alpha);
      font.drawString(radio.labelText, textX, textY, sizePx);
    }
    if (focused) {
      draw2d.setColor(theme.focusR, theme.focusG, theme.focusB, theme.focusA);
      UiGlyphs.beginLine(draw2d);
      float pad = 2f;
      draw2d.rect(
          x - pad, y - pad, radio.bounds.width + 2f * pad, radio.bounds.height + 2f * pad);
      draw2d.end();
    }
  }

  private float toDrawY(UiBounds bounds, float flipH) {
    return viewportHeight - bounds.y - bounds.height;
  }

  private List<HitTarget> collectHitTargets() {
    List<HitTarget> out = new ArrayList<HitTarget>();
    for (SessionRoot root : roots) {
      collectHitTargets(root, out);
    }
    // Modal last so reverse iteration hits it first (captures over underlying menu).
    for (SessionRoot root : roots) {
      if (root instanceof SessionModal) {
        SessionModal modal = (SessionModal) root;
        if (modal.bounds != null) {
          out.add(HitTarget.inert(modal.id, modal.bounds));
          if (modal.dismiss != null && modal.dismiss.bounds != null) {
            out.add(HitTarget.button(modal.dismiss));
          }
        }
      }
    }
    return out;
  }

  private void collectHitTargets(SessionRoot root, List<HitTarget> out) {
    collectHitTargets(root, out, null);
  }

  private void collectHitTargets(SessionRoot root, List<HitTarget> out, UiBounds clip) {
    if (root instanceof SessionModal) {
      return;
    }
    if (root instanceof SessionScroll) {
      SessionScroll scroll = (SessionScroll) root;
      if (scroll.child != null && scroll.bounds != null) {
        collectHitTargets(scroll.child, out, scroll.bounds);
      }
    } else if (root instanceof SessionVBox) {
      for (SessionRoot child : ((SessionVBox) root).children) {
        collectHitTargets(child, out, clip);
      }
    } else if (root instanceof SessionHBox) {
      for (SessionRoot child : ((SessionHBox) root).children) {
        collectHitTargets(child, out, clip);
      }
    } else if (root instanceof SessionGrid) {
      for (SessionRoot child : ((SessionGrid) root).children) {
        collectHitTargets(child, out, clip);
      }
    } else if (root instanceof SessionRadioGroup) {
      for (SessionRadio child : ((SessionRadioGroup) root).radios) {
        collectHitTargets(child, out, clip);
      }
    } else if (root instanceof SessionButton) {
      SessionButton btn = (SessionButton) root;
      if (btn.bounds != null) {
        out.add(HitTarget.button(btn, clip));
      }
    } else if (root instanceof SessionToggle) {
      SessionToggle toggle = (SessionToggle) root;
      if (toggle.bounds != null) {
        out.add(HitTarget.toggle(toggle, clip));
      }
    } else if (root instanceof SessionSlider) {
      SessionSlider slider = (SessionSlider) root;
      if (slider.bounds != null) {
        out.add(HitTarget.slider(slider, clip));
      }
    } else if (root instanceof SessionTextField) {
      SessionTextField field = (SessionTextField) root;
      if (field.bounds != null) {
        out.add(HitTarget.textField(field, clip));
      }
    } else if (root instanceof SessionCheckBox) {
      SessionCheckBox checkBox = (SessionCheckBox) root;
      if (checkBox.bounds != null) {
        out.add(HitTarget.checkBox(checkBox, clip));
      }
    } else if (root instanceof SessionRadio) {
      SessionRadio radio = (SessionRadio) root;
      if (radio.bounds != null) {
        out.add(HitTarget.radio(radio, clip));
      }
    } else if (root instanceof SessionImage) {
      SessionImage image = (SessionImage) root;
      if (image.bounds != null) {
        out.add(HitTarget.inert(image.id, image.bounds, clip));
      }
    } else if (root instanceof SessionLabel) {
      SessionLabel label = (SessionLabel) root;
      if (label.bounds != null && label.labellingToggle != null) {
        out.add(HitTarget.toggle(label.labellingToggle, label.bounds, clip));
      } else if (label.bounds != null && label.labellingSlider != null) {
        // Focus only: no seek/VALUE from label release (activatable=false; slider field null so
        // handlePointer does not begin drag on press over the label).
        out.add(HitTarget.sliderLabelFocus(label.labellingSlider, label.bounds, clip));
      } else if (label.bounds != null && label.labellingTextField != null) {
        out.add(HitTarget.textFieldLabelFocus(label.labellingTextField, label.bounds, clip));
      }
    }
  }

  private static final class HitTarget {
    final String id;
    final UiBounds bounds;
    final boolean enabled;
    final boolean activatable;
    final Focusable focusable;
    final SessionToggle toggle;
    final SessionCheckBox checkBox;
    final SessionRadio radio;
    final SessionSlider slider;
    final UiBounds clip;

    private HitTarget(
        String id,
        UiBounds bounds,
        boolean enabled,
        boolean activatable,
        Focusable focusable,
        SessionToggle toggle,
        SessionCheckBox checkBox,
        SessionRadio radio,
        SessionSlider slider,
        UiBounds clip) {
      this.id = id;
      this.bounds = bounds;
      this.enabled = enabled;
      this.activatable = activatable;
      this.focusable = focusable;
      this.toggle = toggle;
      this.checkBox = checkBox;
      this.radio = radio;
      this.slider = slider;
      this.clip = clip;
    }

    static HitTarget button(SessionButton button) {
      return button(button, null);
    }

    static HitTarget button(SessionButton button, UiBounds clip) {
      return new HitTarget(
          button.id, button.bounds, button.enabled, true, button, null, null, null, null, clip);
    }

    static HitTarget toggle(SessionToggle toggle) {
      return toggle(toggle, null);
    }

    static HitTarget toggle(SessionToggle toggle, UiBounds clip) {
      return toggle(toggle, toggle.bounds, clip);
    }

    static HitTarget toggle(SessionToggle toggle, UiBounds bounds, UiBounds clip) {
      return new HitTarget(
          toggle.id, bounds, toggle.enabled, true, toggle, toggle, null, null, null, clip);
    }

    static HitTarget checkBox(SessionCheckBox checkBox, UiBounds clip) {
      return new HitTarget(
          checkBox.id,
          checkBox.bounds,
          checkBox.enabled,
          true,
          checkBox,
          null,
          checkBox,
          null,
          null,
          clip);
    }

    static HitTarget radio(SessionRadio radio, UiBounds clip) {
      return new HitTarget(
          radio.id, radio.bounds, radio.enabled, true, radio, null, null, radio, null, clip);
    }

    static HitTarget slider(SessionSlider slider) {
      return slider(slider, null);
    }

    static HitTarget slider(SessionSlider slider, UiBounds clip) {
      return new HitTarget(
          slider.id, slider.bounds, slider.enabled, true, slider, null, null, null, slider, clip);
    }

    /** Label proxy for a Slider: focuses on hit, never seeks or starts drag from the label bounds. */
    static HitTarget sliderLabelFocus(SessionSlider slider, UiBounds bounds, UiBounds clip) {
      return new HitTarget(
          slider.id, bounds, slider.enabled, false, slider, null, null, null, null, clip);
    }

    static HitTarget textField(SessionTextField field, UiBounds clip) {
      return new HitTarget(
          field.id, field.bounds, field.enabled, false, field, null, null, null, null, clip);
    }

    /** Label proxy for a TextField: focuses on hit, does not mutate text from that release. */
    static HitTarget textFieldLabelFocus(SessionTextField field, UiBounds bounds, UiBounds clip) {
      return new HitTarget(
          field.id, bounds, field.enabled, false, field, null, null, null, null, clip);
    }

    static HitTarget inert(String id, UiBounds bounds) {
      return inert(id, bounds, null);
    }

    static HitTarget inert(String id, UiBounds bounds, UiBounds clip) {
      return new HitTarget(id, bounds, false, false, null, null, null, null, null, clip);
    }
  }

  abstract static class SessionRoot implements UiNode {
    final String id;
    UiBounds bounds;
    /** Null means undocked top-pack. */
    Dock dock;

    SessionRoot(String id) {
      this.id = id;
    }

    @Override
    public String id() {
      return id;
    }

    @Override
    public UiBounds bounds() {
      return bounds;
    }
  }

  final class SessionButton extends SessionRoot implements Button {
    private String labelText;
    /** Opaque localization key when key-bound; {@code null} for literal factories. */
    private final String localizationKey;
    private boolean enabled = true;
    TextStyle.Role role = TextStyle.Role.BODY;
    /** True when VBox (or similar) assigned width &lt; natural advance + pad. */
    boolean ellipsize;
    SessionRoot parentContainer;

    SessionButton(String id, String labelText, String localizationKey) {
      super(id);
      this.labelText = labelText;
      this.localizationKey = localizationKey;
    }

    void refreshLocalized(Localization localization) {
      if (localizationKey != null) {
        labelText = localization.tr(localizationKey);
      }
    }

    @Override
    public String label() {
      return labelText;
    }

    @Override
    public Button enabled(boolean value) {
      this.enabled = value;
      return this;
    }

    @Override
    public Button role(TextStyle.Role next) {
      this.role = next == null ? TextStyle.Role.BODY : next;
      laidOut = false;
      return this;
    }

    @Override
    public boolean enabled() {
      return enabled;
    }
  }

  final class SessionLabel extends SessionRoot implements Label {
    private String text;
    /** Opaque localization key when key-bound; {@code null} for literal factories. */
    private final String localizationKey;
    TextStyle.Role role = TextStyle.Role.BODY;
    /** When true, a width clamp grows height and paint does not ellipsize. */
    boolean wrap;
    /** True when a width clamp ellipsizes because wrap is off. */
    boolean ellipsize;
    SessionRoot parentContainer;
    /** Toggle that treats this label as its hit target; null when unlinked. */
    SessionToggle labellingToggle;
    /** Slider that treats this label as a focus-only hit proxy; null when unlinked. */
    SessionSlider labellingSlider;
    /** TextField that treats this label as a focus-only hit proxy; null when unlinked. */
    SessionTextField labellingTextField;

    SessionLabel(String id, String text, String localizationKey) {
      super(id);
      this.text = text;
      this.localizationKey = localizationKey;
    }

    boolean belongsTo(UiSession session) {
      return UiSession.this == session;
    }

    /** Drop any Toggle/Slider/TextField that currently owns this label as labelledBy. */
    void clearLabellingOwner() {
      if (labellingToggle != null) {
        labellingToggle.labelledLabel = null;
        labellingToggle = null;
      }
      if (labellingSlider != null) {
        labellingSlider.labelledLabel = null;
        labellingSlider = null;
      }
      if (labellingTextField != null) {
        labellingTextField.labelledLabel = null;
        labellingTextField = null;
      }
    }

    void refreshLocalized(Localization localization) {
      if (localizationKey != null) {
        text = localization.tr(localizationKey);
      }
    }

    @Override
    public String text() {
      return text;
    }

    @Override
    public Label role(TextStyle.Role next) {
      this.role = next == null ? TextStyle.Role.BODY : next;
      laidOut = false;
      return this;
    }

    @Override
    public Label wrap(boolean enabled) {
      this.wrap = enabled;
      laidOut = false;
      return this;
    }
  }

  final class SessionSpacer extends SessionRoot implements Spacer {
    /** {@code null} until {@link #size(float)}. Logical px, scaled by {@code uiScale}. */
    Float sizeLogical;
    SessionRoot parentContainer;

    SessionSpacer(String id) {
      super(id);
    }

    float mainPx() {
      if (sizeLogical == null) {
        throw new EngineException("Spacer size unset: " + id);
      }
      return sizeLogical * uiScale;
    }

    @Override
    public Spacer size(float logicalPx) {
      if (Float.isNaN(logicalPx) || Float.isInfinite(logicalPx) || logicalPx < 0f) {
        throw new EngineException("Spacer size must be finite and >= 0");
      }
      this.sizeLogical = logicalPx;
      laidOut = false;
      return this;
    }
  }

  final class SessionImage extends SessionRoot implements Image {
    final String path;
    /** {@code null} until {@link #size(float, float)}. Logical px, scaled by {@code uiScale}. */
    Float widthLogical;
    Float heightLogical;
    SessionRoot parentContainer;

    SessionImage(String id, String path) {
      super(id);
      this.path = path;
    }

    float widthPx() {
      requireSize();
      resolvePath();
      return widthLogical * uiScale;
    }

    float heightPx() {
      requireSize();
      resolvePath();
      return heightLogical * uiScale;
    }

    private void requireSize() {
      if (widthLogical == null || heightLogical == null) {
        throw new EngineException("Image size unset: " + id);
      }
    }

    /** Fail closed before a blit is recorded when the path is missing or the cache is unwired. */
    private void resolvePath() {
      if (textures == null) {
        throw new EngineException("UiKit textures are not wired");
      }
      if (path == null || path.isEmpty()) {
        throw new EngineException("Missing or unloadable texture: " + path);
      }
      textures.resolve(path);
    }

    @Override
    public Image size(float width, float height) {
      if (!Float.isFinite(width) || width < 0f || !Float.isFinite(height) || height < 0f) {
        throw new EngineException("Image size must be finite and >= 0");
      }
      this.widthLogical = width;
      this.heightLogical = height;
      laidOut = false;
      return this;
    }
  }

  final class SessionToggle extends SessionRoot implements Toggle {
    private boolean checked;
    private boolean enabled = true;
    SessionRoot parentContainer;
    private SessionLabel labelledLabel;

    SessionToggle(String id) {
      super(id);
    }

    void unlinkLabel() {
      if (labelledLabel != null) {
        labelledLabel.labellingToggle = null;
        labelledLabel = null;
      }
    }

    void flip(UiRecorder recorder) {
      checked = !checked;
      recorder.onActivate(id);
      recorder.onValue(id, checked ? 1f : 0f);
    }

    @Override
    public Toggle labelledBy(Label label) {
      unlinkLabel();
      if (label == null) {
        return this;
      }
      if (!(label instanceof SessionLabel) || !((SessionLabel) label).belongsTo(UiSession.this)) {
        throw new EngineException("labelledBy requires a session Label");
      }
      SessionLabel next = (SessionLabel) label;
      next.clearLabellingOwner();
      next.labellingToggle = this;
      labelledLabel = next;
      return this;
    }

    @Override
    public boolean checked() {
      return checked;
    }

    @Override
    public Toggle checked(boolean value) {
      this.checked = value;
      return this;
    }

    @Override
    public Toggle enabled(boolean value) {
      this.enabled = value;
      return this;
    }

    @Override
    public boolean enabled() {
      return enabled;
    }
  }

  final class SessionSlider extends SessionRoot implements Slider {
    private float min = 0f;
    private float max = 1f;
    private float step = 0.1f;
    private float value = 0f;
    private boolean enabled = true;
    SessionRoot parentContainer;
    private SessionLabel labelledLabel;

    SessionSlider(String id) {
      super(id);
    }

    void unlinkLabel() {
      if (labelledLabel != null) {
        labelledLabel.labellingSlider = null;
        labelledLabel = null;
      }
    }

    @Override
    public Slider labelledBy(Label label) {
      unlinkLabel();
      if (label == null) {
        return this;
      }
      if (!(label instanceof SessionLabel) || !((SessionLabel) label).belongsTo(UiSession.this)) {
        throw new EngineException("labelledBy requires a session Label");
      }
      SessionLabel next = (SessionLabel) label;
      next.clearLabellingOwner();
      next.labellingSlider = this;
      labelledLabel = next;
      return this;
    }

    void validateRange() {
      if (Float.isNaN(min) || Float.isNaN(max) || Float.isNaN(step) || Float.isNaN(value)) {
        throw new EngineException("Slider range must not contain NaN");
      }
      if (min > max) {
        throw new EngineException("Slider min must not exceed max");
      }
    }

    void stepBy(int direction, UiRecorder recorder) {
      if (!enabled) {
        return;
      }
      validateRange();
      float next = value + direction * step;
      if (next < min) {
        next = min;
      } else if (next > max) {
        next = max;
      }
      if (next == value) {
        return;
      }
      value = next;
      recorder.onValue(id, value);
    }

    void seekFromX(float pointerX, UiRecorder recorder) {
      if (!enabled || bounds == null) {
        return;
      }
      validateRange();
      float span = Math.max(1f, bounds.width);
      float t = (pointerX - bounds.x) / span;
      if (t < 0f) {
        t = 0f;
      } else if (t > 1f) {
        t = 1f;
      }
      float next = min + t * (max - min);
      if (step > 0f && !Float.isInfinite(step)) {
        float steps = Math.round((next - min) / step);
        next = min + steps * step;
      }
      if (next < min) {
        next = min;
      } else if (next > max) {
        next = max;
      }
      if (next == value) {
        return;
      }
      value = next;
      recorder.onValue(id, value);
    }

    float normalized() {
      if (max <= min) {
        return 0f;
      }
      return (value - min) / (max - min);
    }

    @Override
    public float value() {
      return value;
    }

    @Override
    public Slider value(float value) {
      requireFinite("value", value);
      this.value = value;
      return this;
    }

    @Override
    public float min() {
      return min;
    }

    @Override
    public Slider min(float min) {
      requireFinite("min", min);
      this.min = min;
      if (this.min > this.max) {
        throw new EngineException("Slider min must not exceed max");
      }
      return this;
    }

    @Override
    public float max() {
      return max;
    }

    @Override
    public Slider max(float max) {
      requireFinite("max", max);
      this.max = max;
      if (this.min > this.max) {
        throw new EngineException("Slider min must not exceed max");
      }
      return this;
    }

    @Override
    public float step() {
      return step;
    }

    @Override
    public Slider step(float step) {
      requireFinite("step", step);
      this.step = step;
      return this;
    }

    @Override
    public Slider enabled(boolean value) {
      this.enabled = value;
      return this;
    }

    @Override
    public boolean enabled() {
      return enabled;
    }

    private void requireFinite(String name, float v) {
      if (Float.isNaN(v)) {
        throw new EngineException("Slider " + name + " must not be NaN");
      }
    }
  }

  final class SessionTextField extends SessionRoot implements TextField {
    private String text = "";
    private String placeholder = "";
    private final String localizationKey;
    private int caret;
    private boolean enabled = true;
    SessionRoot parentContainer;
    private SessionLabel labelledLabel;

    SessionTextField(String id, String localizationKey) {
      super(id);
      this.localizationKey = localizationKey;
    }

    void unlinkLabel() {
      if (labelledLabel != null) {
        labelledLabel.labellingTextField = null;
        labelledLabel = null;
      }
    }

    void refreshLocalized(Localization localization) {
      if (localizationKey != null) {
        placeholder = localization.tr(localizationKey);
      }
    }

    void moveCaret(int delta) {
      int next = caret + delta;
      if (next < 0) {
        next = 0;
      }
      if (next > text.length()) {
        next = text.length();
      }
      caret = next;
    }

    /** Inserts {@code chunk} at the caret and advances the caret. Records {@code Kind.TEXT}. */
    void insertAtCaret(String chunk) {
      if (chunk == null || chunk.isEmpty()) {
        return;
      }
      String before = text.substring(0, caret);
      String after = text.substring(caret);
      text = before + chunk + after;
      caret += chunk.length();
      recorder.onText(id, text);
    }

    /** Deletes one character before the caret when possible. Records {@code Kind.TEXT}. */
    void deleteBeforeCaret() {
      if (caret <= 0) {
        return;
      }
      text = text.substring(0, caret - 1) + text.substring(caret);
      caret--;
      recorder.onText(id, text);
    }

    @Override
    public TextField labelledBy(Label label) {
      unlinkLabel();
      if (label == null) {
        return this;
      }
      if (!(label instanceof SessionLabel) || !((SessionLabel) label).belongsTo(UiSession.this)) {
        throw new EngineException("labelledBy requires a session Label");
      }
      SessionLabel next = (SessionLabel) label;
      next.clearLabellingOwner();
      next.labellingTextField = this;
      labelledLabel = next;
      return this;
    }

    @Override
    public String text() {
      return text;
    }

    @Override
    public TextField text(String value) {
      this.text = value == null ? "" : value;
      if (caret > this.text.length()) {
        caret = this.text.length();
      }
      recorder.onText(id, this.text);
      return this;
    }

    @Override
    public int caret() {
      return caret;
    }

    @Override
    public TextField caret(int index) {
      if (index < 0) {
        caret = 0;
      } else if (index > text.length()) {
        caret = text.length();
      } else {
        caret = index;
      }
      return this;
    }

    @Override
    public String placeholder() {
      return placeholder;
    }

    @Override
    public TextField placeholder(String value) {
      this.placeholder = value == null ? "" : value;
      return this;
    }

    @Override
    public TextField enabled(boolean value) {
      this.enabled = value;
      return this;
    }

    @Override
    public boolean enabled() {
      return enabled;
    }
  }

  final class SessionProgressBar extends SessionRoot implements ProgressBar {
    private float min = 0f;
    private float max = 1f;
    private float value = 0f;
    SessionRoot parentContainer;

    SessionProgressBar(String id) {
      super(id);
    }

    void validateRange() {
      if (!Float.isFinite(min) || !Float.isFinite(max) || !Float.isFinite(value)) {
        throw new EngineException("ProgressBar range must be finite");
      }
      if (min > max) {
        throw new EngineException("ProgressBar min must not exceed max");
      }
      clampValue();
    }

    float normalized() {
      if (max <= min) {
        return 0f;
      }
      return (value - min) / (max - min);
    }

    private void clampValue() {
      if (value < min) {
        value = min;
      } else if (value > max) {
        value = max;
      }
    }

    @Override
    public float value() {
      return value;
    }

    @Override
    public ProgressBar value(float value) {
      requireFinite("value", value);
      this.value = value;
      clampValue();
      // Q3B: getters + DRAW only — do not record VALUE on setter.
      return this;
    }

    @Override
    public float min() {
      return min;
    }

    @Override
    public ProgressBar min(float min) {
      requireFinite("min", min);
      this.min = min;
      if (this.min > this.max) {
        throw new EngineException("ProgressBar min must not exceed max");
      }
      clampValue();
      return this;
    }

    @Override
    public float max() {
      return max;
    }

    @Override
    public ProgressBar max(float max) {
      requireFinite("max", max);
      this.max = max;
      if (this.min > this.max) {
        throw new EngineException("ProgressBar min must not exceed max");
      }
      clampValue();
      return this;
    }

    private void requireFinite(String name, float v) {
      if (!Float.isFinite(v)) {
        throw new EngineException("ProgressBar " + name + " must be finite");
      }
    }
  }

  final class SessionCheckBox extends SessionRoot implements CheckBox {
    private String labelText;
    /** Opaque localization key when key-bound; {@code null} for literal factories. */
    private final String localizationKey;
    private boolean checked;
    private boolean enabled = true;
    SessionRoot parentContainer;

    SessionCheckBox(String id, String labelText, String localizationKey) {
      super(id);
      this.labelText = labelText;
      this.localizationKey = localizationKey;
    }

    void refreshLocalized(Localization localization) {
      if (localizationKey != null) {
        labelText = localization.tr(localizationKey);
      }
    }

    void flip(UiRecorder recorder) {
      checked = !checked;
      recorder.onActivate(id);
      recorder.onValue(id, checked ? 1f : 0f);
    }

    @Override
    public String label() {
      return labelText;
    }

    @Override
    public boolean checked() {
      return checked;
    }

    @Override
    public CheckBox checked(boolean value) {
      this.checked = value;
      return this;
    }

    @Override
    public CheckBox enabled(boolean value) {
      this.enabled = value;
      return this;
    }

    @Override
    public boolean enabled() {
      return enabled;
    }
  }

  final class SessionRadio extends SessionRoot implements Radio {
    private String labelText;
    /** Opaque localization key when key-bound; {@code null} for literal factories. */
    private final String localizationKey;
    boolean selected;
    private boolean enabled = true;
    SessionRoot parentContainer;
    SessionRadioGroup group;

    SessionRadio(String id, String labelText, String localizationKey) {
      super(id);
      this.labelText = labelText;
      this.localizationKey = localizationKey;
    }

    void refreshLocalized(Localization localization) {
      if (localizationKey != null) {
        labelText = localization.tr(localizationKey);
      }
    }

    void select(UiRecorder recorder) {
      if (group == null) {
        throw new EngineException("Radio must be under a RadioGroup");
      }
      group.selectFromActivate(this, recorder);
    }

    @Override
    public String label() {
      return labelText;
    }

    @Override
    public boolean selected() {
      return selected;
    }

    @Override
    public Radio enabled(boolean value) {
      this.enabled = value;
      return this;
    }

    @Override
    public boolean enabled() {
      return enabled;
    }
  }

  final class SessionRadioGroup extends SessionRoot implements RadioGroup {
    final List<SessionRadio> radios = new ArrayList<SessionRadio>();
    SessionRoot parentContainer;
    private String selectedId;

    SessionRadioGroup(String id) {
      super(id);
    }

    @Override
    public RadioGroup add(Radio radio) {
      if (!(radio instanceof SessionRadio)) {
        throw new EngineException("RadioGroup.add accepts only session Radio leaves");
      }
      SessionRadio leaf = (SessionRadio) radio;
      if (leaf.group != null && leaf.group != this) {
        throw new EngineException("Radio already belongs to another RadioGroup");
      }
      roots.remove(leaf);
      leaf.parentContainer = this;
      leaf.group = this;
      if (!radios.contains(leaf)) {
        radios.add(leaf);
      }
      laidOut = false;
      return this;
    }

    @Override
    public String selectedId() {
      return selectedId;
    }

    @Override
    public RadioGroup selected(String id) {
      if (id == null || id.isEmpty()) {
        // Q2B: refuse empty selection once (or before) a selection exists.
        return this;
      }
      SessionRadio found = null;
      for (SessionRadio radio : radios) {
        if (id.equals(radio.id)) {
          found = radio;
          break;
        }
      }
      if (found == null) {
        return this;
      }
      applySelection(found, false, null);
      return this;
    }

    void selectFromActivate(SessionRadio radio, UiRecorder recorder) {
      recorder.onActivate(radio.id);
      applySelection(radio, true, recorder);
    }

    private void applySelection(SessionRadio chosen, boolean recordValues, UiRecorder recorder) {
      for (SessionRadio radio : radios) {
        boolean next = radio == chosen;
        if (recordValues && radio.selected != next) {
          recorder.onValue(radio.id, next ? 1f : 0f);
        }
        radio.selected = next;
      }
      selectedId = chosen.id;
    }

    List<Focusable> focusablesInChildOrder() {
      List<Focusable> out = new ArrayList<Focusable>();
      for (SessionRadio radio : radios) {
        out.add(radio);
      }
      return out;
    }
  }

  final class SessionPanel extends SessionRoot implements Panel {
    final List<SessionLabel> labels = new ArrayList<SessionLabel>();
    float padLogical;

    SessionPanel(String id) {
      super(id);
    }

    @Override
    public Label label(String labelId, String text) {
      SessionLabel child = new SessionLabel(labelId, text == null ? "" : text, null);
      labels.add(child);
      recorder.onCreate(labelId, UiLeafType.LABEL);
      return child;
    }

    @Override
    public Label labelKey(String labelId, String key) {
      SessionLabel child = new SessionLabel(labelId, "", key == null ? "" : key);
      labels.add(child);
      recorder.onCreate(labelId, UiLeafType.LABEL);
      return child;
    }

    @Override
    public Panel pad(float logicalPx) {
      if (Float.isNaN(logicalPx) || Float.isInfinite(logicalPx) || logicalPx < 0f) {
        throw new EngineException("Panel pad must be finite and >= 0");
      }
      this.padLogical = logicalPx;
      laidOut = false;
      return this;
    }
  }

  final class SessionVBox extends SessionRoot implements VBox {
    final List<SessionRoot> children = new ArrayList<SessionRoot>();
    final Map<SessionRoot, Boolean> expandChildren = new IdentityHashMap<SessionRoot, Boolean>();
    Align align = Align.STRETCH;
    /** {@code null} keeps {@link #CHILD_GAP}. Logical px, scaled by {@code uiScale} at layout. */
    Float gapLogical;
    float padLogical;
    SessionRoot parentContainer;

    SessionVBox(String id) {
      super(id);
    }

    @Override
    public VBox add(UiNode child) {
      addChild(this, children, child);
      return this;
    }

    @Override
    public VBox gap(float logicalPx) {
      if (Float.isNaN(logicalPx) || Float.isInfinite(logicalPx) || logicalPx < 0f) {
        throw new EngineException("VBox gap must be finite and >= 0");
      }
      this.gapLogical = logicalPx;
      laidOut = false;
      return this;
    }

    @Override
    public VBox pad(float logicalPx) {
      if (Float.isNaN(logicalPx) || Float.isInfinite(logicalPx) || logicalPx < 0f) {
        throw new EngineException("VBox pad must be finite and >= 0");
      }
      this.padLogical = logicalPx;
      laidOut = false;
      return this;
    }

    @Override
    public VBox expand(UiNode child) {
      if (child instanceof SessionRoot) {
        expandChildren.put((SessionRoot) child, Boolean.TRUE);
        laidOut = false;
      }
      return this;
    }

    @Override
    public VBox align(Align next) {
      this.align = next == null ? Align.STRETCH : next;
      laidOut = false;
      return this;
    }

    boolean expands(SessionRoot child) {
      return Boolean.TRUE.equals(expandChildren.get(child));
    }

    List<Focusable> focusablesInChildOrder() {
      return focusablesIn(children);
    }
  }

  final class SessionHBox extends SessionRoot implements HBox {
    final List<SessionRoot> children = new ArrayList<SessionRoot>();
    final Map<SessionRoot, Boolean> expandChildren = new IdentityHashMap<SessionRoot, Boolean>();
    Align align = Align.STRETCH;
    /** {@code null} keeps {@link #CHILD_GAP}. Logical px, scaled by {@code uiScale} at layout. */
    Float gapLogical;
    float padLogical;
    SessionRoot parentContainer;

    SessionHBox(String id) {
      super(id);
    }

    @Override
    public HBox add(UiNode child) {
      addChild(this, children, child);
      return this;
    }

    @Override
    public HBox gap(float logicalPx) {
      if (Float.isNaN(logicalPx) || Float.isInfinite(logicalPx) || logicalPx < 0f) {
        throw new EngineException("HBox gap must be finite and >= 0");
      }
      this.gapLogical = logicalPx;
      laidOut = false;
      return this;
    }

    @Override
    public HBox pad(float logicalPx) {
      if (Float.isNaN(logicalPx) || Float.isInfinite(logicalPx) || logicalPx < 0f) {
        throw new EngineException("HBox pad must be finite and >= 0");
      }
      this.padLogical = logicalPx;
      laidOut = false;
      return this;
    }

    @Override
    public HBox expand(UiNode child) {
      if (child instanceof SessionRoot) {
        expandChildren.put((SessionRoot) child, Boolean.TRUE);
        laidOut = false;
      }
      return this;
    }

    @Override
    public HBox align(Align next) {
      this.align = next == null ? Align.STRETCH : next;
      laidOut = false;
      return this;
    }

    boolean expands(SessionRoot child) {
      return Boolean.TRUE.equals(expandChildren.get(child));
    }

    List<Focusable> focusablesInChildOrder() {
      return focusablesIn(children);
    }
  }

  final class SessionGrid extends SessionRoot implements Grid {
    final List<SessionRoot> children = new ArrayList<SessionRoot>();
    /** {@code null} until {@link #columns(int)}; required before layout. */
    Integer columns;
    /** {@code null} keeps {@link #CHILD_GAP}. Logical px, scaled by {@code uiScale} at layout. */
    Float gapLogical;
    float padLogical;
    /** {@code null} uses max-natural per track; otherwise equal cell size. */
    Float cellSizeLogical;
    SessionRoot parentContainer;

    SessionGrid(String id) {
      super(id);
    }

    @Override
    public Grid add(UiNode child) {
      addChild(this, children, child);
      return this;
    }

    @Override
    public Grid columns(int n) {
      if (n < 1) {
        throw new EngineException("Grid columns must be >= 1");
      }
      this.columns = Integer.valueOf(n);
      laidOut = false;
      return this;
    }

    @Override
    public Grid gap(float logicalPx) {
      if (Float.isNaN(logicalPx) || Float.isInfinite(logicalPx) || logicalPx < 0f) {
        throw new EngineException("Grid gap must be finite and >= 0");
      }
      this.gapLogical = logicalPx;
      laidOut = false;
      return this;
    }

    @Override
    public Grid pad(float logicalPx) {
      if (Float.isNaN(logicalPx) || Float.isInfinite(logicalPx) || logicalPx < 0f) {
        throw new EngineException("Grid pad must be finite and >= 0");
      }
      this.padLogical = logicalPx;
      laidOut = false;
      return this;
    }

    @Override
    public Grid cellSize(float logicalPx) {
      if (Float.isNaN(logicalPx) || Float.isInfinite(logicalPx) || logicalPx < 0f) {
        throw new EngineException("Grid cellSize must be finite and >= 0");
      }
      this.cellSizeLogical = logicalPx;
      laidOut = false;
      return this;
    }
  }

  private static List<Focusable> focusablesIn(List<SessionRoot> children) {
    List<Focusable> out = new ArrayList<Focusable>();
    for (SessionRoot child : children) {
      if (child instanceof Focusable) {
        out.add((Focusable) child);
      }
    }
    return out;
  }


  final class SessionScroll extends SessionRoot implements Scroll {
    SessionRoot child;
    SessionRoot parentContainer;
    Scroll.Axis axis = Scroll.Axis.VERTICAL;
    float mainOffset;
    float contentHeight;
    float contentWidth;
    float requestedViewportHeight;
    float requestedViewportWidth;
    boolean followFocus;

    SessionScroll(String id) {
      super(id);
    }

    @Override
    public Scroll add(UiNode node) {
      if (!(node instanceof SessionRoot)) {
        return this;
      }
      SessionRoot next = (SessionRoot) node;
      if (child != null && child != next) {
        child = null;
      }
      reparent(next, this);
      child = next;
      laidOut = false;
      return this;
    }

    @Override
    public Axis axis() {
      return axis;
    }

    @Override
    public Scroll axis(Axis axis) {
      this.axis = axis == null ? Axis.VERTICAL : axis;
      laidOut = false;
      return this;
    }

    @Override
    public float offset() {
      return mainOffset;
    }

    @Override
    public Scroll offset(float offset) {
      this.mainOffset = offset;
      if (laidOut) {
        applyScrollOffset(this);
      } else {
        laidOut = false;
      }
      return this;
    }

    @Override
    public boolean followFocus() {
      return followFocus;
    }

    @Override
    public Scroll followFocus(boolean enabled) {
      this.followFocus = enabled;
      return this;
    }

    @Override
    public float viewportHeight() {
      return requestedViewportHeight;
    }

    @Override
    public Scroll viewportHeight(float height) {
      this.requestedViewportHeight = height;
      laidOut = false;
      return this;
    }

    @Override
    public float viewportWidth() {
      return requestedViewportWidth;
    }

    @Override
    public Scroll viewportWidth(float width) {
      this.requestedViewportWidth = width;
      laidOut = false;
      return this;
    }
  }

  final class SessionModal extends SessionRoot implements ModalOverlay {
    SessionButton dismiss;

    SessionModal(String id) {
      super(id);
    }

    @Override
    public Button dismiss(String dismissId, String label) {
      dismiss = new SessionButton(dismissId, label == null ? "" : label, null);
      recorder.onCreate(dismissId, UiLeafType.BUTTON);
      return dismiss;
    }

    @Override
    public Button dismissKey(String dismissId, String key) {
      dismiss = new SessionButton(dismissId, "", key == null ? "" : key);
      recorder.onCreate(dismissId, UiLeafType.BUTTON);
      return dismiss;
    }
  }

  final class SessionFocusScope implements FocusScope {
    private final List<Focusable> ring = new ArrayList<Focusable>();
    private int index = -1;
    private SessionSlider pointerDragSlider;

    void reset() {
      Focusable previous = focusedLeaf();
      ring.clear();
      index = -1;
      pointerDragSlider = null;
      syncTextFocus(previous, null);
    }

    void focusLeaf(Focusable leaf) {
      if (leaf == null) {
        return;
      }
      Focusable previous = focusedLeaf();
      int at = ring.indexOf(leaf);
      if (at < 0) {
        ring.add(leaf);
        at = ring.size() - 1;
      }
      if (index != at) {
        index = at;
        recorder.onFocus(leaf.id());
        syncTextFocus(previous, leaf);
      } else if (index < 0) {
        index = at;
        recorder.onFocus(leaf.id());
        syncTextFocus(previous, leaf);
      }
    }

    private void syncTextFocus(Focusable previous, Focusable next) {
      boolean wasText = previous instanceof SessionTextField;
      boolean isText = next instanceof SessionTextField;
      if (input == null) {
        if (isText) {
          throw new EngineException(
              "UiKit input unbound; call bindInput(Input) before focusing a TextField");
        }
        return;
      }
      if (wasText && !isText) {
        input.releaseTextFocus();
      }
      if (isText && (!wasText || previous != next)) {
        input.requestTextFocus();
      }
    }

    void beginPointerDrag(SessionSlider slider) {
      pointerDragSlider = slider;
    }

    void clearPointerDrag() {
      pointerDragSlider = null;
    }

    SessionSlider pointerDragSlider() {
      return pointerDragSlider;
    }

    @Override
    public void add(Focusable focusable) {
      if (focusable == null) {
        return;
      }
      if (!(focusable instanceof SessionButton)
          && !(focusable instanceof SessionToggle)
          && !(focusable instanceof SessionSlider)
          && !(focusable instanceof SessionTextField)
          && !(focusable instanceof SessionCheckBox)
          && !(focusable instanceof SessionRadio)) {
        return;
      }
      if (!ring.contains(focusable)) {
        Focusable previous = focusedLeaf();
        ring.add(focusable);
        if (index < 0) {
          index = 0;
          recorder.onFocus(focusable.id());
          syncTextFocus(previous, focusable);
        }
      }
    }

    @Override
    public void focusNext() {
      moveRing(1);
    }

    @Override
    public void focusPrev() {
      moveRing(-1);
    }

    /** Walk the ring by {@code delta}, landing only on {@code enabled == true}. */
    private void moveRing(int delta) {
      if (ring.isEmpty()) {
        return;
      }
      int n = ring.size();
      int start = index < 0 ? 0 : index;
      Focusable previous = focusedLeaf();
      for (int step = 1; step <= n; step++) {
        int candidate = start + delta * step;
        candidate %= n;
        if (candidate < 0) {
          candidate += n;
        }
        Focusable leaf = ring.get(candidate);
        if (!leaf.enabled()) {
          continue;
        }
        index = candidate;
        recorder.onFocus(leaf.id());
        syncTextFocus(previous, leaf);
        followFocusIntoView(leaf);
        return;
      }
      if (index >= 0 && index < n && !ring.get(index).enabled()) {
        index = -1;
        syncTextFocus(previous, null);
      }
    }

    @Override
    public void focusUp() {
      if (!moveInGrid(0, -1) && !moveInVBox(-1)) {
        focusPrev();
      }
    }

    @Override
    public void focusDown() {
      if (!moveInGrid(0, 1) && !moveInVBox(1)) {
        focusNext();
      }
    }

    @Override
    public void focusLeft() {
      if (stepFocusedSlider(-1) || stepFocusedTextField(-1)) {
        return;
      }
      if (!moveInGrid(-1, 0)) {
        moveInHBox(-1);
      }
    }

    @Override
    public void focusRight() {
      if (stepFocusedSlider(1) || stepFocusedTextField(1)) {
        return;
      }
      if (!moveInGrid(1, 0)) {
        moveInHBox(1);
      }
    }

    private boolean stepFocusedSlider(int direction) {
      Focusable focused = focusedLeaf();
      if (!(focused instanceof SessionSlider)) {
        return false;
      }
      SessionSlider slider = (SessionSlider) focused;
      if (!slider.enabled) {
        return false;
      }
      slider.stepBy(direction, recorder);
      return true;
    }

    private boolean stepFocusedTextField(int direction) {
      Focusable focused = focusedLeaf();
      if (!(focused instanceof SessionTextField)) {
        return false;
      }
      SessionTextField field = (SessionTextField) focused;
      if (!field.enabled) {
        return false;
      }
      field.moveCaret(direction);
      return true;
    }

    private boolean moveInVBox(int delta) {
      return moveInBox(delta, true);
    }

    private boolean moveInHBox(int delta) {
      return moveInBox(delta, false);
    }

    /**
     * Move focus to the neighboring Grid cell by {@code dCol}/{@code dRow} when the focused leaf
     * sits directly under a {@link SessionGrid}. No wrap; returns false when no neighbor cell with
     * an enabled ring member exists.
     */
    private boolean moveInGrid(int dCol, int dRow) {
      if (ring.isEmpty() || index < 0) {
        return false;
      }
      Focusable focused = ring.get(index);
      SessionRoot parent = parentOf(focused);
      if (!(parent instanceof SessionGrid)) {
        return false;
      }
      SessionGrid grid = (SessionGrid) parent;
      if (grid.columns == null || grid.columns.intValue() < 1) {
        return false;
      }
      int cols = grid.columns.intValue();
      int cellIndex = grid.children.indexOf((SessionRoot) focused);
      if (cellIndex < 0) {
        return false;
      }
      int row = cellIndex / cols;
      int col = cellIndex % cols;
      int nextCol = col + dCol;
      int nextRow = row + dRow;
      if (nextCol < 0 || nextCol >= cols || nextRow < 0) {
        return false;
      }
      int nextIndex = nextRow * cols + nextCol;
      if (nextIndex < 0 || nextIndex >= grid.children.size()) {
        return false;
      }
      SessionRoot neighbor = grid.children.get(nextIndex);
      if (!(neighbor instanceof Focusable)) {
        return false;
      }
      Focusable target = (Focusable) neighbor;
      if (!ring.contains(target) || !target.enabled()) {
        return false;
      }
      Focusable previous = focused;
      index = ring.indexOf(target);
      recorder.onFocus(target.id());
      syncTextFocus(previous, target);
      followFocusIntoView(target);
      return true;
    }

    private boolean moveInBox(int delta, boolean vertical) {
      if (ring.isEmpty() || index < 0) {
        return false;
      }
      Focusable focused = ring.get(index);
      SessionRoot parent = findFocusBox(focused, vertical);
      if (parent == null) {
        return false;
      }
      List<Focusable> siblings;
      if (parent instanceof SessionRadioGroup) {
        siblings = ((SessionRadioGroup) parent).focusablesInChildOrder();
      } else if (vertical) {
        siblings = ((SessionVBox) parent).focusablesInChildOrder();
      } else {
        siblings = ((SessionHBox) parent).focusablesInChildOrder();
      }
      List<Focusable> inRing = new ArrayList<Focusable>();
      for (Focusable sibling : siblings) {
        if (ring.contains(sibling)) {
          inRing.add(sibling);
        }
      }
      if (inRing.size() < 2) {
        return false;
      }
      int pos = inRing.indexOf(focused);
      if (pos < 0) {
        return false;
      }
      int count = inRing.size();
      for (int step = 1; step <= count; step++) {
        int next = pos + delta * step;
        next %= count;
        if (next < 0) {
          next += count;
        }
        Focusable target = inRing.get(next);
        if (!target.enabled()) {
          continue;
        }
        if (next == pos) {
          return true;
        }
        index = ring.indexOf(target);
        recorder.onFocus(target.id());
        syncTextFocus(focused, target);
        followFocusIntoView(target);
        return true;
      }
      return false;
    }

    private SessionRoot findFocusBox(Focusable focusable, boolean vertical) {
      SessionRoot cursor = parentOf(focusable);
      while (cursor != null) {
        // Grid spatial walk is handled by moveInGrid; skip so VBox/HBox under Grid still work
        // for nested layouts that are not direct Grid children.
        if (cursor instanceof SessionGrid) {
          cursor = parentOfRoot(cursor);
          continue;
        }
        if (vertical && (cursor instanceof SessionVBox || cursor instanceof SessionRadioGroup)) {
          return cursor;
        }
        if (!vertical && cursor instanceof SessionHBox) {
          return cursor;
        }
        if (cursor instanceof SessionScroll) {
          cursor = parentOfRoot(cursor);
          continue;
        }
        return null;
      }
      return null;
    }

    private SessionRoot parentOf(Focusable focusable) {
      if (focusable instanceof SessionButton) {
        return ((SessionButton) focusable).parentContainer;
      }
      if (focusable instanceof SessionToggle) {
        return ((SessionToggle) focusable).parentContainer;
      }
      if (focusable instanceof SessionSlider) {
        return ((SessionSlider) focusable).parentContainer;
      }
      if (focusable instanceof SessionTextField) {
        return ((SessionTextField) focusable).parentContainer;
      }
      if (focusable instanceof SessionCheckBox) {
        return ((SessionCheckBox) focusable).parentContainer;
      }
      if (focusable instanceof SessionRadio) {
        return ((SessionRadio) focusable).parentContainer;
      }
      return null;
    }

    private Focusable focusedLeaf() {
      if (ring.isEmpty() || index < 0) {
        return null;
      }
      return ring.get(index);
    }

    @Override
    public UiHit activateFocused() {
      if (ring.isEmpty() || index < 0) {
        return UiHit.none();
      }
      Focusable focused = ring.get(index);
      if (!focused.enabled()) {
        return new UiHit(focused.id(), false);
      }
      if (focused instanceof SessionToggle) {
        ((SessionToggle) focused).flip(recorder);
        return new UiHit(focused.id(), true);
      }
      if (focused instanceof SessionCheckBox) {
        ((SessionCheckBox) focused).flip(recorder);
        return new UiHit(focused.id(), true);
      }
      if (focused instanceof SessionRadio) {
        ((SessionRadio) focused).select(recorder);
        return new UiHit(focused.id(), true);
      }
      if (focused instanceof SessionSlider) {
        recorder.onActivate(focused.id());
        return new UiHit(focused.id(), true);
      }
      if (focused instanceof SessionTextField) {
        recorder.onActivate(focused.id());
        return new UiHit(focused.id(), true);
      }
      recorder.onActivate(focused.id());
      return new UiHit(focused.id(), true);
    }

    @Override
    public String focusedId() {
      Focusable focused = focusedLeaf();
      return focused == null ? null : focused.id();
    }

    /** Enabled focused {@link TextField}, or null when focus is elsewhere / disabled. */
    SessionTextField focusedTextField() {
      Focusable focused = focusedLeaf();
      if (!(focused instanceof SessionTextField)) {
        return null;
      }
      SessionTextField field = (SessionTextField) focused;
      return field.enabled ? field : null;
    }
  }
}
