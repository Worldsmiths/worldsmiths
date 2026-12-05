package io.github.worldsmiths.core.ui;

import io.github.worldsmiths.core.Draw2D;
import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.Font;
import io.github.worldsmiths.core.Localization;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Shared retained-tree session: layout, hit, focus, and draw for Default and Fake kits. */
final class UiSession {

  static final float MIN_HIT = 48f;
  private static final float PANEL_BAND = 40f;
  private static final float BUTTON_PAD = 16f;
  private static final float CHILD_GAP = 8f;

  private final UiMeasure measure;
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

  SessionFocusScope focusScope() {
    return focusScope;
  }

  void setTheme(Theme theme) {
    if (theme != null) {
      this.theme = theme;
    }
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
    recorder.onDispose(root.id);
  }

  SessionButton button(String id, String label) {
    SessionButton btn = new SessionButton(id, label == null ? "" : label, null);
    roots.add(btn);
    recorder.onCreate(id, UiLeafType.BUTTON);
    return btn;
  }

  SessionButton buttonKey(String id, String key) {
    SessionButton btn = new SessionButton(id, "", key == null ? "" : key);
    roots.add(btn);
    recorder.onCreate(id, UiLeafType.BUTTON);
    return btn;
  }

  SessionLabel label(String id, String text) {
    SessionLabel leaf = new SessionLabel(id, text == null ? "" : text, null);
    roots.add(leaf);
    recorder.onCreate(id, UiLeafType.LABEL);
    return leaf;
  }

