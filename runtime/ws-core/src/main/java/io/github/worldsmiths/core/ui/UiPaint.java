package io.github.worldsmiths.core.ui;

import io.github.worldsmiths.core.Draw2D;
import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.Font;
import java.util.List;
import java.util.Objects;

/** Paints the laid-out tree through Draw2D and Font. Shared by Fake and production sessions. */
final class UiPaint {

  private final UiSession session;

  UiPaint(UiSession session) {
    this.session = session;
  }

  void draw(Draw2D draw2d, Font font) {
    if (!session.laidOut) {
      session.layout();
    } else {
      session.requireKnownVariations();
    }
    Objects.requireNonNull(draw2d, "draw2d");
    Objects.requireNonNull(font, "font");
    draw2d.setOrtho2D(0f, 0f, session.viewportWidth, session.viewportHeight);
    float flip = session.viewportHeight;

    for (UiSession.SessionRoot root : session.roots) {
      if (root.visible) {
        drawNode(draw2d, font, root, flip);
      }
    }
    for (UiSession.SessionRoot root : session.roots) {
      if (root.visible && root instanceof UiSession.SessionModal) {
        drawModal(draw2d, font, (UiSession.SessionModal) root, flip);
      }
    }
    if (session.openDropdown != null && session.openDropdown.open) {
      drawDropdownPopup(draw2d, font, session.openDropdown, flip);
    }
    if (session.input != null) {
      session.tickHover(session.input);
    } else {
      session.resolveTooltip();
    }
    drawTooltip(draw2d, font, flip);
  }

  void drawNode(Draw2D draw2d, Font font, UiSession.SessionRoot root, float flipH) {
    if (root == null || !root.visible) {
      return;
    }
    if (root instanceof UiSession.SessionModal) {
      return;
    }
    if (root instanceof UiSession.SessionPanel) {
      drawPanel(draw2d, font, (UiSession.SessionPanel) root, flipH);
    } else if (root instanceof UiSession.SessionVBox) {
      for (UiSession.SessionRoot child : ((UiSession.SessionVBox) root).children) {
        drawNode(draw2d, font, child, flipH);
      }
    } else if (root instanceof UiSession.SessionHBox) {
      for (UiSession.SessionRoot child : ((UiSession.SessionHBox) root).children) {
        drawNode(draw2d, font, child, flipH);
      }
    } else if (root instanceof UiSession.SessionGrid) {
      for (UiSession.SessionRoot child : ((UiSession.SessionGrid) root).children) {
        drawNode(draw2d, font, child, flipH);
      }
    } else if (root instanceof UiSession.SessionButton) {
      drawButton(draw2d, font, (UiSession.SessionButton) root, flipH, isFocused(root.id));
    } else if (root instanceof UiSession.SessionLabel) {
      drawLabel(draw2d, font, (UiSession.SessionLabel) root, flipH);
    } else if (root instanceof UiSession.SessionToggle) {
      drawToggle(draw2d, (UiSession.SessionToggle) root, flipH, isFocused(root.id));
    } else if (root instanceof UiSession.SessionSlider) {
      drawSlider(draw2d, (UiSession.SessionSlider) root, flipH, isFocused(root.id));
    } else if (root instanceof UiSession.SessionTextField) {
      drawTextField(draw2d, font, (UiSession.SessionTextField) root, flipH, isFocused(root.id));
    } else if (root instanceof UiSession.SessionProgressBar) {
      drawProgress(draw2d, (UiSession.SessionProgressBar) root, flipH);
    } else if (root instanceof UiSession.SessionImage) {
      drawImage(draw2d, (UiSession.SessionImage) root, flipH);
    } else if (root instanceof UiSession.SessionColorRect) {
      drawColorRect(draw2d, (UiSession.SessionColorRect) root, flipH);
    } else if (root instanceof UiSession.SessionCheckBox) {
      drawCheckBox(draw2d, font, (UiSession.SessionCheckBox) root, flipH, isFocused(root.id));
    } else if (root instanceof UiSession.SessionRadioGroup) {
      for (UiSession.SessionRadio child : ((UiSession.SessionRadioGroup) root).radios) {
        drawRadio(draw2d, font, child, flipH, isFocused(child.id));
      }
    } else if (root instanceof UiSession.SessionDropdown) {
      drawDropdown(draw2d, font, (UiSession.SessionDropdown) root, flipH, isFocused(root.id));
    } else if (root instanceof UiSession.SessionList) {
      drawList(draw2d, font, (UiSession.SessionList) root, flipH);
    } else if (root instanceof UiSession.SessionTabs) {
      drawTabs(draw2d, font, (UiSession.SessionTabs) root, flipH);
    } else if (root instanceof UiSession.SessionRadio) {
      drawRadio(draw2d, font, (UiSession.SessionRadio) root, flipH, isFocused(root.id));
    } else if (root instanceof UiSession.SessionScroll) {
      drawScroll(draw2d, font, (UiSession.SessionScroll) root, flipH);
    } else if (root instanceof UiSession.SessionSpacer) {
      return;
    } else if (root instanceof UiSession.SessionModal) {
      throw new EngineException("nested Modal is not allowed");
    } else {
      throw UiSession.unknownChild(root);
    }
  }

