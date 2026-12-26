package io.github.worldsmiths.core.ui;

import io.github.worldsmiths.core.EngineException;
import java.util.ArrayList;
import java.util.List;

/** Resolves pointer hits against the laid-out tree. Shared by Fake and production sessions. */
final class UiHitTest {

  private final UiSession session;

  UiHitTest(UiSession session) {
    this.session = session;
  }

  UiHit hit(float x, float y) {
    HitTarget target = resolveTargetAt(x, y);
    if (target == null) {
      session.recorder.onHit(null, false);
      return UiHit.none();
    }
    boolean activated = target.activatable && target.enabled && !session.suppressActivate;
    if (target.focusable != null) {
      session.focusScope.focusLeaf(target.focusable);
    }
    placeTextFieldCaret(target, x);
    UiSession.SessionDropdown popup = session.openDropdown;
    if (popup != null && popup.open) {
      UiSession.SessionDropdownItem item = popup.findItem(target.id);
      if (activated && item != null) {
        popup.pick(item);
        session.recorder.onHit(item.id, true);
        return new UiHit(item.id, true);
      }
      popup.closePopup();
      session.recorder.onHit(popup.id, false);
      return new UiHit(popup.id, false);
    }
    if (activated && target.toggle != null) {
      target.toggle.flip(session.recorder);
    } else if (activated && target.checkBox != null) {
      target.checkBox.flip(session.recorder);
    } else if (activated && target.radio != null) {
      target.radio.select(session.recorder);
    } else if (activated && target.slider != null) {
      target.slider.seekFromX(x, session.recorder);
    } else if (activated && target.dropdown != null) {
      target.dropdown.open(true);
    } else if (activated && target.listItem != null) {
      target.listItem.list.select(target.listItem, session.recorder);
    } else if (activated && target.tab != null) {
      target.tab.tabs.select(target.tab.id, session.recorder);
    }
    session.recorder.onHit(target.id, activated);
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
      session.focusScope.focusLeaf(target.focusable);
    }
    placeTextFieldCaret(target, x);
    return target.id;
  }

  private void placeTextFieldCaret(HitTarget target, float x) {
    if (!(target.focusable instanceof UiSession.SessionTextField)) {
      return;
    }
    UiSession.SessionTextField field = (UiSession.SessionTextField) target.focusable;
    if (!field.enabled || field.bounds == null || target.bounds != field.bounds) {
      return;
    }
    boolean extend =
        session.input != null
            && (session.input.isKeyDown(io.github.worldsmiths.core.Key.SHIFT_LEFT)
                || session.input.isKeyDown(io.github.worldsmiths.core.Key.SHIFT_RIGHT));
    field.placeCaretAtX(x, extend);
  }

  String targetIdAt(float x, float y) {
    HitTarget target = resolveTargetAt(x, y);
    return target == null ? null : target.id;
  }

  /** Topmost clip/bounds hit under {@code (x, y)}, or null. Shared by {@link #hit} / {@link #probeId}. */
  HitTarget resolveTargetAt(float x, float y) {
    if (!session.laidOut) {
      session.layout();
    }
    List<HitTarget> targets = collectHitTargets();
    for (int i = targets.size() - 1; i >= 0; i--) {
      HitTarget target = targets.get(i);
      UiBounds hitBounds = target.bounds.expandToMinSize(session.minHit());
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
      session.focusScope.clearPointerDrag();
      return false;
    }
    if (!session.laidOut) {
      session.layout();
    }
    UiSession.SessionSlider dragging = session.focusScope.pointerDragSlider();
    if (dragging != null && dragging.enabled && dragging.bounds != null) {
      dragging.seekFromX(x, session.recorder);
      return true;
    }
    List<HitTarget> targets = collectHitTargets();
    for (int i = targets.size() - 1; i >= 0; i--) {
      HitTarget target = targets.get(i);
      if (target.slider == null || !target.enabled || target.bounds == null) {
        continue;
      }
      UiBounds hitBounds = target.bounds.expandToMinSize(session.minHit());
      if (hitBounds.contains(x, y)) {
        session.focusScope.focusLeaf(target.slider);
        session.focusScope.beginPointerDrag(target.slider);
        target.slider.seekFromX(x, session.recorder);
        return true;
      }
    }
    return false;
  }

  List<HitTarget> collectHitTargets() {
    List<HitTarget> out = new ArrayList<HitTarget>();
    UiSession.SessionDropdown popup = session.openDropdown;
    if (popup != null && popup.open) {
      out.add(
          HitTarget.inert(
              popup.id, new UiBounds(0f, 0f, session.viewportWidth, session.viewportHeight)));
      if (popup.popupBounds != null) {
        out.add(HitTarget.inert(popup.id, popup.popupBounds));
      }
      for (UiSession.SessionDropdownItem item : popup.items) {
        if (item.visible && item.bounds != null) {
          out.add(HitTarget.dropdownItem(item, popup.popupBounds));
        }
      }
      return out;
    }
    UiSession.SessionModal capturing = session.capturingModal();
    if (capturing == null) {
      for (UiSession.SessionRoot root : session.roots) {
        collectHitTargets(root, out);
      }
      return out;
    }
    // Full-viewport scrim stops underlay hits; dialog children and dismiss sit above it.
    out.add(
        HitTarget.inert(
            capturing.id,
            new UiBounds(0f, 0f, session.viewportWidth, session.viewportHeight)));
    if (capturing.bounds != null) {
      out.add(HitTarget.inert(capturing.id, capturing.bounds));
    }
    for (UiSession.SessionRoot child : capturing.children) {
      collectHitTargets(child, out);
    }
    if (capturing.dismiss != null && capturing.dismiss.bounds != null) {
      out.add(HitTarget.button(capturing.dismiss));
    }
    return out;
  }

  void collectHitTargets(UiSession.SessionRoot root, List<HitTarget> out) {
    collectHitTargets(root, out, null);
  }

  void collectHitTargets(UiSession.SessionRoot root, List<HitTarget> out, UiBounds clip) {
    if (root == null || !root.visible) {
      return;
    }
    if (root instanceof UiSession.SessionModal) {
      return;
    }
    if (root instanceof UiSession.SessionScroll) {
      UiSession.SessionScroll scroll = (UiSession.SessionScroll) root;
      if (scroll.child != null && scroll.bounds != null) {
        collectHitTargets(scroll.child, out, scroll.bounds);
      }
    } else if (root instanceof UiSession.SessionVBox) {
      for (UiSession.SessionRoot child : ((UiSession.SessionVBox) root).children) {
        collectHitTargets(child, out, clip);
      }
    } else if (root instanceof UiSession.SessionHBox) {
      for (UiSession.SessionRoot child : ((UiSession.SessionHBox) root).children) {
        collectHitTargets(child, out, clip);
      }
    } else if (root instanceof UiSession.SessionGrid) {
      for (UiSession.SessionRoot child : ((UiSession.SessionGrid) root).children) {
        collectHitTargets(child, out, clip);
      }
    } else if (root instanceof UiSession.SessionPanel) {
      for (UiSession.SessionRoot child : ((UiSession.SessionPanel) root).children) {
        collectHitTargets(child, out, clip);
      }
    } else if (root instanceof UiSession.SessionRadioGroup) {
      for (UiSession.SessionRadio child : ((UiSession.SessionRadioGroup) root).radios) {
        collectHitTargets(child, out, clip);
      }
    } else if (root instanceof UiSession.SessionList) {
      UiSession.SessionList list = (UiSession.SessionList) root;
      if (list.bounds != null) {
        out.add(HitTarget.inert(list.id, list.bounds, clip));
        for (UiSession.SessionListItem item : list.items) {
          if (item.visible && item.bounds != null) {
            out.add(HitTarget.listItem(item, list.bounds));
          }
        }
      }
    } else if (root instanceof UiSession.SessionTabs) {
      UiSession.SessionTabs tabs = (UiSession.SessionTabs) root;
      if (tabs.bounds != null) {
        out.add(HitTarget.inert(tabs.id, tabs.bounds, clip));
        for (UiSession.SessionTab tab : tabs.tabs) {
          if (tab.visible && tab.bounds != null) {
            out.add(HitTarget.tab(tab, clip));
          }
        }
        UiSession.SessionRoot page = tabs.selectedPage();
        if (page != null) {
          collectHitTargets(page, out, clip);
        }
      }
    } else if (root instanceof UiSession.SessionDropdown) {
      UiSession.SessionDropdown dropdown = (UiSession.SessionDropdown) root;
      if (dropdown.bounds != null) {
        out.add(HitTarget.dropdown(dropdown, clip));
      }
    } else if (root instanceof UiSession.SessionButton) {
      UiSession.SessionButton btn = (UiSession.SessionButton) root;
      if (btn.bounds != null) {
        out.add(HitTarget.button(btn, clip));
      }
    } else if (root instanceof UiSession.SessionToggle) {
      UiSession.SessionToggle toggle = (UiSession.SessionToggle) root;
      if (toggle.bounds != null) {
        out.add(HitTarget.toggle(toggle, clip));
      }
    } else if (root instanceof UiSession.SessionSlider) {
      UiSession.SessionSlider slider = (UiSession.SessionSlider) root;
      if (slider.bounds != null) {
        out.add(HitTarget.slider(slider, clip));
      }
    } else if (root instanceof UiSession.SessionTextField) {
      UiSession.SessionTextField field = (UiSession.SessionTextField) root;
      if (field.bounds != null) {
        out.add(HitTarget.textField(field, clip));
      }
    } else if (root instanceof UiSession.SessionCheckBox) {
      UiSession.SessionCheckBox checkBox = (UiSession.SessionCheckBox) root;
      if (checkBox.bounds != null) {
        out.add(HitTarget.checkBox(checkBox, clip));
      }
    } else if (root instanceof UiSession.SessionRadio) {
      UiSession.SessionRadio radio = (UiSession.SessionRadio) root;
      if (radio.bounds != null) {
        out.add(HitTarget.radio(radio, clip));
      }
    } else if (root instanceof UiSession.SessionImage) {
      UiSession.SessionImage image = (UiSession.SessionImage) root;
      if (image.bounds != null) {
        out.add(HitTarget.inert(image.id, image.bounds, clip));
      }
    } else if (root instanceof UiSession.SessionColorRect) {
      UiSession.SessionColorRect fill = (UiSession.SessionColorRect) root;
      if (fill.bounds != null) {
        out.add(HitTarget.inert(fill.id, fill.bounds, clip));
      }
    } else if (root instanceof UiSession.SessionLabel) {
      UiSession.SessionLabel label = (UiSession.SessionLabel) root;
      if (label.bounds != null && label.labellingToggle != null) {
        out.add(HitTarget.toggle(label.labellingToggle, label.bounds, clip));
      } else if (label.bounds != null && label.labellingSlider != null) {
        // Focus only: no seek/VALUE from label release (activatable=false; slider field null so
        // handlePointer does not begin drag on press over the label).
        out.add(HitTarget.sliderLabelFocus(label.labellingSlider, label.bounds, clip));
      } else if (label.bounds != null && label.labellingTextField != null) {
        out.add(HitTarget.textFieldLabelFocus(label.labellingTextField, label.bounds, clip));
      }
    } else if (root instanceof UiSession.SessionModal) {
      throw new EngineException("nested Modal is not allowed");
    } else if (!UiSession.knownSilentHitKind(root)) {
      throw UiSession.unknownChild(root);
    }
  }

  private static final class HitTarget {
    final String id;
    final UiBounds bounds;
    final boolean enabled;
    final boolean activatable;
    final Focusable focusable;
    final UiSession.SessionToggle toggle;
    final UiSession.SessionCheckBox checkBox;
    final UiSession.SessionRadio radio;
    final UiSession.SessionSlider slider;
    final UiSession.SessionDropdown dropdown;
    final UiSession.SessionListItem listItem;
    final UiSession.SessionTab tab;
    final UiBounds clip;

    private HitTarget(
        String id,
        UiBounds bounds,
        boolean enabled,
        boolean activatable,
        Focusable focusable,
        UiSession.SessionToggle toggle,
        UiSession.SessionCheckBox checkBox,
        UiSession.SessionRadio radio,
        UiSession.SessionSlider slider,
        UiBounds clip) {
      this(
          id,
          bounds,
          enabled,
          activatable,
          focusable,
          toggle,
          checkBox,
          radio,
          slider,
          null,
          null,
          null,
          clip);
    }

    private HitTarget(
        String id,
        UiBounds bounds,
        boolean enabled,
        boolean activatable,
        Focusable focusable,
        UiSession.SessionToggle toggle,
        UiSession.SessionCheckBox checkBox,
        UiSession.SessionRadio radio,
        UiSession.SessionSlider slider,
        UiSession.SessionDropdown dropdown,
        UiSession.SessionListItem listItem,
        UiBounds clip) {
      this(
          id,
          bounds,
          enabled,
          activatable,
          focusable,
          toggle,
          checkBox,
          radio,
          slider,
          dropdown,
          listItem,
          null,
          clip);
    }

    private HitTarget(
        String id,
        UiBounds bounds,
        boolean enabled,
        boolean activatable,
        Focusable focusable,
        UiSession.SessionToggle toggle,
        UiSession.SessionCheckBox checkBox,
        UiSession.SessionRadio radio,
        UiSession.SessionSlider slider,
        UiSession.SessionDropdown dropdown,
        UiSession.SessionListItem listItem,
        UiSession.SessionTab tab,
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
      this.dropdown = dropdown;
      this.listItem = listItem;
      this.tab = tab;
      this.clip = clip;
    }

    static HitTarget button(UiSession.SessionButton button) {
      return button(button, null);
    }

    static HitTarget button(UiSession.SessionButton button, UiBounds clip) {
      return new HitTarget(
          button.id, button.bounds, button.enabled, true, button, null, null, null, null, clip);
    }

    static HitTarget toggle(UiSession.SessionToggle toggle) {
      return toggle(toggle, null);
    }

    static HitTarget toggle(UiSession.SessionToggle toggle, UiBounds clip) {
      return toggle(toggle, toggle.bounds, clip);
    }

    static HitTarget toggle(UiSession.SessionToggle toggle, UiBounds bounds, UiBounds clip) {
      return new HitTarget(
          toggle.id, bounds, toggle.enabled, true, toggle, toggle, null, null, null, clip);
    }

    static HitTarget checkBox(UiSession.SessionCheckBox checkBox, UiBounds clip) {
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

    static HitTarget radio(UiSession.SessionRadio radio, UiBounds clip) {
      return new HitTarget(
          radio.id, radio.bounds, radio.enabled, true, radio, null, null, radio, null, clip);
    }

    static HitTarget slider(UiSession.SessionSlider slider) {
      return slider(slider, null);
    }

    static HitTarget slider(UiSession.SessionSlider slider, UiBounds clip) {
      return new HitTarget(
          slider.id, slider.bounds, slider.enabled, true, slider, null, null, null, slider, clip);
    }

    /** Label proxy for a Slider: focuses on hit, never seeks or starts drag from the label bounds. */
    static HitTarget sliderLabelFocus(UiSession.SessionSlider slider, UiBounds bounds, UiBounds clip) {
      return new HitTarget(
          slider.id, bounds, slider.enabled, false, slider, null, null, null, null, clip);
    }

    static HitTarget textField(UiSession.SessionTextField field, UiBounds clip) {
      return new HitTarget(
          field.id, field.bounds, field.enabled, false, field, null, null, null, null, clip);
    }

    /** Label proxy for a TextField: focuses on hit, does not mutate text from that release. */
    static HitTarget textFieldLabelFocus(UiSession.SessionTextField field, UiBounds bounds, UiBounds clip) {
      return new HitTarget(
          field.id, bounds, field.enabled, false, field, null, null, null, null, clip);
    }

    static HitTarget inert(String id, UiBounds bounds) {
      return inert(id, bounds, null);
    }

    static HitTarget inert(String id, UiBounds bounds, UiBounds clip) {
      return new HitTarget(id, bounds, false, false, null, null, null, null, null, clip);
    }

    static HitTarget dropdown(UiSession.SessionDropdown dropdown, UiBounds clip) {
      return new HitTarget(
          dropdown.id,
          dropdown.bounds,
          dropdown.enabled,
          true,
          dropdown,
          null,
          null,
          null,
          null,
          dropdown,
          null,
          clip);
    }

    static HitTarget dropdownItem(UiSession.SessionDropdownItem item, UiBounds clip) {
      return new HitTarget(
          item.id, item.bounds, item.enabled(), true, item, null, null, null, null, null, null, clip);
    }

    static HitTarget listItem(UiSession.SessionListItem item, UiBounds clip) {
      return new HitTarget(
          item.id,
          item.bounds,
          item.enabled,
          true,
          item,
          null,
          null,
          null,
          null,
          null,
          item,
          clip);
    }

    static HitTarget tab(UiSession.SessionTab tab, UiBounds clip) {
      return new HitTarget(
          tab.id,
          tab.bounds,
          tab.enabled,
          true,
          tab,
          null,
          null,
          null,
          null,
          null,
          null,
          tab,
          clip);
    }
  }

}