  SessionLabel labelKey(String id, String key) {
    SessionLabel leaf = new SessionLabel(id, "", key == null ? "" : key);
    roots.add(leaf);
    recorder.onCreate(id, UiLeafType.LABEL);
    return leaf;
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
    } else if (root instanceof SessionVBox) {
      for (SessionRoot child : ((SessionVBox) root).children) {
        refreshLocalizedNode(child, localization);
      }
    } else if (root instanceof SessionHBox) {
      for (SessionRoot child : ((SessionHBox) root).children) {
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
    roots.add(panel);
    recorder.onCreate(id, UiLeafType.PANEL);
    return panel;
  }

  SessionVBox vbox(String id) {
    SessionVBox box = new SessionVBox(id);
    roots.add(box);
    recorder.onCreate(id, UiLeafType.VBOX);
    return box;
  }

  SessionHBox hbox(String id) {
    SessionHBox box = new SessionHBox(id);
    roots.add(box);
    recorder.onCreate(id, UiLeafType.HBOX);
    return box;
  }

  SessionModal modalOverlay(String id) {
    SessionModal modal = new SessionModal(id);
    roots.add(modal);
    recorder.onCreate(id, UiLeafType.MODAL);
    return modal;
  }

  private void reparent(SessionRoot child, SessionRoot container) {
    roots.remove(child);
    if (child instanceof SessionButton) {
      ((SessionButton) child).parentContainer = container;
    } else if (child instanceof SessionLabel) {
      ((SessionLabel) child).parentContainer = container;
    } else if (child instanceof SessionVBox) {
      ((SessionVBox) child).parentContainer = container;
    } else if (child instanceof SessionHBox) {
      ((SessionHBox) child).parentContainer = container;
    }
  }

  private void addChild(SessionRoot container, List<SessionRoot> children, UiNode node) {
    if (!(node instanceof SessionRoot)) {
      return;
    }
    SessionRoot child = (SessionRoot) node;
    reparent(child, container);
    if (!children.contains(child)) {
      children.add(child);
    }
    laidOut = false;
  }

  void layout() {
    float left = insets.left;
    float top = insets.top;
    float contentW = Math.max(0, viewportWidth - insets.left - insets.right) * uiScale;
    float contentH = Math.max(0, viewportHeight - insets.top - insets.bottom) * uiScale;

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

    float yCursor = top;
    if (panel != null) {
      float h = PANEL_BAND * uiScale;
      panel.bounds = new UiBounds(left, yCursor, contentW, h);
      recorder.onLayout(panel.id, panel.bounds.x, panel.bounds.y, panel.bounds.width, panel.bounds.height);
      for (SessionLabel child : panel.labels) {
        float cw = Math.max(MIN_HIT, measure.advance(child.text) + BUTTON_PAD * uiScale);
        child.bounds =
            new UiBounds(
                panel.bounds.x + BUTTON_PAD,
                panel.bounds.y + (h - measure.lineHeight() * uiScale) * 0.5f,
                cw,
                Math.max(MIN_HIT, measure.lineHeight() * uiScale));
        recorder.onLayout(
            child.id, child.bounds.x, child.bounds.y, child.bounds.width, child.bounds.height);
      }
      yCursor += h + CHILD_GAP * uiScale;
    }

    float x = left + BUTTON_PAD * uiScale;
    float y = yCursor;
    for (SessionRoot root : bodyRoots) {
      if (root instanceof SessionVBox) {
        y = layoutVBox((SessionVBox) root, x, y, contentW - BUTTON_PAD * 2f * uiScale);
      } else if (root instanceof SessionHBox) {
        y = layoutHBox((SessionHBox) root, x, y, contentW - BUTTON_PAD * 2f * uiScale);
      } else if (root instanceof SessionButton) {
        y = layoutButton((SessionButton) root, x, y) + CHILD_GAP * uiScale;
      } else if (root instanceof SessionLabel) {
        y = layoutLabel((SessionLabel) root, x, y) + CHILD_GAP * uiScale;
      }
    }

    if (modal != null) {
      float modalW = Math.min(contentW * 0.85f, 300f * uiScale);
      float modalH = Math.min(contentH * 0.45f, 220f * uiScale);
      modalW = Math.max(modalW, MIN_HIT);
      modalH = Math.max(modalH, MIN_HIT);
      float mx = left + (contentW - modalW) * 0.5f;
      float my = top + (contentH - modalH) * 0.5f;
      modal.bounds = new UiBounds(mx, my, modalW, modalH);
      recorder.onLayout(
          modal.id, modal.bounds.x, modal.bounds.y, modal.bounds.width, modal.bounds.height);
      if (modal.dismiss != null) {
        float dw =
            Math.max(MIN_HIT, measure.advance(modal.dismiss.labelText) + BUTTON_PAD * 2f * uiScale);
        float dh = Math.max(MIN_HIT, 48f * uiScale);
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

  private float measureHBoxHeight(SessionHBox box) {
    float h = MIN_HIT;
    for (SessionRoot child : box.children) {
      if (child instanceof SessionButton) {
        h = Math.max(h, buttonHeight((SessionButton) child));
      } else if (child instanceof SessionLabel) {
        h = Math.max(h, labelHeight((SessionLabel) child));
      } else if (child instanceof SessionVBox) {
        h = Math.max(h, measureVBoxHeight((SessionVBox) child));
      } else if (child instanceof SessionHBox) {
        h = Math.max(h, measureHBoxHeight((SessionHBox) child));
      }
    }
    return h;
  }

  private float measureVBoxHeight(SessionVBox box) {
    float gap = CHILD_GAP * uiScale;
    float height = 0f;
    boolean any = false;
    for (SessionRoot child : box.children) {
      if (any) {
        height += gap;
      }
      if (child instanceof SessionButton) {
        height += buttonHeight((SessionButton) child);
      } else if (child instanceof SessionLabel) {
        height += labelHeight((SessionLabel) child);
      } else if (child instanceof SessionHBox) {
        height += measureHBoxHeight((SessionHBox) child);
      } else if (child instanceof SessionVBox) {
        height += measureVBoxHeight((SessionVBox) child);
      }
      any = true;
    }
    return height;
  }

  private float buttonHeight(SessionButton button) {
    return Math.max(MIN_HIT, measure.lineHeight() * uiScale + BUTTON_PAD * uiScale);
  }

  private float buttonWidth(SessionButton button) {
    float textW = measure.advance(button.labelText) + BUTTON_PAD * 2f * uiScale;
    return Math.max(MIN_HIT, textW);
  }

  private float labelHeight(SessionLabel label) {
    return Math.max(MIN_HIT, measure.lineHeight() * uiScale);
  }

  private float labelWidth(SessionLabel label) {
    return Math.max(MIN_HIT, measure.advance(label.text) + BUTTON_PAD * uiScale);
  }

  private float layoutVBox(SessionVBox box, float x, float y, float maxW) {
    float cursor = y;
    float gap = CHILD_GAP * uiScale;
    float maxChildW = 0f;
    for (SessionRoot child : box.children) {
      if (child instanceof SessionButton) {
        SessionButton btn = (SessionButton) child;
        float bw = Math.min(maxW, buttonWidth(btn));
        float bh = buttonHeight(btn);
        bw = Math.max(MIN_HIT, bw);
        bh = Math.max(MIN_HIT, bh);
        btn.bounds = new UiBounds(x, cursor, bw, bh);
        recorder.onLayout(btn.id, btn.bounds.x, btn.bounds.y, btn.bounds.width, btn.bounds.height);
        maxChildW = Math.max(maxChildW, bw);
        cursor += bh + gap;
      } else if (child instanceof SessionLabel) {
        SessionLabel lbl = (SessionLabel) child;
        float lw = Math.min(maxW, labelWidth(lbl));
        float lh = labelHeight(lbl);
        lbl.bounds = new UiBounds(x, cursor, lw, lh);
        recorder.onLayout(lbl.id, lbl.bounds.x, lbl.bounds.y, lbl.bounds.width, lbl.bounds.height);
        maxChildW = Math.max(maxChildW, lw);
        cursor += lh + gap;
      } else if (child instanceof SessionHBox) {
        float after = layoutHBox((SessionHBox) child, x, cursor, maxW);
        SessionHBox nested = (SessionHBox) child;
        if (nested.bounds != null) {
          maxChildW = Math.max(maxChildW, nested.bounds.width);
        }
        cursor = after;
      } else if (child instanceof SessionVBox) {
        float after = layoutVBox((SessionVBox) child, x, cursor, maxW);
        SessionVBox nested = (SessionVBox) child;
        if (nested.bounds != null) {
          maxChildW = Math.max(maxChildW, nested.bounds.width);
        }
        cursor = after;
      }
    }
    if (!box.children.isEmpty()) {
      cursor -= gap;
    }
    float height = Math.max(0f, cursor - y);
    box.bounds = new UiBounds(x, y, Math.max(MIN_HIT, maxChildW), Math.max(0f, height));
    recorder.onLayout(box.id, box.bounds.x, box.bounds.y, box.bounds.width, box.bounds.height);
    return cursor + gap;
  }

  private float layoutHBox(SessionHBox box, float x, float y, float maxW) {
    float cursor = x;
    float gap = CHILD_GAP * uiScale;
    float rowH = measureHBoxHeight(box);
    for (SessionRoot child : box.children) {
      if (child instanceof SessionButton) {
        SessionButton btn = (SessionButton) child;
        float bw = buttonWidth(btn);
        float bh = Math.max(MIN_HIT, rowH);
        bw = Math.max(MIN_HIT, bw);
        btn.bounds = new UiBounds(cursor, y, bw, bh);
        recorder.onLayout(btn.id, btn.bounds.x, btn.bounds.y, btn.bounds.width, btn.bounds.height);
        cursor += bw + gap;
      } else if (child instanceof SessionLabel) {
        SessionLabel lbl = (SessionLabel) child;
        float lw = labelWidth(lbl);
        float lh = Math.max(MIN_HIT, rowH);
        lbl.bounds = new UiBounds(cursor, y, lw, lh);
        recorder.onLayout(lbl.id, lbl.bounds.x, lbl.bounds.y, lbl.bounds.width, lbl.bounds.height);
        cursor += lw + gap;
      } else if (child instanceof SessionVBox) {
        float nestedMaxW = Math.max(0f, maxW - (cursor - x));
        layoutVBox((SessionVBox) child, cursor, y, nestedMaxW);
        SessionVBox nested = (SessionVBox) child;
        float used = nested.bounds != null ? nested.bounds.width : 0f;
        cursor += used + gap;
      } else if (child instanceof SessionHBox) {
        float nestedMaxW = Math.max(0f, maxW - (cursor - x));
        layoutHBox((SessionHBox) child, cursor, y, nestedMaxW);
        SessionHBox nested = (SessionHBox) child;
        float used = nested.bounds != null ? nested.bounds.width : 0f;
        cursor += used + gap;
      }
    }
    if (!box.children.isEmpty()) {
      cursor -= gap;
    }
    float width = Math.max(0f, cursor - x);
    box.bounds = new UiBounds(x, y, width, rowH);
    recorder.onLayout(box.id, box.bounds.x, box.bounds.y, box.bounds.width, box.bounds.height);
    return y + rowH + gap;
  }

  private float layoutButton(SessionButton button, float x, float y) {
    float bw = buttonWidth(button);
    float bh = buttonHeight(button);
    button.bounds = new UiBounds(x, y, bw, bh);
    recorder.onLayout(
        button.id, button.bounds.x, button.bounds.y, button.bounds.width, button.bounds.height);
    return y + bh;
  }

  private float layoutLabel(SessionLabel label, float x, float y) {
    float lw = labelWidth(label);
    float lh = labelHeight(label);
    label.bounds = new UiBounds(x, y, lw, lh);
    recorder.onLayout(
        label.id, label.bounds.x, label.bounds.y, label.bounds.width, label.bounds.height);
    return y + lh;
  }

  UiHit hit(float x, float y) {
    if (!laidOut) {
      layout();
    }
    List<HitTarget> targets = collectHitTargets();
    for (int i = targets.size() - 1; i >= 0; i--) {
      HitTarget target = targets.get(i);
      UiBounds hitBounds = target.bounds.expandToMinSize(MIN_HIT);
      if (hitBounds.contains(x, y)) {
        boolean activated = target.activatable && target.enabled;
        if (target.button != null) {
          focusScope.focusButton(target.button);
        }
        recorder.onHit(target.id, activated);
        return new UiHit(target.id, activated);
      }
    }
    recorder.onHit(null, false);
    return UiHit.none();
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
    } else if (root instanceof SessionButton) {
      drawButton(draw2d, font, (SessionButton) root, flipH, isFocused((SessionButton) root));
    } else if (root instanceof SessionLabel) {
      drawLabel(draw2d, font, (SessionLabel) root, flipH);
    }
  }

  private boolean isFocused(SessionButton button) {
    return button.id.equals(focusScope.focusedId());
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
      drawButton(draw2d, font, modal.dismiss, flipH, isFocused(modal.dismiss));
    }
  }

  private void drawPanel(Draw2D draw2d, Font font, SessionPanel panel, float flipH) {
    if (panel.bounds == null) {
      return;
    }
    recorder.onDraw(UiLeafType.PANEL, panel.id);
    float x = panel.bounds.x;
    float y = toDrawY(panel.bounds, flipH);
    draw2d.setColor(theme.panelR, theme.panelG, theme.panelB, theme.panelA * 0.6f);
    UiGlyphs.beginFilled(draw2d);
    UiGlyphs.roundedPanel(draw2d, x, y, panel.bounds.width, panel.bounds.height, 6f);
    draw2d.end();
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
    font.drawString(button.labelText, tx, ty);
  }

  private void drawLabel(Draw2D draw2d, Font font, SessionLabel label, float flipH) {
    if (label.bounds == null) {
      return;
    }
    recorder.onDraw(UiLeafType.LABEL, label.id);
    float x = label.bounds.x;
    float y = toDrawY(label.bounds, flipH);
    font.drawString(label.text, x, y + label.bounds.height * 0.2f);
  }

  private static float toDrawY(UiBounds bounds, float viewportHeight) {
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
          out.add(new HitTarget(modal.id, modal.bounds, false, false, null));
          if (modal.dismiss != null && modal.dismiss.bounds != null) {
            out.add(
                new HitTarget(
                    modal.dismiss.id,
                    modal.dismiss.bounds,
                    modal.dismiss.enabled,
                    true,
                    modal.dismiss));
          }
        }
      }
    }
    return out;
  }

  private void collectHitTargets(SessionRoot root, List<HitTarget> out) {
    if (root instanceof SessionModal) {
      return;
    }
    if (root instanceof SessionVBox) {
      for (SessionRoot child : ((SessionVBox) root).children) {
        collectHitTargets(child, out);
      }
    } else if (root instanceof SessionHBox) {
      for (SessionRoot child : ((SessionHBox) root).children) {
        collectHitTargets(child, out);
      }
    } else if (root instanceof SessionButton) {
      SessionButton btn = (SessionButton) root;
      if (btn.bounds != null) {
        out.add(new HitTarget(btn.id, btn.bounds, btn.enabled, true, btn));
      }
    }
  }

  private static final class HitTarget {
    final String id;
    final UiBounds bounds;
    final boolean enabled;
    final boolean activatable;
    final SessionButton button;

    HitTarget(
        String id, UiBounds bounds, boolean enabled, boolean activatable, SessionButton button) {
      this.id = id;
      this.bounds = bounds;
      this.enabled = enabled;
      this.activatable = activatable;
      this.button = button;
    }
  }

  abstract static class SessionRoot implements UiNode {
    final String id;
    UiBounds bounds;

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
    public boolean enabled() {
      return enabled;
    }
  }

  final class SessionLabel extends SessionRoot implements Label {
    private String text;
    /** Opaque localization key when key-bound; {@code null} for literal factories. */
    private final String localizationKey;
    SessionRoot parentContainer;

    SessionLabel(String id, String text, String localizationKey) {
      super(id);
      this.text = text;
      this.localizationKey = localizationKey;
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
  }

  final class SessionPanel extends SessionRoot implements Panel {
    final List<SessionLabel> labels = new ArrayList<SessionLabel>();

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
  }

  final class SessionVBox extends SessionRoot implements VBox {
    final List<SessionRoot> children = new ArrayList<SessionRoot>();
    SessionRoot parentContainer;

    SessionVBox(String id) {
      super(id);
    }

    @Override
    public VBox add(UiNode child) {
      addChild(this, children, child);
      return this;
    }

    List<SessionButton> buttonsInChildOrder() {
      List<SessionButton> out = new ArrayList<SessionButton>();
      for (SessionRoot child : children) {
        if (child instanceof SessionButton) {
          out.add((SessionButton) child);
        }
      }
      return out;
    }
  }

  final class SessionHBox extends SessionRoot implements HBox {
    final List<SessionRoot> children = new ArrayList<SessionRoot>();
    SessionRoot parentContainer;

    SessionHBox(String id) {
      super(id);
    }

    @Override
    public HBox add(UiNode child) {
      addChild(this, children, child);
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
  }

  final class SessionFocusScope implements FocusScope {
    private final List<SessionButton> ring = new ArrayList<SessionButton>();
    private int index = -1;

    void reset() {
      ring.clear();
      index = -1;
    }

    void focusButton(SessionButton button) {
      if (button == null) {
        return;
      }
      int at = ring.indexOf(button);
      if (at < 0) {
        ring.add(button);
        at = ring.size() - 1;
      }
      if (index != at) {
        index = at;
        recorder.onFocus(button.id);
      } else if (index < 0) {
        index = at;
        recorder.onFocus(button.id);
      }
    }

    @Override
    public void add(Focusable focusable) {
      if (focusable instanceof SessionButton) {
        SessionButton sb = (SessionButton) focusable;
        if (!ring.contains(sb)) {
          ring.add(sb);
          if (index < 0) {
            index = 0;
            recorder.onFocus(sb.id);
          }
        }
      }
    }

    @Override
    public void focusNext() {
      if (ring.isEmpty()) {
        return;
      }
      index = (index + 1) % ring.size();
      recorder.onFocus(ring.get(index).id);
    }

    @Override
    public void focusPrev() {
      if (ring.isEmpty()) {
        return;
      }
      index = (index - 1 + ring.size()) % ring.size();
      recorder.onFocus(ring.get(index).id);
    }

    @Override
    public void focusUp() {
      if (!moveInVBox(-1)) {
        focusPrev();
      }
    }

    @Override
    public void focusDown() {
      if (!moveInVBox(1)) {
        focusNext();
      }
    }

    private boolean moveInVBox(int delta) {
      if (ring.isEmpty() || index < 0) {
        return false;
      }
      SessionButton focused = ring.get(index);
      if (!(focused.parentContainer instanceof SessionVBox)) {
        return false;
      }
      SessionVBox box = (SessionVBox) focused.parentContainer;
      List<SessionButton> siblings = box.buttonsInChildOrder();
      List<SessionButton> inRing = new ArrayList<SessionButton>();
      for (SessionButton sibling : siblings) {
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
      int next = (pos + delta + inRing.size()) % inRing.size();
      SessionButton target = inRing.get(next);
      index = ring.indexOf(target);
      recorder.onFocus(target.id);
      return true;
    }

    @Override
    public UiHit activateFocused() {
      if (ring.isEmpty() || index < 0) {
        return UiHit.none();
      }
      SessionButton focused = ring.get(index);
      if (focused.enabled) {
        recorder.onActivate(focused.id);
        return new UiHit(focused.id, true);
      }
      return new UiHit(focused.id, false);
    }

    @Override
    public String focusedId() {
      if (ring.isEmpty() || index < 0) {
        return null;
      }
      return ring.get(index).id;
    }
  }
}