  void drawScroll(Draw2D draw2d, Font font, UiSession.SessionScroll scroll, float flipH) {
    if (scroll.bounds == null) {
      return;
    }
    session.recorder.onDraw(UiLeafType.SCROLL, scroll.id);
    float x = scroll.bounds.x;
    float y = toDrawY(scroll.bounds, flipH);
    float w = scroll.bounds.width;
    float h = scroll.bounds.height;
    draw2d.setColor(session.theme.scrollTrackR, session.theme.scrollTrackG, session.theme.scrollTrackB, session.theme.scrollTrackA);
    UiGlyphs.beginFilled(draw2d);
    UiGlyphs.roundedPanel(draw2d, x, y, w, h, 4f);
    draw2d.end();
    draw2d.pushScissor(x, y, w, h);
    if (scroll.child != null) {
      drawNode(draw2d, font, scroll.child, flipH);
    }
    draw2d.popScissor();
  }

  boolean isFocused(String id) {
    return id.equals(session.focusScope.focusedId());
  }

  void drawModal(Draw2D draw2d, Font font, UiSession.SessionModal modal, float flipH) {
    if (modal.bounds == null) {
      return;
    }
    session.recorder.onDraw(UiLeafType.MODAL, modal.id);
    draw2d.setColor(0f, 0f, 0f, 0.45f);
    UiGlyphs.beginFilled(draw2d);
    draw2d.rect(0f, 0f, session.viewportWidth, session.viewportHeight);
    draw2d.end();
    float x = modal.bounds.x;
    float y = toDrawY(modal.bounds, flipH);
    draw2d.setColor(session.theme.panelR, session.theme.panelG, session.theme.panelB, session.theme.panelA);
    UiGlyphs.beginFilled(draw2d);
    UiGlyphs.roundedPanel(draw2d, x, y, modal.bounds.width, modal.bounds.height, 8f);
    draw2d.end();
    for (UiSession.SessionRoot child : modal.children) {
      drawNode(draw2d, font, child, flipH);
    }
    if (modal.dismiss != null && modal.dismiss.bounds != null) {
      drawButton(draw2d, font, modal.dismiss, flipH, isFocused(modal.dismiss.id));
    }
  }

  void drawPanel(Draw2D draw2d, Font font, UiSession.SessionPanel panel, float flipH) {
    if (panel.bounds == null) {
      return;
    }
    float x = panel.bounds.x;
    float y = toDrawY(panel.bounds, flipH);
    if (session.theme.hasPanelNine()) {
      // Resolve/paint before DRAW_PANEL so a missing skin fails closed with no successful draw.
      draw2d.setColor(1f, 1f, 1f, 1f);
      draw2d.nineSlice(
          session.theme.panelNinePath,
          x,
          y,
          panel.bounds.width,
          panel.bounds.height,
          session.theme.panelNineLeft,
          session.theme.panelNineRight,
          session.theme.panelNineTop,
          session.theme.panelNineBottom);
      session.recorder.onDraw(UiLeafType.PANEL, panel.id);
    } else {
      session.recorder.onDraw(UiLeafType.PANEL, panel.id);
      draw2d.setColor(session.theme.panelR, session.theme.panelG, session.theme.panelB, session.theme.panelA * 0.6f);
      UiGlyphs.beginFilled(draw2d);
      UiGlyphs.roundedPanel(draw2d, x, y, panel.bounds.width, panel.bounds.height, 6f);
      draw2d.end();
    }
    for (UiSession.SessionRoot child : panel.children) {
      drawNode(draw2d, font, child, flipH);
    }
  }

  void drawButton(
      Draw2D draw2d, Font font, UiSession.SessionButton button, float flipH, boolean focused) {
    if (button.bounds == null) {
      return;
    }
    session.theme.requireButtonVariation(button.variation);
    session.recorder.onDraw(UiLeafType.BUTTON, button.id);
    float x = button.bounds.x;
    float y = toDrawY(button.bounds, flipH);
    float fillR;
    float fillG;
    float fillB;
    float fillA;
    Theme.ButtonVariation variation = session.theme.buttonVariation(button.variation);
    if (button.selected) {
      if (variation != null) {
        fillR = variation.selectedR;
        fillG = variation.selectedG;
        fillB = variation.selectedB;
        fillA = variation.selectedA;
      } else {
        fillR = session.theme.selectedR;
        fillG = session.theme.selectedG;
        fillB = session.theme.selectedB;
        fillA = session.theme.selectedA;
      }
    } else if (variation != null) {
      fillR = variation.fillR;
      fillG = variation.fillG;
      fillB = variation.fillB;
      fillA = variation.fillA;
    } else {
      fillR = session.theme.buttonR;
      fillG = session.theme.buttonG;
      fillB = session.theme.buttonB;
      fillA = session.theme.buttonA;
    }
    float alpha = button.enabled ? fillA : fillA * 0.4f;
    boolean pressed = session.pointerPressed && button.id.equals(session.hoverId);
    boolean hovered = button.id.equals(session.hoverId);
    if (pressed) {
      draw2d.setColor(
          session.theme.pressedR, session.theme.pressedG, session.theme.pressedB, session.theme.pressedA * (button.enabled ? 1f : 0.4f));
    } else if (hovered) {
      draw2d.setColor(
          session.theme.hoverR, session.theme.hoverG, session.theme.hoverB, session.theme.hoverA * (button.enabled ? 1f : 0.4f));
    } else {
      draw2d.setColor(fillR, fillG, fillB, alpha);
    }
    UiGlyphs.beginFilled(draw2d);
    UiGlyphs.roundedPanel(draw2d, x, y, button.bounds.width, button.bounds.height, 6f);
    draw2d.end();
    if (focused) {
      draw2d.setColor(session.theme.focusR, session.theme.focusG, session.theme.focusB, session.theme.focusA);
      UiGlyphs.beginLine(draw2d);
      float pad = 2f;
      draw2d.rect(
          x - pad,
          y - pad,
          button.bounds.width + 2f * pad,
          button.bounds.height + 2f * pad);
      draw2d.end();
    }
    float tx = x + UiSession.BUTTON_PAD * 0.5f;
    float sizePx = session.layout.textSizePx(button.role);
    float ty = fontTopCentered(y, button.bounds.height, sizePx);
    if (button.hasIcon()) {
      button.resolveIcon();
      float iconSize = UiSession.BUTTON_ICON * session.uiScale;
      float iconX = x + UiSession.BUTTON_PAD * 0.5f;
      float iconY = y + (button.bounds.height - iconSize) * 0.5f;
      draw2d.setColor(button.iconTintR, button.iconTintG, button.iconTintB, button.iconTintA);
      draw2d.texturedRect(button.iconPath, iconX, iconY, iconSize, iconSize);
      tx = iconX + iconSize + UiSession.BUTTON_PAD * 0.5f;
    }
    font.setColor(1f, 1f, 1f, 1f);
    if (button.ellipsize) {
      float contentW = Math.max(0f, button.bounds.width - UiSession.BUTTON_PAD * 2f * session.uiScale);
      font.drawString(button.labelText, tx, ty, sizePx, contentW);
    } else {
      font.drawString(button.labelText, tx, ty, sizePx);
    }
  }

  void drawLabel(Draw2D draw2d, Font font, UiSession.SessionLabel label, float flipH) {
    if (label.bounds == null) {
      return;
    }
    session.theme.requireLabelVariation(label.variation);
    session.recorder.onDraw(UiLeafType.LABEL, label.id);
    float x = label.bounds.x;
    float y = toDrawY(label.bounds, flipH);
    Theme.LabelVariation skin = session.theme.labelVariation(label.variation);
    boolean paintFill = label.fillSet || skin != null;
    if (paintFill) {
      float fr = label.fillSet ? label.fillR : skin.fillR;
      float fg = label.fillSet ? label.fillG : skin.fillG;
      float fb = label.fillSet ? label.fillB : skin.fillB;
      float fa = label.fillSet ? label.fillA : skin.fillA;
      draw2d.setColor(fr, fg, fb, fa);
      UiGlyphs.beginFilled(draw2d);
      draw2d.rect(x, y, label.bounds.width, label.bounds.height);
      draw2d.end();
    }
    if (label.colorSet) {
      font.setColor(label.colorR, label.colorG, label.colorB, label.colorA);
    } else if (skin != null) {
      font.setColor(skin.colorR, skin.colorG, skin.colorB, skin.colorA);
    } else {
      font.setColor(1f, 1f, 1f, 1f);
    }
    float sizePx = session.layout.textSizePx(label.role);
    // Font.drawString Y is the top of the text in Draw2D space (after the kit Y-flip).
    float drawY = y + label.bounds.height;
    if (label.wrap) {
      float contentW = Math.max(0f, label.bounds.width - UiSession.BUTTON_PAD * session.uiScale);
      List<String> lines = session.layout.wrapLines(label.text, label.role, contentW);
      String painted = UiLayout.joinLines(lines);
      font.drawString(painted, x, drawY, sizePx);
      font.setColor(1f, 1f, 1f, 1f);
      return;
    }
    if (label.ellipsize) {
      float contentW = Math.max(0f, label.bounds.width - UiSession.BUTTON_PAD * session.uiScale);
      font.drawString(label.text, x, drawY, sizePx, contentW);
    } else {
      font.drawString(label.text, x, drawY, sizePx);
    }
    font.setColor(1f, 1f, 1f, 1f);
  }

  void drawToggle(Draw2D draw2d, UiSession.SessionToggle toggle, float flipH, boolean focused) {
    if (toggle.bounds == null) {
      return;
    }
    session.recorder.onDraw(UiLeafType.TOGGLE, toggle.id);
    float x = toggle.bounds.x;
    float y = toDrawY(toggle.bounds, flipH);
    float alpha = toggle.enabled ? 1f : 0.4f;
    if (toggle.checked) {
      draw2d.setColor(
          session.theme.toggleOnR, session.theme.toggleOnG, session.theme.toggleOnB, session.theme.toggleOnA * alpha);
    } else {
      draw2d.setColor(
          session.theme.toggleOffR, session.theme.toggleOffG, session.theme.toggleOffB, session.theme.toggleOffA * alpha);
    }
    UiGlyphs.beginFilled(draw2d);
    UiGlyphs.roundedPanel(draw2d, x, y, toggle.bounds.width, toggle.bounds.height, 12f);
    float knob = Math.min(toggle.bounds.height - 8f, toggle.bounds.width * 0.4f);
    float kx =
        toggle.checked
            ? x + toggle.bounds.width - knob - 4f
            : x + 4f;
    float ky = y + (toggle.bounds.height - knob) * 0.5f;
    draw2d.setColor(session.theme.sliderThumbR, session.theme.sliderThumbG, session.theme.sliderThumbB, alpha);
    UiGlyphs.roundedPanel(draw2d, kx, ky, knob, knob, knob * 0.5f);
    draw2d.end();
    if (focused) {
      draw2d.setColor(session.theme.focusR, session.theme.focusG, session.theme.focusB, session.theme.focusA);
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

  void drawTextField(
      Draw2D draw2d, Font font, UiSession.SessionTextField field, float flipH, boolean focused) {
    if (field.bounds == null) {
      return;
    }
    session.recorder.onDraw(UiLeafType.TEXTFIELD, field.id);
    float x = field.bounds.x;
    float y = toDrawY(field.bounds, flipH);
    float alpha = field.enabled ? 1f : 0.4f;
    draw2d.setColor(
        session.theme.fieldFillR, session.theme.fieldFillG, session.theme.fieldFillB, session.theme.fieldFillA * alpha);
    UiGlyphs.beginFilled(draw2d);
    UiGlyphs.roundedPanel(draw2d, x, y, field.bounds.width, field.bounds.height, 6f);
    draw2d.end();
    float pad = UiSession.BUTTON_PAD * 0.5f * session.uiScale;
    float tx = x + pad;
    float sizePx = session.layout.textSizePx(TextStyle.Role.BODY);
    float ty = fontTopCentered(y, field.bounds.height, sizePx);
    boolean empty = field.text == null || field.text.isEmpty();
    String painted = empty ? field.placeholder : field.text;
    float contentW = Math.max(0f, field.bounds.width - pad * 2f);
    if (focused && field.enabled) {
      field.keepCaretVisible();
    }
    float textX = focused && !empty ? tx - field.scrollX : tx;
    if (painted != null && !painted.isEmpty()) {
      font.setColor(1f, 1f, 1f, 1f);
      if (empty) {
        draw2d.setColor(
            session.theme.fieldPlaceholderR,
            session.theme.fieldPlaceholderG,
            session.theme.fieldPlaceholderB,
            session.theme.fieldPlaceholderA * alpha);
      }
      if (focused && !empty) {
        draw2d.pushScissor(tx, y, contentW, field.bounds.height);
        font.drawString(painted, textX, ty, sizePx);
        draw2d.popScissor();
      } else {
        font.drawString(painted, tx, ty, sizePx, contentW);
      }
    }
    if (focused && field.enabled && caretBlinkVisible()) {
      String before = field.text.substring(0, Math.min(field.caret, field.text.length()));
      float caretX = tx - field.scrollX + session.measure.advance(before, TextStyle.Role.BODY);
      float caretH = Math.max(12f, field.bounds.height * 0.6f);
      float caretY = y + (field.bounds.height - caretH) * 0.5f;
      draw2d.setColor(
          session.theme.fieldCaretR, session.theme.fieldCaretG, session.theme.fieldCaretB, session.theme.fieldCaretA * alpha);
      UiGlyphs.beginFilled(draw2d);
      UiGlyphs.roundedPanel(draw2d, caretX, caretY, Math.max(2f, 2f * session.uiScale), caretH, 1f);
      draw2d.end();
    }
    if (focused) {
      draw2d.setColor(session.theme.focusR, session.theme.focusG, session.theme.focusB, session.theme.focusA);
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
  boolean caretBlinkVisible() {
    double seconds;
    if (session.clock != null) {
      seconds = session.clock.total();
    } else {
      seconds = System.currentTimeMillis() / 1000.0;
    }
    return ((long) (seconds * 2.0) & 1L) == 0L;
  }

  void drawSlider(Draw2D draw2d, UiSession.SessionSlider slider, float flipH, boolean focused) {
    if (slider.bounds == null) {
      return;
    }
    session.recorder.onDraw(UiLeafType.SLIDER, slider.id);
    float x = slider.bounds.x;
    float y = toDrawY(slider.bounds, flipH);
    float alpha = slider.enabled ? 1f : 0.4f;
    float trackH = Math.max(6f, slider.bounds.height * 0.2f);
    float trackY = y + (slider.bounds.height - trackH) * 0.5f;
    draw2d.setColor(
        session.theme.sliderTrackR, session.theme.sliderTrackG, session.theme.sliderTrackB, session.theme.sliderTrackA * alpha);
    UiGlyphs.beginFilled(draw2d);
    UiGlyphs.roundedPanel(draw2d, x, trackY, slider.bounds.width, trackH, 3f);
    float t = slider.normalized();
    float fillW = Math.max(0f, slider.bounds.width * t);
    draw2d.setColor(
        session.theme.sliderFillR, session.theme.sliderFillG, session.theme.sliderFillB, session.theme.sliderFillA * alpha);
    UiGlyphs.roundedPanel(draw2d, x, trackY, fillW, trackH, 3f);
    float thumb = Math.min(slider.bounds.height * 0.7f, 24f * session.uiScale);
    float tx = x + fillW - thumb * 0.5f;
    float ty = y + (slider.bounds.height - thumb) * 0.5f;
    draw2d.setColor(
        session.theme.sliderThumbR, session.theme.sliderThumbG, session.theme.sliderThumbB, session.theme.sliderThumbA * alpha);
    UiGlyphs.roundedPanel(draw2d, tx, ty, thumb, thumb, thumb * 0.5f);
    draw2d.end();
    if (focused) {
      draw2d.setColor(session.theme.focusR, session.theme.focusG, session.theme.focusB, session.theme.focusA);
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

  void drawImage(Draw2D draw2d, UiSession.SessionImage image, float flipH) {
    image.requireSize();
    image.resolvePath();
    if (image.bounds == null) {
      return;
    }
    float x = image.bounds.x;
    float y = toDrawY(image.bounds, flipH);
    draw2d.setColor(image.tintR, image.tintG, image.tintB, image.tintA);
    draw2d.texturedRect(image.path, x, y, image.bounds.width, image.bounds.height);
    session.recorder.onDraw(UiLeafType.IMAGE, image.id);
  }

  void drawColorRect(Draw2D draw2d, UiSession.SessionColorRect fill, float flipH) {
    fill.requireLayoutSize();
    if (fill.bounds == null) {
      return;
    }
    float x = fill.bounds.x;
    float y = toDrawY(fill.bounds, flipH);
    draw2d.setColor(fill.r, fill.g, fill.b, fill.a);
    UiGlyphs.beginFilled(draw2d);
    if (fill.shape == ColorRect.Shape.CIRCLE) {
      UiGlyphs.filledDisk(
          draw2d,
          x + fill.bounds.width * 0.5f,
          y + fill.bounds.height * 0.5f,
          Math.min(fill.bounds.width, fill.bounds.height) * 0.5f);
    } else {
      draw2d.rect(x, y, fill.bounds.width, fill.bounds.height);
    }
    draw2d.end();
    session.recorder.onDraw(UiLeafType.COLOR_RECT, fill.id);
  }

  void drawProgress(Draw2D draw2d, UiSession.SessionProgressBar progress, float flipH) {
    if (progress.bounds == null) {
      return;
    }
    session.recorder.onDraw(UiLeafType.PROGRESS, progress.id);
    float x = progress.bounds.x;
    float y = toDrawY(progress.bounds, flipH);
    float trackH = Math.max(8f, progress.bounds.height * 0.35f);
    float trackY = y + (progress.bounds.height - trackH) * 0.5f;
    draw2d.setColor(
        session.theme.progressTrackR,
        session.theme.progressTrackG,
        session.theme.progressTrackB,
        session.theme.progressTrackA);
    UiGlyphs.beginFilled(draw2d);
    UiGlyphs.roundedPanel(draw2d, x, trackY, progress.bounds.width, trackH, 4f);
    float t = progress.normalized();
    float fillW = Math.max(0f, progress.bounds.width * t);
    draw2d.setColor(
        session.theme.progressFillR, session.theme.progressFillG, session.theme.progressFillB, session.theme.progressFillA);
    UiGlyphs.roundedPanel(draw2d, x, trackY, fillW, trackH, 4f);
    draw2d.end();
  }

  void drawCheckBox(
      Draw2D draw2d, Font font, UiSession.SessionCheckBox checkBox, float flipH, boolean focused) {
    if (checkBox.bounds == null) {
      return;
    }
    session.recorder.onDraw(UiLeafType.CHECKBOX, checkBox.id);
    float x = checkBox.bounds.x;
    float y = toDrawY(checkBox.bounds, flipH);
    float alpha = checkBox.enabled ? 1f : 0.4f;
    float box = Math.min(24f * session.uiScale, checkBox.bounds.height - 8f * session.uiScale);
    box = Math.max(12f * session.uiScale, box);
    float bx = x + 4f * session.uiScale;
    float by = y + (checkBox.bounds.height - box) * 0.5f;
    draw2d.setColor(
        session.theme.checkboxBoxR, session.theme.checkboxBoxG, session.theme.checkboxBoxB, session.theme.checkboxBoxA * alpha);
    UiGlyphs.beginFilled(draw2d);
    UiGlyphs.roundedPanel(draw2d, bx, by, box, box, 3f);
    if (checkBox.checked) {
      float inset = box * 0.22f;
      draw2d.setColor(
          session.theme.checkboxMarkR,
          session.theme.checkboxMarkG,
          session.theme.checkboxMarkB,
          session.theme.checkboxMarkA * alpha);
      UiGlyphs.roundedPanel(
          draw2d, bx + inset, by + inset, box - 2f * inset, box - 2f * inset, 2f);
    }
    draw2d.end();
    if (font != null && checkBox.labelText != null && !checkBox.labelText.isEmpty()) {
      float sizePx = session.layout.textSizePx(TextStyle.Role.BODY);
      float textX = bx + box + UiSession.CHILD_GAP * session.uiScale;
      float textY = y + (checkBox.bounds.height + sizePx) * 0.5f;
      draw2d.setColor(1f, 1f, 1f, alpha);
      font.setColor(1f, 1f, 1f, alpha);
      font.drawString(checkBox.labelText, textX, textY, sizePx);
    }
    if (focused) {
      draw2d.setColor(session.theme.focusR, session.theme.focusG, session.theme.focusB, session.theme.focusA);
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

  void drawRadio(
      Draw2D draw2d, Font font, UiSession.SessionRadio radio, float flipH, boolean focused) {
    if (radio.bounds == null) {
      return;
    }
    session.theme.requireRadioVariation(radio.variation);
    session.recorder.onDraw(UiLeafType.RADIO, radio.id);
    float x = radio.bounds.x;
    float y = toDrawY(radio.bounds, flipH);
    float alpha = radio.enabled ? 1f : 0.4f;
    Theme.RadioVariation chip = session.theme.radioVariation(radio.variation);
    if (chip != null) {
      if (radio.selected) {
        draw2d.setColor(chip.selectedR, chip.selectedG, chip.selectedB, chip.selectedA * alpha);
      } else {
        draw2d.setColor(chip.fillR, chip.fillG, chip.fillB, chip.fillA * alpha);
      }
      UiGlyphs.beginFilled(draw2d);
      UiGlyphs.roundedPanel(
          draw2d, x, y, radio.bounds.width, radio.bounds.height, radio.bounds.height * 0.5f);
      draw2d.end();
      if (font != null && radio.labelText != null && !radio.labelText.isEmpty()) {
        float sizePx = session.layout.textSizePx(TextStyle.Role.BODY);
        float textW = session.measure.advance(radio.labelText, TextStyle.Role.BODY);
        float textX = x + (radio.bounds.width - textW) * 0.5f;
        float textY = y + (radio.bounds.height + sizePx) * 0.5f;
        draw2d.setColor(1f, 1f, 1f, alpha);
        font.setColor(1f, 1f, 1f, alpha);
        font.drawString(radio.labelText, textX, textY, sizePx);
      }
      if (focused) {
        draw2d.setColor(session.theme.focusR, session.theme.focusG, session.theme.focusB, session.theme.focusA);
        UiGlyphs.beginLine(draw2d);
        float pad = 2f;
        draw2d.rect(
            x - pad, y - pad, radio.bounds.width + 2f * pad, radio.bounds.height + 2f * pad);
        draw2d.end();
      }
      return;
    }
    float box = Math.min(24f * session.uiScale, radio.bounds.height - 8f * session.uiScale);
    box = Math.max(12f * session.uiScale, box);
    float bx = x + 4f * session.uiScale;
    float by = y + (radio.bounds.height - box) * 0.5f;
    // Radio chrome reuses checkbox Theme roles (ring / selected dot).
    draw2d.setColor(
        session.theme.checkboxBoxR, session.theme.checkboxBoxG, session.theme.checkboxBoxB, session.theme.checkboxBoxA * alpha);
    UiGlyphs.beginFilled(draw2d);
    UiGlyphs.roundedPanel(draw2d, bx, by, box, box, box * 0.5f);
    if (radio.selected) {
      float inset = box * 0.28f;
      draw2d.setColor(
          session.theme.checkboxMarkR,
          session.theme.checkboxMarkG,
          session.theme.checkboxMarkB,
          session.theme.checkboxMarkA * alpha);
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
      float sizePx = session.layout.textSizePx(TextStyle.Role.BODY);
      float textX = bx + box + UiSession.CHILD_GAP * session.uiScale;
      float textY = y + (radio.bounds.height + sizePx) * 0.5f;
      draw2d.setColor(1f, 1f, 1f, alpha);
      font.setColor(1f, 1f, 1f, alpha);
      font.drawString(radio.labelText, textX, textY, sizePx);
    }
    if (focused) {
      draw2d.setColor(session.theme.focusR, session.theme.focusG, session.theme.focusB, session.theme.focusA);
      UiGlyphs.beginLine(draw2d);
      float pad = 2f;
      draw2d.rect(
          x - pad, y - pad, radio.bounds.width + 2f * pad, radio.bounds.height + 2f * pad);
      draw2d.end();
    }
  }

  void drawDropdown(
      Draw2D draw2d, Font font, UiSession.SessionDropdown dropdown, float flipH, boolean focused) {
    if (dropdown.bounds == null) {
      return;
    }
    session.recorder.onDraw(UiLeafType.DROPDOWN, dropdown.id);
    float x = dropdown.bounds.x;
    float y = toDrawY(dropdown.bounds, flipH);
    float alpha = dropdown.enabled ? session.theme.buttonA : session.theme.buttonA * 0.4f;
    draw2d.setColor(session.theme.buttonR, session.theme.buttonG, session.theme.buttonB, alpha);
    UiGlyphs.beginFilled(draw2d);
    UiGlyphs.roundedPanel(draw2d, x, y, dropdown.bounds.width, dropdown.bounds.height, 6f);
    draw2d.end();
    if (focused) {
      draw2d.setColor(session.theme.focusR, session.theme.focusG, session.theme.focusB, session.theme.focusA);
      UiGlyphs.beginLine(draw2d);
      float pad = 2f;
      draw2d.rect(
          x - pad,
          y - pad,
          dropdown.bounds.width + 2f * pad,
          dropdown.bounds.height + 2f * pad);
      draw2d.end();
    }
    String label = dropdown.selected();
    if (label != null && !label.isEmpty()) {
      float tx = x + UiSession.BUTTON_PAD * 0.5f;
      float sizePx = session.layout.textSizePx(TextStyle.Role.BODY);
      float ty = fontTopCentered(y, dropdown.bounds.height, sizePx);
      font.setColor(1f, 1f, 1f, 1f);
      font.drawString(label, tx, ty, sizePx);
    }
  }

  void drawDropdownPopup(
      Draw2D draw2d, Font font, UiSession.SessionDropdown dropdown, float flipH) {
    if (dropdown.popupBounds == null) {
      return;
    }
    float x = dropdown.popupBounds.x;
    float y = toDrawY(dropdown.popupBounds, flipH);
    draw2d.setColor(session.theme.panelR, session.theme.panelG, session.theme.panelB, session.theme.panelA);
    UiGlyphs.beginFilled(draw2d);
    UiGlyphs.roundedPanel(draw2d, x, y, dropdown.popupBounds.width, dropdown.popupBounds.height, 6f);
    draw2d.end();
    draw2d.pushScissor(x, y, dropdown.popupBounds.width, dropdown.popupBounds.height);
    for (UiSession.SessionDropdownItem item : dropdown.items) {
      if (item.bounds == null || !item.visible) {
        continue;
      }
      float ix = item.bounds.x;
      float iy = toDrawY(item.bounds, flipH);
      if (item.id.equals(dropdown.selectedId) || isFocused(item.id)) {
        draw2d.setColor(session.theme.buttonR, session.theme.buttonG, session.theme.buttonB, 0.85f);
        UiGlyphs.beginFilled(draw2d);
        UiGlyphs.roundedPanel(draw2d, ix, iy, item.bounds.width, item.bounds.height, 4f);
        draw2d.end();
      }
      float sizePx = session.layout.textSizePx(TextStyle.Role.BODY);
      font.setColor(1f, 1f, 1f, 1f);
      font.drawString(
          item.labelText,
          ix + UiSession.BUTTON_PAD * 0.5f,
          fontTopCentered(iy, item.bounds.height, sizePx),
          sizePx);
    }
    draw2d.popScissor();
  }

  void drawList(Draw2D draw2d, Font font, UiSession.SessionList list, float flipH) {
    if (list.bounds == null) {
      return;
    }
    session.recorder.onDraw(UiLeafType.LIST, list.id);
    float x = list.bounds.x;
    float y = toDrawY(list.bounds, flipH);
    draw2d.setColor(
        session.theme.scrollTrackR, session.theme.scrollTrackG, session.theme.scrollTrackB, session.theme.scrollTrackA);
    UiGlyphs.beginFilled(draw2d);
    UiGlyphs.roundedPanel(draw2d, x, y, list.bounds.width, list.bounds.height, 4f);
    draw2d.end();
    draw2d.pushScissor(x, y, list.bounds.width, list.bounds.height);
    for (UiSession.SessionListItem item : list.items) {
      if (item.bounds == null || !item.visible) {
        continue;
      }
      float ix = item.bounds.x;
      float iy = toDrawY(item.bounds, flipH);
      boolean selected = item.id.equals(list.selectedId);
      boolean focused = isFocused(item.id);
      if (selected || focused) {
        draw2d.setColor(session.theme.buttonR, session.theme.buttonG, session.theme.buttonB, focused ? 0.9f : 0.7f);
        UiGlyphs.beginFilled(draw2d);
        UiGlyphs.roundedPanel(draw2d, ix, iy, item.bounds.width, item.bounds.height, 4f);
        draw2d.end();
      }
      float sizePx = session.layout.textSizePx(TextStyle.Role.BODY);
      font.setColor(1f, 1f, 1f, 1f);
      font.drawString(
          item.labelText,
          ix + UiSession.BUTTON_PAD * 0.5f,
          fontTopCentered(iy, item.bounds.height, sizePx),
          sizePx);
    }
    draw2d.popScissor();
  }

  void drawTabs(Draw2D draw2d, Font font, UiSession.SessionTabs tabs, float flipH) {
    if (tabs.bounds == null) {
      return;
    }
    session.recorder.onDraw(UiLeafType.TABS, tabs.id);
    for (UiSession.SessionTab tab : tabs.tabs) {
      if (tab.bounds == null || !tab.visible) {
        continue;
      }
      float x = tab.bounds.x;
      float y = toDrawY(tab.bounds, flipH);
      boolean selected = tab.id.equals(tabs.selectedId);
      boolean focused = isFocused(tab.id);
      float alpha = selected ? 1f : 0.7f;
      draw2d.setColor(session.theme.buttonR, session.theme.buttonG, session.theme.buttonB, alpha);
      UiGlyphs.beginFilled(draw2d);
      UiGlyphs.roundedPanel(draw2d, x, y, tab.bounds.width, tab.bounds.height, 6f);
      draw2d.end();
      if (focused) {
        draw2d.setColor(session.theme.focusR, session.theme.focusG, session.theme.focusB, session.theme.focusA);
        UiGlyphs.beginLine(draw2d);
        float pad = 2f;
        draw2d.rect(
            x - pad, y - pad, tab.bounds.width + 2f * pad, tab.bounds.height + 2f * pad);
        draw2d.end();
      }
      float sizePx = session.layout.textSizePx(TextStyle.Role.BODY);
      font.setColor(1f, 1f, 1f, 1f);
      font.drawString(
          tab.labelText,
          x + UiSession.BUTTON_PAD * 0.5f,
          fontTopCentered(y, tab.bounds.height, sizePx),
          sizePx);
    }
    UiSession.SessionRoot page = tabs.selectedPage();
    if (page != null) {
      drawNode(draw2d, font, page, flipH);
    }
  }

  void drawTooltip(Draw2D draw2d, Font font, float flipH) {
    if (session.tooltipOwnerId == null
        || session.tooltipText == null
        || session.tooltipText.isEmpty()) {
      return;
    }
    UiSession.SessionRoot owner = session.findById(session.tooltipOwnerId);
    if (owner == null || owner.bounds == null) {
      return;
    }
    float pad = 6f * session.uiScale;
    float textW = session.measure.advance(session.tooltipText, TextStyle.Role.BODY);
    float textH = session.measure.lineHeight(TextStyle.Role.BODY);
    float w = textW + 2f * pad;
    float h = Math.max(session.minHit() * 0.5f, textH + 2f * pad);
    float x = owner.bounds.x;
    float y = owner.bounds.y + owner.bounds.height + 4f * session.uiScale;
    if (x + w > session.viewportWidth) {
      x = Math.max(0f, session.viewportWidth - w);
    }
    if (y + h > session.viewportHeight) {
      y = Math.max(0f, owner.bounds.y - h - 4f * session.uiScale);
    }
    session.tooltipBounds = new UiBounds(x, y, w, h);
    session.recorder.onDraw(UiLeafType.TOOLTIP, owner.id);
    float drawY = session.viewportHeight - y - h;
    draw2d.setColor(session.theme.panelR, session.theme.panelG, session.theme.panelB, session.theme.panelA);
    UiGlyphs.beginFilled(draw2d);
    UiGlyphs.roundedPanel(draw2d, x, drawY, w, h, 4f);
    draw2d.end();
    float sizePx = session.layout.textSizePx(TextStyle.Role.BODY);
    font.setColor(1f, 1f, 1f, 1f);
    font.drawString(session.tooltipText, x + pad, fontTopCentered(drawY, h, sizePx), sizePx);
  }

  /** {@link Font#drawString} Y is the top of the glyphs; this centers that box in the chrome. */
  static float fontTopCentered(float drawBottom, float height, float sizePx) {
    return drawBottom + (height + sizePx) * 0.5f;
  }

  float toDrawY(UiBounds bounds, float flipH) {
    return session.viewportHeight - bounds.y - bounds.height;
  }

}
