package io.github.worldsmiths.core.ui;

import io.github.worldsmiths.core.Actions;
import io.github.worldsmiths.core.Clock;
import io.github.worldsmiths.core.Draw2D;
import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.Font;
import io.github.worldsmiths.core.Input;
import io.github.worldsmiths.core.Key;
import io.github.worldsmiths.core.Localization;
import io.github.worldsmiths.core.Textures;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** Shared retained-tree session: layout, hit, focus, and draw for Default and Fake kits. */
final class UiSession {

  static final float MIN_HIT = 48f;
  static final float PANEL_BAND = 40f;
  static final float BUTTON_PAD = 16f;
  /** Logical icon size painted left of a Button label. */
  static final float BUTTON_ICON = 24f;
  static final float CHILD_GAP = 8f;
  /** Hover rest before a tooltip bubble appears, in seconds. */
  static final float TOOLTIP_HOVER_DELAY = 0.4f;

  float minHit() {
    return MIN_HIT * uiScale;
  }

  /** Default rhythm between roots and inside boxes that have not called {@code gap}. */
  float flowGap() {
    return CHILD_GAP * uiScale;
  }

  float gapOf(SessionVBox box) {
    float logical = box.gapLogical == null ? CHILD_GAP : box.gapLogical;
    return logical * uiScale;
  }

  float gapOf(SessionHBox box) {
    float logical = box.gapLogical == null ? CHILD_GAP : box.gapLogical;
    return logical * uiScale;
  }

  float gapOf(SessionGrid box) {
    float logical = box.gapLogical == null ? CHILD_GAP : box.gapLogical;
    return logical * uiScale;
  }

  static float padOf(float padLogical, float uiScale) {
    return padLogical * uiScale;
  }

  UiMeasure measure;
  Textures textures;
  Input input;
  Clock clock;
  private final long startedMillis = System.currentTimeMillis();
  final UiRecorder recorder;
  final SessionFocusScope focusScope;

  Theme theme = Theme.defaults();
  int viewportWidth;
  int viewportHeight;
  Insets insets = Insets.ZERO;
  float uiScale = 1f;

  final List<SessionRoot> roots = new ArrayList<SessionRoot>();
  final Set<String> ids = new HashSet<String>();
  final IdentityHashMap<SessionRoot, Boolean> owned = new IdentityHashMap<SessionRoot, Boolean>();
  boolean laidOut;

  Input textConsumeInput;
  long textConsumeFrame = Long.MIN_VALUE;
  boolean textConsumedByUpdate;
  boolean textConsumedByPoll;

  static final float TEXT_REPEAT_DELAY = 0.4f;
  static final float TEXT_REPEAT_INTERVAL = 0.05f;
  Key textRepeatKey;
  float textRepeatNextSeconds;

  final UiLayout layout;
  final UiHitTest hitTest;
  final UiPaint paint;

  static EngineException unknownChild(SessionRoot node) {
    String kind = node == null ? "null" : node.getClass().getName();
    return new EngineException("unknown UiKit child kind: " + kind);
  }

  static boolean knownSilentHitKind(SessionRoot root) {
    return root instanceof SessionSpacer || root instanceof SessionProgressBar;
  }

  static boolean knownSilentLayoutKind(SessionRoot root) {
    return false;
  }

  UiSession(UiMeasure measure, UiRecorder recorder) {
    this.measure = measure;
    this.recorder = recorder == null ? UiRecorder.NONE : recorder;
    this.focusScope = new SessionFocusScope();
    this.layout = new UiLayout(this);
    this.hitTest = new UiHitTest(this);
    this.paint = new UiPaint(this);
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

  IdentityHashMap<SessionRoot, Boolean> snapshotRoots() {
    IdentityHashMap<SessionRoot, Boolean> snapshot = new IdentityHashMap<SessionRoot, Boolean>();
    for (SessionRoot root : roots) {
      snapshot.put(root, Boolean.TRUE);
    }
    return snapshot;
  }

  List<SessionRoot> rootsNotIn(IdentityHashMap<SessionRoot, Boolean> before) {
    ArrayList<SessionRoot> attached = new ArrayList<SessionRoot>();
    for (SessionRoot root : roots) {
      if (!before.containsKey(root)) {
        attached.add(root);
      }
    }
    return attached;
  }

  void rollbackRootsNotIn(IdentityHashMap<SessionRoot, Boolean> before) {
    disposeAttachedRoots(rootsNotIn(before));
  }

  void requireJoinable(UiSession scratch) {
    requireIdsFree(scratch);
    int panels = countRoot(SessionPanel.class) + scratch.countRoot(SessionPanel.class);
    int modals = countRoot(SessionModal.class) + scratch.countRoot(SessionModal.class);
    if (panels > 1) {
      throw new EngineException("second root Panel is not allowed");
    }
    if (modals > 1) {
      throw new EngineException("second Modal is not allowed");
    }
    for (SessionRoot incoming : scratch.roots) {
      if (incoming.dock == null) {
        continue;
      }
      for (SessionRoot live : roots) {
        if (live.dock == incoming.dock) {
          throw new EngineException("same-edge dock is already used by " + live.id);
        }
      }
    }
  }

  void requireIdsFree(UiSession scratch) {
    for (String id : scratch.ids) {
      if (ids.contains(id)) {
        throw new EngineException("duplicate UiKit id: " + id);
      }
    }
  }

  void requireSingleRoot(UiSession scratch) {
    if (scratch.roots.size() != 1) {
      throw new EngineException("graft requires a single-root UI document");
    }
  }

  void requireLegalLiveRoots() {
    if (countRoot(SessionPanel.class) > 1) {
      throw new EngineException("second root Panel is not allowed");
    }
    if (countRoot(SessionModal.class) > 1) {
      throw new EngineException("second Modal is not allowed");
    }
  }

  void graft(UiNode parent, SessionRoot child) {
    SessionRoot host = requireOwned(parent);
    if (host instanceof SessionVBox) {
      ((SessionVBox) host).add(child);
      return;
    }
    if (host instanceof SessionHBox) {
      ((SessionHBox) host).add(child);
      return;
    }
    if (host instanceof SessionGrid) {
      ((SessionGrid) host).add(child);
      return;
    }
    if (host instanceof SessionPanel) {
      ((SessionPanel) host).add(child);
      return;
    }
    if (host instanceof SessionScroll) {
      ((SessionScroll) host).add(child);
      return;
    }
    if (host instanceof SessionModal) {
      ((SessionModal) host).add(child);
      return;
    }
    throw new EngineException("graft parent must be a container");
  }

  void disposeGrafted(SessionRoot graft) {
    if (graft == null || !owned.containsKey(graft)) {
      return;
    }
    SessionRoot parent = parentOfRoot(graft);
    if (parent == null) {
      if (roots.contains(graft)) {
        java.util.ArrayList<SessionRoot> one = new java.util.ArrayList<SessionRoot>();
        one.add(graft);
        disposeAttachedRoots(one);
      }
      return;
    }
    if (parent instanceof SessionVBox) {
      ((SessionVBox) parent).remove(graft);
      return;
    }
    if (parent instanceof SessionHBox) {
      ((SessionHBox) parent).remove(graft);
      return;
    }
    if (parent instanceof SessionGrid) {
      ((SessionGrid) parent).remove(graft);
      return;
    }
    if (parent instanceof SessionPanel) {
      ((SessionPanel) parent).remove(graft);
      return;
    }
    if (parent instanceof SessionScroll) {
      ((SessionScroll) parent).remove(graft);
      return;
    }
    if (parent instanceof SessionModal) {
      ((SessionModal) parent).remove(graft);
    }
  }

  private int countRoot(Class<?> type) {
    int count = 0;
    for (SessionRoot root : roots) {
      if (type.isInstance(root)) {
        count++;
      }
    }
    return count;
  }

  void disposeAttachedRoots(List<SessionRoot> attached) {
    ArrayList<SessionRoot> copy = new ArrayList<SessionRoot>(attached);
    for (SessionRoot root : copy) {
      if (!roots.contains(root) || !owned.containsKey(root)) {
        continue;
      }
      dropIds(root);
      clearBounds(root);
      disposeTree(root);
      ownedRemove(root);
      roots.remove(root);
    }
    String focusedId = focusScope.focusedId();
    if (focusedId != null && findById(focusedId) == null) {
      focusScope.reset();
    }
    if (hoverId != null && findById(hoverId) == null) {
      hoverId = null;
      hoverArmed = false;
    }
    if (openDropdown != null && !owned.containsKey(openDropdown)) {
      openDropdown = null;
    }
    if (tooltipOwnerId != null && findById(tooltipOwnerId) == null) {
      tooltipOwnerId = null;
      tooltipText = null;
      tooltipBounds = null;
    }
    laidOut = false;
  }

  void clear() {
    for (SessionRoot root : roots) {
      disposeTree(root);
    }
    roots.clear();
    ids.clear();
    owned.clear();
    openDropdown = null;
    hoverId = null;
    hoverArmed = false;
    tooltipOwnerId = null;
    tooltipText = null;
    tooltipBounds = null;
    pointerPressed = false;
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
      for (SessionRoot child : ((SessionPanel) root).children) {
        disposeTree(child);
      }
    } else if (root instanceof SessionModal) {
      SessionModal modal = (SessionModal) root;
      for (SessionRoot child : modal.children) {
        disposeTree(child);
      }
      if (modal.dismiss != null) {
        recorder.onDispose(modal.dismiss.id);
      }
    } else if (root instanceof SessionDropdown) {
      for (SessionDropdownItem item : ((SessionDropdown) root).items) {
        recorder.onDispose(item.id);
      }
    } else if (root instanceof SessionList) {
      for (SessionListItem item : ((SessionList) root).items) {
        recorder.onDispose(item.id);
      }
    } else if (root instanceof SessionTabs) {
      SessionTabs tabs = (SessionTabs) root;
      for (SessionTab tab : tabs.tabs) {
        recorder.onDispose(tab.id);
        if (tab.page != null) {
          disposeTree(tab.page);
        }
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

  SessionColorRect colorRect(String id) {
    SessionColorRect leaf = new SessionColorRect(id);
    addRoot(leaf, UiLeafType.COLOR_RECT);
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

  void claimId(String id) {
    if (id == null || id.isEmpty()) {
      throw new EngineException("UiKit id must be non-empty");
    }
    if (!ids.add(id)) {
      throw new EngineException("duplicate UiKit id: " + id);
    }
  }

  void own(SessionRoot node) {
    node.owner = this;
    owned.put(node, Boolean.TRUE);
  }

  /** Test-only: register a package-private unknown child so add() can place it. */
  void adoptTestNode(SessionRoot node) {
    claimId(node.id);
    own(node);
    roots.add(node);
    laidOut = false;
  }

  /** New roots are not in the last layout, so the next draw/hit must lay out again. */
  private void addRoot(SessionRoot root, UiLeafType type) {
    claimId(root.id);
    own(root);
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
    if (root == null) {
      return;
    }
    root.refreshTooltip(localization);
    root.refreshAccessibleName(localization);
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
        child.refreshTooltip(localization);
        child.refreshAccessibleName(localization);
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
      for (SessionRoot child : ((SessionPanel) root).children) {
        refreshLocalizedNode(child, localization);
      }
    } else if (root instanceof SessionModal) {
      SessionModal modal = (SessionModal) root;
      for (SessionRoot child : modal.children) {
        refreshLocalizedNode(child, localization);
      }
      if (modal.dismiss != null) {
        modal.dismiss.refreshTooltip(localization);
        modal.dismiss.refreshAccessibleName(localization);
        modal.dismiss.refreshLocalized(localization);
      }
    } else if (root instanceof SessionDropdown) {
      ((SessionDropdown) root).refreshLocalized(localization);
    } else if (root instanceof SessionList) {
      ((SessionList) root).refreshLocalized(localization);
    } else if (root instanceof SessionTabs) {
      ((SessionTabs) root).refreshLocalized(localization);
    }
  }

  void clearBounds(SessionRoot node) {
    if (node == null) {
      return;
    }
    node.bounds = null;
    if (node instanceof SessionVBox) {
      for (SessionRoot child : ((SessionVBox) node).children) {
        clearBounds(child);
      }
    } else if (node instanceof SessionHBox) {
      for (SessionRoot child : ((SessionHBox) node).children) {
        clearBounds(child);
      }
    } else if (node instanceof SessionGrid) {
      for (SessionRoot child : ((SessionGrid) node).children) {
        clearBounds(child);
      }
    } else if (node instanceof SessionPanel) {
      for (SessionRoot child : ((SessionPanel) node).children) {
        clearBounds(child);
      }
    } else if (node instanceof SessionScroll) {
      SessionRoot child = ((SessionScroll) node).child;
      if (child != null) {
        clearBounds(child);
      }
    } else if (node instanceof SessionRadioGroup) {
      for (SessionRadio child : ((SessionRadioGroup) node).radios) {
        clearBounds(child);
      }
    } else if (node instanceof SessionModal) {
      SessionModal modal = (SessionModal) node;
      for (SessionRoot child : modal.children) {
        clearBounds(child);
      }
      if (modal.dismiss != null) {
        modal.dismiss.bounds = null;
      }
    } else if (node instanceof SessionDropdown) {
      SessionDropdown dropdown = (SessionDropdown) node;
      dropdown.popupBounds = null;
      for (SessionDropdownItem item : dropdown.items) {
        item.bounds = null;
      }
    } else if (node instanceof SessionList) {
      for (SessionListItem item : ((SessionList) node).items) {
        item.bounds = null;
      }
    } else if (node instanceof SessionTabs) {
      SessionTabs tabs = (SessionTabs) node;
      for (SessionTab tab : tabs.tabs) {
        tab.bounds = null;
        if (tab.page != null) {
          clearBounds(tab.page);
        }
      }
    }
  }

  SessionRoot findById(String id) {
    for (SessionRoot root : roots) {
      SessionRoot found = findById(root, id);
      if (found != null) {
        return found;
      }
    }
    return null;
  }

  private SessionRoot findById(SessionRoot node, String id) {
    if (node == null || id == null) {
      return null;
    }
    if (id.equals(node.id)) {
      return node;
    }
    if (node instanceof SessionVBox) {
      for (SessionRoot child : ((SessionVBox) node).children) {
        SessionRoot found = findById(child, id);
        if (found != null) {
          return found;
        }
      }
    } else if (node instanceof SessionHBox) {
      for (SessionRoot child : ((SessionHBox) node).children) {
        SessionRoot found = findById(child, id);
        if (found != null) {
          return found;
        }
      }
    } else if (node instanceof SessionGrid) {
      for (SessionRoot child : ((SessionGrid) node).children) {
        SessionRoot found = findById(child, id);
        if (found != null) {
          return found;
        }
      }
    } else if (node instanceof SessionPanel) {
      for (SessionRoot child : ((SessionPanel) node).children) {
        SessionRoot found = findById(child, id);
        if (found != null) {
          return found;
        }
      }
    } else if (node instanceof SessionScroll) {
      SessionRoot child = ((SessionScroll) node).child;
      return findById(child, id);
    } else if (node instanceof SessionRadioGroup) {
      for (SessionRadio child : ((SessionRadioGroup) node).radios) {
        SessionRoot found = findById(child, id);
        if (found != null) {
          return found;
        }
      }
    } else if (node instanceof SessionModal) {
      SessionModal modal = (SessionModal) node;
      for (SessionRoot child : modal.children) {
        SessionRoot found = findById(child, id);
        if (found != null) {
          return found;
        }
      }
      if (modal.dismiss != null && id.equals(modal.dismiss.id)) {
        return modal.dismiss;
      }
    } else if (node instanceof SessionDropdown) {
      for (SessionDropdownItem item : ((SessionDropdown) node).items) {
        if (id.equals(item.id)) {
          return item;
        }
      }
    } else if (node instanceof SessionList) {
      for (SessionListItem item : ((SessionList) node).items) {
        if (id.equals(item.id)) {
          return item;
        }
      }
    } else if (node instanceof SessionTabs) {
      SessionTabs tabs = (SessionTabs) node;
      for (SessionTab tab : tabs.tabs) {
        if (id.equals(tab.id)) {
          return tab;
        }
        SessionRoot found = findById(tab.page, id);
        if (found != null) {
          return found;
        }
      }
    }
    return null;
  }

  boolean isEffectivelyVisible(SessionRoot node) {
    SessionRoot cursor = node;
    while (cursor != null) {
      if (!cursor.visible) {
        return false;
      }
      cursor = parentOfRoot(cursor);
    }
    return node != null;
  }

  void collectFocusables(SessionRoot node, List<Focusable> out) {
    if (node == null || !node.visible) {
      return;
    }
    if (node instanceof SessionButton
        || node instanceof SessionToggle
        || node instanceof SessionSlider
        || node instanceof SessionTextField
        || node instanceof SessionCheckBox
        || node instanceof SessionRadio
        || node instanceof SessionDropdown
        || node instanceof SessionListItem
        || node instanceof SessionTab) {
      out.add((Focusable) node);
      return;
    }
    if (node instanceof SessionVBox) {
      for (SessionRoot child : ((SessionVBox) node).children) {
        collectFocusables(child, out);
      }
    } else if (node instanceof SessionHBox) {
      for (SessionRoot child : ((SessionHBox) node).children) {
        collectFocusables(child, out);
      }
    } else if (node instanceof SessionGrid) {
      for (SessionRoot child : ((SessionGrid) node).children) {
        collectFocusables(child, out);
      }
    } else if (node instanceof SessionPanel) {
      for (SessionRoot child : ((SessionPanel) node).children) {
        collectFocusables(child, out);
      }
    } else if (node instanceof SessionScroll) {
      SessionRoot child = ((SessionScroll) node).child;
      collectFocusables(child, out);
    } else if (node instanceof SessionRadioGroup) {
      for (SessionRadio child : ((SessionRadioGroup) node).radios) {
        collectFocusables(child, out);
      }
    } else if (node instanceof SessionModal) {
      SessionModal modal = (SessionModal) node;
      for (SessionRoot child : modal.children) {
        collectFocusables(child, out);
      }
      if (modal.dismiss != null && modal.dismiss.visible) {
        out.add(modal.dismiss);
      }
    } else if (node instanceof SessionList) {
      for (SessionListItem item : ((SessionList) node).items) {
        collectFocusables(item, out);
      }
    } else if (node instanceof SessionTabs) {
      SessionTabs tabs = (SessionTabs) node;
      for (SessionTab tab : tabs.tabs) {
        collectFocusables(tab, out);
      }
      SessionRoot page = tabs.selectedPage();
      if (page != null) {
        collectFocusables(page, out);
      }
    }
  }

  SessionModal capturingModal() {
    for (SessionRoot root : roots) {
      if (root instanceof SessionModal && root.visible) {
        return (SessionModal) root;
      }
    }
    return null;
  }

  boolean hasRootOf(Class<?> type) {
    for (SessionRoot root : roots) {
      if (type.isInstance(root)) {
        return true;
      }
    }
    return false;
  }

  SessionPanel panel(String id) {
    if (hasRootOf(SessionPanel.class)) {
      throw new EngineException("second root Panel is not allowed");
    }
    SessionPanel panel = new SessionPanel(id);
    addRoot(panel, UiLeafType.PANEL);
    return panel;
  }

  /**
   * Document decode may create a nested Panel while a root HUD Panel is already live. Public {@link
   * #panel(String)} still refuses a second root Panel.
   */
  SessionPanel panelForDocument(String id) {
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
    claimId(id);
    own(leaf);
    roots.add(leaf);
    recorder.onCreate(id, UiLeafType.SPACER);
    laidOut = false;
    return leaf;
  }

  SessionScroll scroll(String id) {
    SessionScroll scroll = new SessionScroll(id);
    addRoot(scroll, UiLeafType.SCROLL);
    return scroll;
  }

  SessionModal modalOverlay(String id) {
    if (hasRootOf(SessionModal.class)) {
      throw new EngineException("second Modal is not allowed");
    }
    SessionModal modal = new SessionModal(id);
    addRoot(modal, UiLeafType.MODAL);
    return modal;
  }

  SessionDropdown dropdown(String id, String localizationKey) {
    SessionDropdown dropdown = new SessionDropdown(id, localizationKey);
    addRoot(dropdown, UiLeafType.DROPDOWN);
    return dropdown;
  }

  SessionList list(String id) {
    SessionList list = new SessionList(id);
    addRoot(list, UiLeafType.LIST);
    return list;
  }

  SessionTabs tabs(String id) {
    SessionTabs tabs = new SessionTabs(id);
    addRoot(tabs, UiLeafType.TABS);
    return tabs;
  }

  SessionDropdown openDropdown;

  String hoverId;
  float hoverAnchorX;
  float hoverAnchorY;
  float hoverStartSeconds;
  boolean hoverArmed;
  String tooltipOwnerId;
  String tooltipText;
  UiBounds tooltipBounds;
  boolean pointerPressed;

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
    for (SessionRoot other : roots) {
      if (other != root && other.dock == dock) {
        throw new EngineException("same-edge dock is already used by " + other.id);
      }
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
    } else if (child instanceof SessionColorRect) {
      ((SessionColorRect) child).parentContainer = container;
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
    } else     if (child instanceof SessionSpacer) {
      ((SessionSpacer) child).parentContainer = container;
    } else if (child instanceof SessionPanel) {
      ((SessionPanel) child).parentContainer = container;
    } else if (child instanceof SessionModal) {
      ((SessionModal) child).parentContainer = container;
    } else if (child instanceof SessionDropdown) {
      ((SessionDropdown) child).parentContainer = container;
    } else if (child instanceof SessionList) {
      ((SessionList) child).parentContainer = container;
    } else if (child instanceof SessionTabs) {
      ((SessionTabs) child).parentContainer = container;
    }
  }

  SessionRoot requireOwned(UiNode node) {
    if (!(node instanceof SessionRoot) || !owned.containsKey((SessionRoot) node)) {
      throw new EngineException("add requires a node from this UiKit session");
    }
    return (SessionRoot) node;
  }

  private void addChild(SessionRoot container, List<SessionRoot> children, UiNode node) {
    SessionRoot child = requireOwned(node);
    if (child instanceof SessionModal) {
      throw new EngineException("nested Modal is not allowed");
    }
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
    requireKnownVariations();
    layout.layout();
  }

  void requireKnownVariations() {
    for (SessionRoot root : roots) {
      requireKnownVariations(root);
    }
  }

  private void requireKnownVariations(SessionRoot node) {
    if (node == null) {
      return;
    }
    if (node instanceof SessionButton) {
      theme.requireButtonVariation(((SessionButton) node).variation);
      return;
    }
    if (node instanceof SessionRadio) {
      theme.requireRadioVariation(((SessionRadio) node).variation);
      return;
    }
    if (node instanceof SessionRadioGroup) {
      for (SessionRadio child : ((SessionRadioGroup) node).radios) {
        theme.requireRadioVariation(child.variation);
      }
      return;
    }
    if (node instanceof SessionLabel) {
      theme.requireLabelVariation(((SessionLabel) node).variation);
      return;
    }
    if (node instanceof SessionVBox) {
      for (SessionRoot child : ((SessionVBox) node).children) {
        requireKnownVariations(child);
      }
    } else if (node instanceof SessionHBox) {
      for (SessionRoot child : ((SessionHBox) node).children) {
        requireKnownVariations(child);
      }
    } else if (node instanceof SessionGrid) {
      for (SessionRoot child : ((SessionGrid) node).children) {
        requireKnownVariations(child);
      }
    } else if (node instanceof SessionPanel) {
      SessionPanel panel = (SessionPanel) node;
      for (SessionLabel child : panel.labels) {
        theme.requireLabelVariation(child.variation);
      }
      for (SessionRoot child : panel.children) {
        requireKnownVariations(child);
      }
    } else if (node instanceof SessionScroll) {
      requireKnownVariations(((SessionScroll) node).child);
    } else if (node instanceof SessionModal) {
      SessionModal modal = (SessionModal) node;
      for (SessionRoot child : modal.children) {
        requireKnownVariations(child);
      }
      if (modal.dismiss != null) {
        theme.requireButtonVariation(modal.dismiss.variation);
      }
    } else if (node instanceof SessionTabs) {
      SessionTabs tabs = (SessionTabs) node;
      for (SessionTab tab : tabs.tabs) {
        if (tab.page != null) {
          requireKnownVariations(tab.page);
        }
      }
    }
  }

  void applyScrollOffset(SessionScroll scroll) {
    layout.applyScrollOffset(scroll);
  }

  void followFocusIntoView(Focusable focused) {
    layout.followFocusIntoView(focused);
  }

  SessionRoot parentOfRoot(SessionRoot node) {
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
    if (node instanceof SessionColorRect) {
      return ((SessionColorRect) node).parentContainer;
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
    if (node instanceof SessionPanel) {
      return ((SessionPanel) node).parentContainer;
    }
    if (node instanceof SessionModal) {
      return ((SessionModal) node).parentContainer;
    }
    if (node instanceof SessionDropdown) {
      return ((SessionDropdown) node).parentContainer;
    }
    if (node instanceof SessionList) {
      return ((SessionList) node).parentContainer;
    }
    if (node instanceof SessionTabs) {
      return ((SessionTabs) node).parentContainer;
    }
    if (node instanceof SessionDropdownItem) {
      return ((SessionDropdownItem) node).dropdown;
    }
    if (node instanceof SessionListItem) {
      return ((SessionListItem) node).list;
    }
    if (node instanceof SessionTab) {
      return ((SessionTab) node).tabs;
    }
    return null;
  }

  UiHit hit(float x, float y) {
    return hitTest.hit(x, y);
  }

  String probeId(float x, float y) {
    return hitTest.probeId(x, y);
  }

  boolean handlePointer(float x, float y, boolean touched) {
    return hitTest.handlePointer(x, y, touched);
  }

  /** When true, the next hit path records the id but does not activate (pan-consumed gesture). */
  boolean suppressActivate;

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
   * Optional per-frame poll. Does not tick Actions and does not activate ordinary buttons.
   */
  UiHit update(Input input, Actions actions) {
    if (input == null) {
      throw new EngineException("Input must not be null");
    }
    if (actions == null) {
      throw new EngineException("Actions must not be null");
    }
    rejectIfPollConsumedText(input);
    UiActions.poll(actions, focusScope);
    UiHit dismissed = consumeCancelDismiss(actions);
    if (dismissed != null) {
      return dismissed;
    }
    UiHit pointer = pollPointers(input);
    tickHover(input);
    if (!alreadyConsumedTextThisFrame(input)) {
      UiText.apply(input, actions, focusScope);
      markTextConsumed(input, true);
    }
    return pointer;
  }

  float clockSeconds() {
    if (clock != null) {
      return clock.total();
    }
    // Elapsed session seconds keep float precision; epoch millis / 1000f cannot.
    return (System.currentTimeMillis() - startedMillis) / 1000f;
  }

  void tickHover(Input pointerInput) {
    Input src = pointerInput != null ? pointerInput : input;
    if (src == null) {
      resolveTooltip();
      return;
    }
    this.input = src;
    pointerPressed = src.isTouched();
    float x = src.getX();
    float y = src.getY();
    String next = hoverTargetId(x, y);
    float now = clockSeconds();
    boolean moved = Math.abs(x - hoverAnchorX) > 1f || Math.abs(y - hoverAnchorY) > 1f;
    if (next == null || !next.equals(hoverId) || moved) {
      hoverId = next;
      hoverAnchorX = x;
      hoverAnchorY = y;
      hoverStartSeconds = now;
      hoverArmed = next != null;
    } else if (hoverArmed && now - hoverStartSeconds >= TOOLTIP_HOVER_DELAY) {
      hoverArmed = true;
    }
    resolveTooltip();
  }

  String hoverTargetId(float x, float y) {
    if (!laidOut) {
      layout();
    }
    return hitTest.targetIdAt(x, y);
  }

  boolean hoverReady() {
    return hoverArmed && hoverId != null && clockSeconds() - hoverStartSeconds >= TOOLTIP_HOVER_DELAY;
  }

  void resolveTooltip() {
    tooltipOwnerId = null;
    tooltipText = null;
    tooltipBounds = null;
    SessionRoot focused = null;
    String focusedId = focusScope.focusedId();
    if (focusedId != null) {
      focused = findById(focusedId);
    }
    SessionRoot hover = hoverReady() ? findById(hoverId) : null;
    SessionRoot owner = null;
    if (focused != null && focused.tooltipText != null && !focused.tooltipText.isEmpty()) {
      owner = focused;
    } else if (hover != null && hover.tooltipText != null && !hover.tooltipText.isEmpty()) {
      owner = hover;
    }
    if (owner == null || owner.bounds == null || !isEffectivelyVisible(owner)) {
      return;
    }
    tooltipOwnerId = owner.id;
    tooltipText = owner.tooltipText;
  }

  UiHit consumeCancelDismiss(Actions actions) {
    if (actions == null || !actions.justPressed("ui_cancel")) {
      return null;
    }
    if (openDropdown != null && openDropdown.open) {
      SessionDropdown popup = openDropdown;
      popup.closePopup();
      recorder.onActivate(popup.id);
      return new UiHit(popup.id, true);
    }
    SessionModal modal = capturingModal();
    if (modal == null || !modal.dismissOnCancel) {
      return null;
    }
    modal.visible = false;
    laidOut = false;
    recorder.onActivate(modal.id);
    return new UiHit(modal.id, true);
  }

  void removeChild(SessionRoot container, List<SessionRoot> children, UiNode node) {
    SessionRoot child = requireOwned(node);
    if (!children.remove(child)) {
      throw new EngineException("remove requires a child of this container");
    }
    dropIds(child);
    clearBounds(child);
    disposeTree(child);
    ownedRemove(child);
    laidOut = false;
  }

  private void ownedRemove(SessionRoot node) {
    owned.remove(node);
    if (node instanceof SessionVBox) {
      for (SessionRoot child : ((SessionVBox) node).children) {
        ownedRemove(child);
      }
    } else if (node instanceof SessionHBox) {
      for (SessionRoot child : ((SessionHBox) node).children) {
        ownedRemove(child);
      }
    } else if (node instanceof SessionGrid) {
      for (SessionRoot child : ((SessionGrid) node).children) {
        ownedRemove(child);
      }
    } else if (node instanceof SessionPanel) {
      for (SessionRoot child : ((SessionPanel) node).children) {
        ownedRemove(child);
      }
    } else if (node instanceof SessionScroll) {
      SessionRoot child = ((SessionScroll) node).child;
      if (child != null) {
        ownedRemove(child);
      }
    } else if (node instanceof SessionRadioGroup) {
      for (SessionRadio child : ((SessionRadioGroup) node).radios) {
        ownedRemove(child);
      }
    } else if (node instanceof SessionModal) {
      SessionModal modal = (SessionModal) node;
      for (SessionRoot child : modal.children) {
        ownedRemove(child);
      }
      if (modal.dismiss != null) {
        owned.remove(modal.dismiss);
      }
    } else if (node instanceof SessionDropdown) {
      for (SessionDropdownItem item : ((SessionDropdown) node).items) {
        owned.remove(item);
      }
    } else if (node instanceof SessionList) {
      for (SessionListItem item : ((SessionList) node).items) {
        owned.remove(item);
      }
    } else if (node instanceof SessionTabs) {
      SessionTabs tabs = (SessionTabs) node;
      for (SessionTab tab : tabs.tabs) {
        owned.remove(tab);
        if (tab.page != null) {
          ownedRemove(tab.page);
        }
      }
    }
  }

  private void dropIds(SessionRoot node) {
    if (node == null) {
      return;
    }
    ids.remove(node.id);
    if (node instanceof SessionVBox) {
      for (SessionRoot child : ((SessionVBox) node).children) {
        dropIds(child);
      }
    } else if (node instanceof SessionHBox) {
      for (SessionRoot child : ((SessionHBox) node).children) {
        dropIds(child);
      }
    } else if (node instanceof SessionGrid) {
      for (SessionRoot child : ((SessionGrid) node).children) {
        dropIds(child);
      }
    } else if (node instanceof SessionPanel) {
      for (SessionRoot child : ((SessionPanel) node).children) {
        dropIds(child);
      }
    } else if (node instanceof SessionScroll) {
      dropIds(((SessionScroll) node).child);
    } else if (node instanceof SessionRadioGroup) {
      for (SessionRadio child : ((SessionRadioGroup) node).radios) {
        dropIds(child);
      }
    } else if (node instanceof SessionModal) {
      SessionModal modal = (SessionModal) node;
      for (SessionRoot child : modal.children) {
        dropIds(child);
      }
      if (modal.dismiss != null) {
        ids.remove(modal.dismiss.id);
      }
    } else if (node instanceof SessionDropdown) {
      for (SessionDropdownItem item : ((SessionDropdown) node).items) {
        ids.remove(item.id);
      }
    } else if (node instanceof SessionList) {
      for (SessionListItem item : ((SessionList) node).items) {
        ids.remove(item.id);
      }
    } else if (node instanceof SessionTabs) {
      SessionTabs tabs = (SessionTabs) node;
      for (SessionTab tab : tabs.tabs) {
        ids.remove(tab.id);
        if (tab.page != null) {
          dropIds(tab.page);
        }
      }
    }
  }

  boolean alreadyConsumedTextThisFrame(Input candidate) {
    return candidate != null
        && candidate == textConsumeInput
        && candidate.frameSequence() == textConsumeFrame
        && (textConsumedByUpdate || textConsumedByPoll);
  }

  void rejectIfUpdateConsumedText(Input candidate) {
    if (alreadyConsumedTextThisFrame(candidate) && textConsumedByUpdate) {
      throw new EngineException(
          "UiText.poll cannot run in the same frame as kit.update; characters apply once");
    }
  }

  void rejectIfPollConsumedText(Input candidate) {
    if (alreadyConsumedTextThisFrame(candidate) && textConsumedByPoll) {
      throw new EngineException(
          "kit.update cannot run in the same frame as UiText.poll; characters apply once");
    }
  }

  void markTextConsumed(Input candidate, boolean byUpdate) {
    textConsumeInput = candidate;
    textConsumeFrame = candidate == null ? Long.MIN_VALUE : candidate.frameSequence();
    textConsumedByUpdate = byUpdate;
    textConsumedByPoll = !byUpdate;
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
      } else if (root instanceof SessionPanel) {
        collectScrolls(((SessionPanel) root).children, out);
      } else if (root instanceof SessionModal) {
        collectScrolls(((SessionModal) root).children, out);
      } else if (root instanceof SessionRadioGroup) {
        // RadioGroup holds only radios; no nested scrolls.
      } else if (root instanceof SessionDropdown || root instanceof SessionList) {
        // Dropdown popup and List own their own offsets.
      } else if (root instanceof SessionTabs) {
        SessionTabs tabs = (SessionTabs) root;
        for (SessionTab tab : tabs.tabs) {
          if (tab.page != null) {
            collectScrolls(java.util.Collections.singletonList(tab.page), out);
          }
        }
      }
    }
  }

  void draw(Draw2D draw2d, Font font) {
    paint.draw(draw2d, font);
  }

  abstract static class SessionRoot implements UiNode {
    final String id;
    UiBounds bounds;
    /** Null means undocked top-pack. */
    Dock dock;
    boolean visible = true;
    UiSession owner;
    String tooltipText;
    String tooltipLocalizationKey;
    String accessibleNameOverride;
    String accessibleNameLocalizationKey;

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

    @Override
    public UiNode visible(boolean visible) {
      this.visible = visible;
      if (owner != null) {
        owner.laidOut = false;
      }
      return this;
    }

    @Override
    public boolean visible() {
      return visible;
    }

    @Override
    public UiNode tooltip(String text) {
      this.tooltipText = text;
      this.tooltipLocalizationKey = null;
      return this;
    }

    @Override
    public UiNode tooltipKey(String key) {
      this.tooltipLocalizationKey = key == null ? "" : key;
      this.tooltipText = "";
      return this;
    }

    void refreshTooltip(Localization localization) {
      if (tooltipLocalizationKey != null) {
        tooltipText = localization.tr(tooltipLocalizationKey);
      }
    }

    @Override
    public String accessibleName() {
      if (accessibleNameLocalizationKey != null) {
        return accessibleNameOverride == null ? "" : accessibleNameOverride;
      }
      if (accessibleNameOverride != null && !accessibleNameOverride.isEmpty()) {
        return accessibleNameOverride;
      }
      return derivedAccessibleName();
    }

    @Override
    public UiNode accessibleName(String name) {
      this.accessibleNameOverride = name;
      this.accessibleNameLocalizationKey = null;
      return this;
    }

    @Override
    public UiNode accessibleNameKey(String key) {
      this.accessibleNameLocalizationKey = key == null ? "" : key;
      this.accessibleNameOverride = "";
      return this;
    }

    void refreshAccessibleName(Localization localization) {
      if (accessibleNameLocalizationKey != null) {
        accessibleNameOverride = localization.tr(accessibleNameLocalizationKey);
      }
    }

    String derivedAccessibleName() {
      return "";
    }
  }

  final class SessionButton extends SessionRoot implements Button {
    String labelText;
    /** Opaque localization key when key-bound; {@code null} for literal factories. */
    String localizationKey;
    boolean enabled = true;
    TextStyle.Role role = TextStyle.Role.BODY;
    /** Named Theme Button variation; {@code null} keeps the session {@code button*} fill. */
    String variation;
    boolean selected;
    /** Optional icon texture path; {@code null} paints label only. */
    String iconPath;
    float iconTintR = 1f;
    float iconTintG = 1f;
    float iconTintB = 1f;
    float iconTintA = 1f;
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
    String derivedAccessibleName() {
      return labelText == null ? "" : labelText;
    }

    @Override
    public Button label(String value) {
      this.labelText = value == null ? "" : value;
      this.localizationKey = null;
      laidOut = false;
      return this;
    }

    @Override
    public Button labelKey(String key) {
      this.localizationKey = key == null ? "" : key;
      this.labelText = "";
      laidOut = false;
      return this;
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
    public Button variation(String name) {
      this.variation = name == null || name.isEmpty() ? null : name;
      laidOut = false;
      return this;
    }

    @Override
    public String variation() {
      return variation;
    }

    @Override
    public Button selected(boolean value) {
      this.selected = value;
      return this;
    }

    @Override
    public boolean selected() {
      return selected;
    }

    @Override
    public Button icon(String path) {
      this.iconPath = path == null || path.isEmpty() ? null : path;
      laidOut = false;
      return this;
    }

    boolean hasIcon() {
      return iconPath != null && !iconPath.isEmpty();
    }

    @Override
    public Button iconTint(float r, float g, float b, float a) {
      this.iconTintR = r;
      this.iconTintG = g;
      this.iconTintB = b;
      this.iconTintA = a;
      return this;
    }

    /** Fail closed before a blit is recorded when the icon path is missing or the cache is unwired. */
    void resolveIcon() {
      if (!hasIcon()) {
        return;
      }
      if (textures == null) {
        throw new EngineException("UiKit textures are not wired");
      }
      textures.resolve(iconPath);
    }

    @Override
    public boolean enabled() {
      return enabled;
    }
  }

  final class SessionLabel extends SessionRoot implements Label {
    String text;
    /** Opaque localization key when key-bound; {@code null} for literal factories. */
    String localizationKey;
    TextStyle.Role role = TextStyle.Role.BODY;
    /** When true, a width clamp grows height and paint does not ellipsize. */
    boolean wrap;
    /** True when a width clamp ellipsizes because wrap is off. */
    boolean ellipsize;
    boolean colorSet;
    float colorR = 1f;
    float colorG = 1f;
    float colorB = 1f;
    float colorA = 1f;
    boolean fillSet;
    float fillR;
    float fillG;
    float fillB;
    float fillA;
    String variation;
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
    String derivedAccessibleName() {
      return text == null ? "" : text;
    }

    @Override
    public Label text(String value) {
      this.text = value == null ? "" : value;
      this.localizationKey = null;
      laidOut = false;
      return this;
    }

    @Override
    public Label textKey(String key) {
      this.localizationKey = key == null ? "" : key;
      this.text = "";
      laidOut = false;
      return this;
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

    @Override
    public Label color(float r, float g, float b, float a) {
      requireFiniteRgba(r, g, b, a);
      this.colorSet = true;
      this.colorR = r;
      this.colorG = g;
      this.colorB = b;
      this.colorA = a;
      return this;
    }

    @Override
    public Label fill(float r, float g, float b, float a) {
      requireFiniteRgba(r, g, b, a);
      this.fillSet = true;
      this.fillR = r;
      this.fillG = g;
      this.fillB = b;
      this.fillA = a;
      return this;
    }

    @Override
    public Label variation(String name) {
      this.variation = name == null || name.isEmpty() ? null : name;
      laidOut = false;
      return this;
    }

    @Override
    public String variation() {
      return variation;
    }

    private void requireFiniteRgba(float r, float g, float b, float a) {
      if (!Float.isFinite(r) || !Float.isFinite(g) || !Float.isFinite(b) || !Float.isFinite(a)) {
        throw new EngineException("Label color/fill must be finite RGBA");
      }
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
    float tintR = 1f;
    float tintG = 1f;
    float tintB = 1f;
    float tintA = 1f;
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

    void requireSize() {
      if (widthLogical == null || heightLogical == null) {
        throw new EngineException("Image size unset: " + id);
      }
    }

    /** Fail closed before a blit is recorded when the path is missing or the cache is unwired. */
    void resolvePath() {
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

    @Override
    public Image tint(float r, float g, float b, float a) {
      this.tintR = r;
      this.tintG = g;
      this.tintB = b;
      this.tintA = a;
      return this;
    }
  }

  final class SessionColorRect extends SessionRoot implements ColorRect {
    /** {@code null} until {@link #size(float, float)}. Logical px, scaled by {@code uiScale}. */
    Float widthLogical;
    Float heightLogical;
    float r = 1f;
    float g = 1f;
    float b = 1f;
    float a = 1f;
    ColorRect.Shape shape = ColorRect.Shape.RECT;
    SessionRoot parentContainer;

    SessionColorRect(String id) {
      super(id);
    }

    float widthPx() {
      requireLayoutSize();
      return widthLogical * uiScale;
    }

    float heightPx() {
      requireLayoutSize();
      return heightLogical * uiScale;
    }

    void requireSize() {
      if (widthLogical == null || heightLogical == null) {
        throw new EngineException("ColorRect size unset: " + id);
      }
    }

    void requireLayoutSize() {
      requireSize();
      if (shape == ColorRect.Shape.CIRCLE && widthLogical.floatValue() != heightLogical.floatValue()) {
        throw new EngineException("ColorRect CIRCLE requires equal width and height: " + id);
      }
    }

    @Override
    public ColorRect size(float width, float height) {
      if (!Float.isFinite(width) || width < 0f || !Float.isFinite(height) || height < 0f) {
        throw new EngineException("ColorRect size must be finite and >= 0");
      }
      this.widthLogical = width;
      this.heightLogical = height;
      laidOut = false;
      return this;
    }

    @Override
    public ColorRect color(float r, float g, float b, float a) {
      if (!Float.isFinite(r) || !Float.isFinite(g) || !Float.isFinite(b) || !Float.isFinite(a)) {
        throw new EngineException("ColorRect color must be finite");
      }
      this.r = r;
      this.g = g;
      this.b = b;
      this.a = a;
      return this;
    }

    @Override
    public ColorRect shape(ColorRect.Shape shape) {
      this.shape = shape == null ? ColorRect.Shape.RECT : shape;
      laidOut = false;
      return this;
    }
  }

  final class SessionToggle extends SessionRoot implements Toggle {
    boolean checked;
    boolean enabled = true;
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
    boolean enabled = true;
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
    String text = "";
    String placeholder = "";
    private final String localizationKey;
    int caret;
    int selectionAnchor;
    float scrollX;
    boolean enabled = true;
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
      moveCaret(delta, false);
    }

    void moveCaret(int delta, boolean extend) {
      if (!extend && hasSelection() && delta != 0) {
        caret = delta < 0 ? selectionMin() : selectionMax();
        collapseSelection();
        return;
      }
      int next = caret + delta;
      if (next < 0) {
        next = 0;
      }
      if (next > text.length()) {
        next = text.length();
      }
      caret = next;
      if (!extend) {
        selectionAnchor = caret;
      }
      keepCaretVisible();
    }

    int clampIndex(int index) {
      if (index < 0) {
        return 0;
      }
      if (index > text.length()) {
        return text.length();
      }
      return index;
    }

    void collapseSelection() {
      selectionAnchor = caret;
    }

    boolean hasSelection() {
      return selectionAnchor != caret;
    }

    int selectionMin() {
      return Math.min(selectionAnchor, caret);
    }

    int selectionMax() {
      return Math.max(selectionAnchor, caret);
    }

    void placeCaretAtX(float pointerX, boolean extend) {
      if (bounds == null || measureUnavailable()) {
        return;
      }
      int index = caretIndexAt(pointerX);
      caret = index;
      if (!extend) {
        selectionAnchor = caret;
      }
      keepCaretVisible();
    }

    int caretIndexAt(float pointerX) {
      float pad = UiSession.BUTTON_PAD * 0.5f * UiSession.this.uiScale;
      float localX = pointerX - bounds.x - pad + scrollX;
      if (localX <= 0f || text.isEmpty()) {
        return 0;
      }
      float previous = 0f;
      for (int i = 1; i <= text.length(); i++) {
        float next = UiSession.this.measure.advance(text.substring(0, i), TextStyle.Role.BODY);
        float mid = (previous + next) * 0.5f;
        if (localX < mid) {
          return i - 1;
        }
        previous = next;
      }
      return text.length();
    }

    boolean measureUnavailable() {
      return UiSession.this.measure == null;
    }

    void keepCaretVisible() {
      if (bounds == null || measureUnavailable()) {
        return;
      }
      float pad = UiSession.BUTTON_PAD * 0.5f * UiSession.this.uiScale;
      float contentW = Math.max(0f, bounds.width - pad * 2f);
      float caretAdvance;
      float textAdvance;
      try {
        caretAdvance =
            text.isEmpty()
                ? 0f
                : UiSession.this.measure.advance(
                    text.substring(0, Math.min(caret, text.length())), TextStyle.Role.BODY);
        textAdvance =
            text.isEmpty() ? 0f : UiSession.this.measure.advance(text, TextStyle.Role.BODY);
      } catch (EngineException ignored) {
        return;
      }
      if (caretAdvance - scrollX > contentW) {
        scrollX = caretAdvance - contentW;
      }
      if (caretAdvance - scrollX < 0f) {
        scrollX = caretAdvance;
      }
      float maxScroll = Math.max(0f, textAdvance - contentW);
      if (scrollX > maxScroll) {
        scrollX = maxScroll;
      }
      if (scrollX < 0f) {
        scrollX = 0f;
      }
    }

    void deleteSelection() {
      if (!hasSelection()) {
        return;
      }
      int start = selectionMin();
      int end = selectionMax();
      text = text.substring(0, start) + text.substring(end);
      caret = start;
      collapseSelection();
      keepCaretVisible();
      recorder.onText(id, text);
    }

    /** Inserts {@code chunk} at the caret and advances the caret. Records {@code Kind.TEXT}. */
    void insertAtCaret(String chunk) {
      if (chunk == null || chunk.isEmpty()) {
        return;
      }
      if (hasSelection()) {
        deleteSelection();
      }
      String before = text.substring(0, caret);
      String after = text.substring(caret);
      text = before + chunk + after;
      caret += chunk.length();
      collapseSelection();
      keepCaretVisible();
      recorder.onText(id, text);
    }

    /** Deletes one character before the caret when possible. Records {@code Kind.TEXT}. */
    void deleteBeforeCaret() {
      if (hasSelection()) {
        deleteSelection();
        return;
      }
      if (caret <= 0) {
        return;
      }
      text = text.substring(0, caret - 1) + text.substring(caret);
      caret--;
      collapseSelection();
      keepCaretVisible();
      recorder.onText(id, text);
    }

    /** Deletes the character after the caret, or the selection. Records {@code Kind.TEXT}. */
    void deleteAfterCaret() {
      if (hasSelection()) {
        deleteSelection();
        return;
      }
      if (caret >= text.length()) {
        return;
      }
      text = text.substring(0, caret) + text.substring(caret + 1);
      collapseSelection();
      keepCaretVisible();
      recorder.onText(id, text);
    }

    void caretTo(int index, boolean extend) {
      caret = clampIndex(index);
      if (!extend) {
        collapseSelection();
      }
      keepCaretVisible();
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
    String derivedAccessibleName() {
      if (text != null && !text.isEmpty()) {
        return text;
      }
      return placeholder == null ? "" : placeholder;
    }

    @Override
    public TextField text(String value) {
      this.text = value == null ? "" : value;
      if (caret > this.text.length()) {
        caret = this.text.length();
      }
      if (selectionAnchor > this.text.length()) {
        selectionAnchor = this.text.length();
      }
      keepCaretVisible();
      recorder.onText(id, this.text);
      return this;
    }

    @Override
    public int caret() {
      return caret;
    }

    @Override
    public TextField caret(int index) {
      caret = clampIndex(index);
      collapseSelection();
      keepCaretVisible();
      return this;
    }

    @Override
    public int selectionAnchor() {
      return selectionAnchor;
    }

    @Override
    public TextField selectionAnchor(int index) {
      selectionAnchor = clampIndex(index);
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
    String labelText;
    /** Opaque localization key when key-bound; {@code null} for literal factories. */
    String localizationKey;
    boolean checked;
    boolean enabled = true;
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
    String derivedAccessibleName() {
      return labelText == null ? "" : labelText;
    }

    @Override
    public CheckBox label(String value) {
      this.labelText = value == null ? "" : value;
      this.localizationKey = null;
      laidOut = false;
      return this;
    }

    @Override
    public CheckBox labelKey(String key) {
      this.localizationKey = key == null ? "" : key;
      this.labelText = "";
      laidOut = false;
      return this;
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
    String labelText;
    /** Opaque localization key when key-bound; {@code null} for literal factories. */
    String localizationKey;
    boolean selected;
    boolean enabled = true;
    /** Named Theme Radio variation; {@code null} keeps the default ring and label. */
    String variation;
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
    String derivedAccessibleName() {
      return labelText == null ? "" : labelText;
    }

    @Override
    public Radio label(String value) {
      this.labelText = value == null ? "" : value;
      this.localizationKey = null;
      laidOut = false;
      return this;
    }

    @Override
    public Radio labelKey(String key) {
      this.localizationKey = key == null ? "" : key;
      this.labelText = "";
      laidOut = false;
      return this;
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
    public Radio variation(String name) {
      this.variation = name == null || name.isEmpty() ? null : name;
      laidOut = false;
      return this;
    }

    @Override
    public String variation() {
      return variation;
    }

    @Override
    public boolean enabled() {
      return enabled;
    }
  }

  final class SessionRadioGroup extends SessionRoot implements RadioGroup {
    final List<SessionRadio> radios = new ArrayList<SessionRadio>();
    SessionRoot parentContainer;
    RadioGroup.Orientation orientation = RadioGroup.Orientation.VERTICAL;
    boolean wrap;
    private String selectedId;

    SessionRadioGroup(String id) {
      super(id);
    }

    @Override
    public RadioGroup orientation(RadioGroup.Orientation next) {
      this.orientation =
          next == null ? RadioGroup.Orientation.VERTICAL : next;
      laidOut = false;
      return this;
    }

    @Override
    public RadioGroup.Orientation orientation() {
      return orientation;
    }

    @Override
    public RadioGroup wrap(boolean wrap) {
      this.wrap = wrap;
      laidOut = false;
      return this;
    }

    @Override
    public boolean wrap() {
      return wrap;
    }

    @Override
    public RadioGroup add(Radio radio) {
      if (!(radio instanceof SessionRadio) || !owned.containsKey((SessionRoot) radio)) {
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
    public RadioGroup remove(Radio radio) {
      if (!(radio instanceof SessionRadio) || !owned.containsKey((SessionRoot) radio)) {
        throw new EngineException("RadioGroup.remove accepts only session Radio leaves");
      }
      SessionRadio leaf = (SessionRadio) radio;
      if (!radios.remove(leaf)) {
        throw new EngineException("remove requires a child of this container");
      }
      dropIds(leaf);
      clearBounds(leaf);
      disposeTree(leaf);
      ownedRemove(leaf);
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
    final List<SessionRoot> children = new ArrayList<SessionRoot>();
    float padLogical;
    SessionRoot parentContainer;

    SessionPanel(String id) {
      super(id);
    }

    @Override
    public Panel add(UiNode child) {
      addChild(this, children, child);
      return this;
    }

    @Override
    public Panel remove(UiNode child) {
      removeChild(this, children, child);
      return this;
    }

    @Override
    public Label label(String labelId, String text) {
      claimId(labelId);
      SessionLabel child = new SessionLabel(labelId, text == null ? "" : text, null);
      own(child);
      child.parentContainer = this;
      labels.add(child);
      children.add(child);
      recorder.onCreate(labelId, UiLeafType.LABEL);
      return child;
    }

    @Override
    public Label labelKey(String labelId, String key) {
      claimId(labelId);
      SessionLabel child = new SessionLabel(labelId, "", key == null ? "" : key);
      own(child);
      child.parentContainer = this;
      labels.add(child);
      children.add(child);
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
    public VBox remove(UiNode child) {
      removeChild(this, children, child);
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
    public HBox remove(UiNode child) {
      removeChild(this, children, child);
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
    public Grid remove(UiNode child) {
      removeChild(this, children, child);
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
      SessionRoot next = requireOwned(node);
      if (next instanceof SessionModal) {
        throw new EngineException("nested Modal is not allowed");
      }
      if (child != null && child != next) {
        throw new EngineException("Scroll already has a child");
      }
      reparent(next, this);
      child = next;
      laidOut = false;
      return this;
    }

    @Override
    public Scroll remove(UiNode node) {
      SessionRoot next = requireOwned(node);
      if (child != next) {
        throw new EngineException("remove requires a child of this container");
      }
      child = null;
      dropIds(next);
      clearBounds(next);
      disposeTree(next);
      ownedRemove(next);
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

  final class SessionDropdownItem extends SessionRoot implements Focusable {
    String labelText;
    final String localizationKey;
    final SessionDropdown dropdown;
    boolean enabled = true;

    SessionDropdownItem(String id, String labelText, String localizationKey, SessionDropdown dropdown) {
      super(id);
      this.labelText = labelText;
      this.localizationKey = localizationKey;
      this.dropdown = dropdown;
    }

    void refreshLocalized(Localization localization) {
      if (localizationKey != null) {
        labelText = localization.tr(localizationKey);
      }
    }

    @Override
    String derivedAccessibleName() {
      return labelText == null ? "" : labelText;
    }

    @Override
    public boolean enabled() {
      return enabled && dropdown.enabled;
    }
  }

  final class SessionDropdown extends SessionRoot implements Dropdown {
    final java.util.List<SessionDropdownItem> items = new ArrayList<SessionDropdownItem>();
    SessionRoot parentContainer;
    String selectedId;
    final String localizationKey;
    String placeholder = "";
    boolean open;
    boolean enabled = true;
    UiBounds popupBounds;
    float popupOffset;
    float popupContentHeight;

    SessionDropdown(String id, String localizationKey) {
      super(id);
      this.localizationKey = localizationKey;
    }

    void refreshLocalized(Localization localization) {
      if (localizationKey != null) {
        placeholder = localization.tr(localizationKey);
      }
      for (SessionDropdownItem item : items) {
        item.refreshTooltip(localization);
        item.refreshAccessibleName(localization);
        item.refreshLocalized(localization);
      }
    }

    SessionDropdownItem findItem(String id) {
      if (id == null) {
        return null;
      }
      for (SessionDropdownItem item : items) {
        if (id.equals(item.id)) {
          return item;
        }
      }
      return null;
    }

    void pick(SessionDropdownItem item) {
      selectedId = item.id;
      recorder.onActivate(item.id);
      closePopup();
    }

    void closePopup() {
      open = false;
      popupBounds = null;
      popupOffset = 0f;
      if (openDropdown == this) {
        openDropdown = null;
      }
      laidOut = false;
    }

    @Override
    public Dropdown item(String itemId, String label) {
      return addItem(itemId, label == null ? "" : label, null);
    }

    @Override
    public Dropdown itemKey(String itemId, String key) {
      return addItem(itemId, "", key == null ? "" : key);
    }

    private Dropdown addItem(String itemId, String label, String key) {
      claimId(itemId);
      SessionDropdownItem item = new SessionDropdownItem(itemId, label, key, this);
      own(item);
      items.add(item);
      recorder.onCreate(itemId, UiLeafType.BUTTON);
      if (selectedId == null) {
        selectedId = itemId;
      }
      laidOut = false;
      return this;
    }

    @Override
    public Dropdown selected(String id) {
      if (findItem(id) != null) {
        selectedId = id;
      }
      return this;
    }

    @Override
    public String selectedId() {
      return selectedId;
    }

    @Override
    public String selected() {
      SessionDropdownItem item = findItem(selectedId);
      if (item != null) {
        return item.labelText == null ? "" : item.labelText;
      }
      return placeholder == null ? "" : placeholder;
    }

    @Override
    String derivedAccessibleName() {
      return selected();
    }

    @Override
    public boolean open() {
      return open;
    }

    @Override
    public Dropdown open(boolean open) {
      if (open) {
        if (openDropdown != null && openDropdown != this) {
          openDropdown.closePopup();
        }
        this.open = true;
        openDropdown = this;
      } else {
        closePopup();
      }
      laidOut = false;
      return this;
    }

    @Override
    public Dropdown enabled(boolean enabled) {
      this.enabled = enabled;
      return this;
    }

    @Override
    public boolean enabled() {
      return enabled;
    }
  }

  final class SessionListItem extends SessionRoot implements Focusable {
    String labelText;
    final String localizationKey;
    final SessionList list;
    boolean enabled = true;

    SessionListItem(String id, String labelText, String localizationKey, SessionList list) {
      super(id);
      this.labelText = labelText;
      this.localizationKey = localizationKey;
      this.list = list;
    }

    void refreshLocalized(Localization localization) {
      if (localizationKey != null) {
        labelText = localization.tr(localizationKey);
      }
    }

    @Override
    String derivedAccessibleName() {
      return labelText == null ? "" : labelText;
    }

    @Override
    public boolean enabled() {
      return enabled;
    }
  }

  final class SessionList extends SessionRoot implements io.github.worldsmiths.core.ui.List {
    final java.util.List<SessionListItem> items = new ArrayList<SessionListItem>();
    SessionRoot parentContainer;
    String selectedId;
    boolean followFocus = true;
    float requestedViewportHeight;
    float mainOffset;
    float contentHeight;

    SessionList(String id) {
      super(id);
    }

    void refreshLocalized(Localization localization) {
      for (SessionListItem item : items) {
        item.refreshTooltip(localization);
        item.refreshAccessibleName(localization);
        item.refreshLocalized(localization);
      }
    }

    SessionListItem findItem(String id) {
      if (id == null) {
        return null;
      }
      for (SessionListItem item : items) {
        if (id.equals(item.id)) {
          return item;
        }
      }
      return null;
    }

    void select(SessionListItem item, UiRecorder recorder) {
      selectedId = item.id;
      recorder.onActivate(item.id);
    }

    @Override
    String derivedAccessibleName() {
      SessionListItem item = findItem(selectedId);
      if (item == null || item.labelText == null) {
        return "";
      }
      return item.labelText;
    }

    @Override
    public io.github.worldsmiths.core.ui.List item(String itemId, String label) {
      return addItem(itemId, label == null ? "" : label, null);
    }

    @Override
    public io.github.worldsmiths.core.ui.List itemKey(String itemId, String key) {
      return addItem(itemId, "", key == null ? "" : key);
    }

    private io.github.worldsmiths.core.ui.List addItem(String itemId, String label, String key) {
      claimId(itemId);
      SessionListItem item = new SessionListItem(itemId, label, key, this);
      own(item);
      items.add(item);
      recorder.onCreate(itemId, UiLeafType.BUTTON);
      laidOut = false;
      return this;
    }

    @Override
    public io.github.worldsmiths.core.ui.List selected(String id) {
      if (findItem(id) != null) {
        selectedId = id;
      }
      return this;
    }

    @Override
    public String selectedId() {
      return selectedId;
    }

    @Override
    public boolean followFocus() {
      return followFocus;
    }

    @Override
    public io.github.worldsmiths.core.ui.List followFocus(boolean enabled) {
      this.followFocus = enabled;
      return this;
    }

    @Override
    public float viewportHeight() {
      return requestedViewportHeight;
    }

    @Override
    public io.github.worldsmiths.core.ui.List viewportHeight(float height) {
      this.requestedViewportHeight = height;
      laidOut = false;
      return this;
    }
  }

  final class SessionTab extends SessionRoot implements Focusable {
    String labelText;
    final String localizationKey;
    final SessionTabs tabs;
    SessionRoot page;
    boolean enabled = true;

    SessionTab(String id, String labelText, String localizationKey, SessionTabs tabs) {
      super(id);
      this.labelText = labelText;
      this.localizationKey = localizationKey;
      this.tabs = tabs;
    }

    void refreshLocalized(Localization localization) {
      if (localizationKey != null) {
        labelText = localization.tr(localizationKey);
      }
    }

    @Override
    String derivedAccessibleName() {
      return labelText == null ? "" : labelText;
    }

    @Override
    public boolean enabled() {
      return enabled;
    }
  }

  final class SessionTabs extends SessionRoot implements Tabs {
    final java.util.List<SessionTab> tabs = new ArrayList<SessionTab>();
    SessionRoot parentContainer;
    String selectedId;

    SessionTabs(String id) {
      super(id);
    }

    @Override
    String derivedAccessibleName() {
      SessionTab tab = findTab(selectedId);
      if (tab == null || tab.labelText == null) {
        return "";
      }
      return tab.labelText;
    }

    void refreshLocalized(Localization localization) {
      for (SessionTab tab : tabs) {
        tab.refreshLocalized(localization);
        tab.refreshTooltip(localization);
        tab.refreshAccessibleName(localization);
        if (tab.page != null) {
          refreshLocalizedNode(tab.page, localization);
        }
      }
    }

    SessionTab findTab(String id) {
      if (id == null) {
        return null;
      }
      for (SessionTab tab : tabs) {
        if (id.equals(tab.id)) {
          return tab;
        }
      }
      return null;
    }

    SessionRoot selectedPage() {
      SessionTab tab = findTab(selectedId);
      return tab == null ? null : tab.page;
    }

    void applyPageVisibility() {
      for (SessionTab tab : tabs) {
        if (tab.page != null) {
          tab.page.visible = tab.id.equals(selectedId);
        }
      }
    }

    void select(String tabId, UiRecorder recorder) {
      if (findTab(tabId) == null) {
        return;
      }
      selectedId = tabId;
      applyPageVisibility();
      laidOut = false;
      if (recorder != null) {
        recorder.onActivate(tabId);
      }
    }

    private Tabs addTab(String tabId, String label, String key) {
      claimId(tabId);
      SessionTab tab = new SessionTab(tabId, label, key, this);
      own(tab);
      tabs.add(tab);
      recorder.onCreate(tabId, UiLeafType.BUTTON);
      if (selectedId == null) {
        selectedId = tabId;
      }
      applyPageVisibility();
      laidOut = false;
      return this;
    }

    @Override
    public Tabs tab(String tabId, String label) {
      return addTab(tabId, label == null ? "" : label, null);
    }

    @Override
    public Tabs tabKey(String tabId, String key) {
      return addTab(tabId, "", key == null ? "" : key);
    }

    @Override
    public Tabs page(String tabId, UiNode page) {
      SessionTab tab = findTab(tabId);
      if (tab == null) {
        throw new EngineException("tabs page requires an existing tab id");
      }
      SessionRoot child = requireOwned(page);
      if (child instanceof SessionModal) {
        throw new EngineException("nested Modal is not allowed");
      }
      if (child == this || child instanceof SessionTab) {
        throw new EngineException("tabs page cannot host the tabs control itself");
      }
      reparent(child, this);
      tab.page = child;
      applyPageVisibility();
      laidOut = false;
      return this;
    }

    @Override
    public Tabs selected(String tabId) {
      select(tabId, null);
      return this;
    }

    @Override
    public String selectedId() {
      return selectedId;
    }
  }

  final class SessionModal extends SessionRoot implements ModalOverlay {
    final List<SessionRoot> children = new ArrayList<SessionRoot>();
    SessionButton dismiss;
    SessionRoot parentContainer;
    boolean dismissOnCancel = true;

    SessionModal(String id) {
      super(id);
    }

    @Override
    public ModalOverlay add(UiNode child) {
      addChild(this, children, child);
      return this;
    }

    @Override
    public ModalOverlay remove(UiNode child) {
      removeChild(this, children, child);
      return this;
    }

    @Override
    public ModalOverlay dismissOnCancel(boolean dismissOnCancel) {
      this.dismissOnCancel = dismissOnCancel;
      return this;
    }

    @Override
    public boolean dismissOnCancel() {
      return dismissOnCancel;
    }

    @Override
    public Button dismiss(String dismissId, String label) {
      claimId(dismissId);
      dismiss = new SessionButton(dismissId, label == null ? "" : label, null);
      own(dismiss);
      recorder.onCreate(dismissId, UiLeafType.BUTTON);
      return dismiss;
    }

    @Override
    public Button dismissKey(String dismissId, String key) {
      claimId(dismissId);
      dismiss = new SessionButton(dismissId, "", key == null ? "" : key);
      own(dismiss);
      recorder.onCreate(dismissId, UiLeafType.BUTTON);
      return dismiss;
    }
  }

  final class SessionFocusScope implements FocusScope {
    private final List<Focusable> ring = new ArrayList<Focusable>();
    private final List<Focusable> authorOrder = new ArrayList<Focusable>();
    private int index = -1;
    private SessionSlider pointerDragSlider;

    void reset() {
      Focusable previous = focusedLeaf();
      ring.clear();
      authorOrder.clear();
      index = -1;
      pointerDragSlider = null;
      syncTextFocus(previous, null);
    }

    void collectFromLayout() {
      List<Focusable> collected = new ArrayList<Focusable>();
      if (openDropdown != null && openDropdown.open) {
        for (SessionDropdownItem item : openDropdown.items) {
          collectFocusables(item, collected);
        }
        if (collected.isEmpty()) {
          collected.add(openDropdown);
        }
      } else {
        SessionModal capturing = capturingModal();
        if (capturing != null) {
          collectFocusables(capturing, collected);
        } else {
          for (SessionRoot root : roots) {
            collectFocusables(root, collected);
          }
        }
      }
      String previousId = focusedId();
      Focusable previous = focusedLeaf();
      ring.clear();
      if (!authorOrder.isEmpty()) {
        for (Focusable authored : authorOrder) {
          if (collected.contains(authored) && !ring.contains(authored)) {
            ring.add(authored);
          }
        }
        for (Focusable leaf : collected) {
          if (!ring.contains(leaf)) {
            ring.add(leaf);
          }
        }
      } else {
        ring.addAll(collected);
      }
      index = -1;
      if (previousId != null) {
        for (int i = 0; i < ring.size(); i++) {
          if (previousId.equals(ring.get(i).id())) {
            index = i;
            break;
          }
        }
      }
      if (index < 0 && !ring.isEmpty()) {
        index = firstFocusableIndex();
      }
      Focusable next = focusedLeaf();
      if (next instanceof SessionTextField && input == null) {
        index = -1;
        next = null;
      }
      if (previous != next) {
        if (next != null) {
          recorder.onFocus(next.id());
        }
        syncTextFocus(previous, next);
      }
    }

    private int firstFocusableIndex() {
      for (int i = 0; i < ring.size(); i++) {
        if (ring.get(i).enabled()) {
          return i;
        }
      }
      return ring.isEmpty() ? -1 : 0;
    }

    void focusLeaf(Focusable leaf) {
      if (leaf == null) {
        return;
      }
      Focusable previous = focusedLeaf();
      int at = ring.indexOf(leaf);
      if (at < 0) {
        return;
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
          && !(focusable instanceof SessionRadio)
          && !(focusable instanceof SessionDropdown)
          && !(focusable instanceof SessionDropdownItem)
          && !(focusable instanceof SessionListItem)
          && !(focusable instanceof SessionTab)) {
        return;
      }
      if (!authorOrder.contains(focusable)) {
        authorOrder.add(focusable);
      }
      if (!ring.contains(focusable)) {
        Focusable previous = focusedLeaf();
        ring.add(focusable);
        if (index < 0) {
          index = 0;
          recorder.onFocus(focusable.id());
          syncTextFocus(previous, focusable);
        }
      } else {
        ring.remove(focusable);
        ring.add(focusable);
      }
    }

    @Override
    public void focus(String id) {
      if (!laidOut) {
        layout();
      }
      SessionRoot node = findById(id);
      if (node == null || !(node instanceof Focusable)) {
        throw new EngineException("unknown focus id: " + id);
      }
      if (!isEffectivelyVisible(node)) {
        throw new EngineException("hidden focus id: " + id);
      }
      Focusable leaf = (Focusable) node;
      if (!ring.contains(leaf)) {
        throw new EngineException("unknown focus id: " + id);
      }
      focusLeaf(leaf);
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
      if (!moveInGrid(0, -1) && !moveInRadioGroup(0, -1) && !moveInVBox(-1)) {
        focusPrev();
      }
    }

    @Override
    public void focusDown() {
      if (!moveInGrid(0, 1) && !moveInRadioGroup(0, 1) && !moveInVBox(1)) {
        focusNext();
      }
    }

    @Override
    public void focusLeft() {
      if (stepFocusedSlider(-1) || stepFocusedTextField(-1)) {
        return;
      }
      if (!moveInGrid(-1, 0) && !moveInRadioGroup(-1, 0)) {
        moveInHBox(-1);
      }
    }

    @Override
    public void focusRight() {
      if (stepFocusedSlider(1) || stepFocusedTextField(1)) {
        return;
      }
      if (!moveInGrid(1, 0) && !moveInRadioGroup(1, 0)) {
        moveInHBox(1);
      }
    }

    /**
     * Spatial walk inside a horizontal or wrapped {@link SessionRadioGroup}. Returns true when the
     * focused leaf sits in such a group so default VBox-order walking is skipped.
     */
    private boolean moveInRadioGroup(int dCol, int dRow) {
      if (ring.isEmpty() || index < 0) {
        return false;
      }
      Focusable focused = ring.get(index);
      SessionRoot parent = parentOf(focused);
      if (!(parent instanceof SessionRadioGroup)) {
        return false;
      }
      SessionRadioGroup group = (SessionRadioGroup) parent;
      boolean horizontal = group.orientation == RadioGroup.Orientation.HORIZONTAL;
      if (!horizontal) {
        return false;
      }
      if (!(focused instanceof SessionRadio) || ((SessionRadio) focused).bounds == null) {
        return true;
      }
      SessionRadio current = (SessionRadio) focused;
      SessionRadio best = null;
      float bestScore = Float.POSITIVE_INFINITY;
      for (SessionRadio radio : group.radios) {
        if (radio == current || !radio.visible || radio.bounds == null) {
          continue;
        }
        if (!ring.contains(radio) || !radio.enabled()) {
          continue;
        }
        float dx = radio.bounds.centerX() - current.bounds.centerX();
        float dy = radio.bounds.centerY() - current.bounds.centerY();
        if (dCol < 0 && dx >= -0.5f) {
          continue;
        }
        if (dCol > 0 && dx <= 0.5f) {
          continue;
        }
        if (dRow < 0 && dy >= -0.5f) {
          continue;
        }
        if (dRow > 0 && dy <= 0.5f) {
          continue;
        }
        if (dCol != 0 && Math.abs(dy) > Math.max(current.bounds.height, radio.bounds.height) * 0.5f) {
          continue;
        }
        float score;
        if (dCol != 0) {
          score = Math.abs(dx) + Math.abs(dy) * 4f;
        } else {
          score = Math.abs(dy) + Math.abs(dx) * 2f;
        }
        if (score < bestScore) {
          bestScore = score;
          best = radio;
        }
      }
      if (best == null) {
        return true;
      }
      Focusable previous = focused;
      index = ring.indexOf(best);
      recorder.onFocus(best.id());
      syncTextFocus(previous, best);
      followFocusIntoView(best);
      return true;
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
      field.moveCaret(direction, shiftHeld());
      return true;
    }

    private boolean shiftHeld() {
      Input src = UiSession.this.input;
      return src != null
          && (src.isKeyDown(io.github.worldsmiths.core.Key.SHIFT_LEFT)
              || src.isKeyDown(io.github.worldsmiths.core.Key.SHIFT_RIGHT));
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
      if (focusable instanceof SessionDropdown) {
        return ((SessionDropdown) focusable).parentContainer;
      }
      if (focusable instanceof SessionListItem) {
        return ((SessionListItem) focusable).list;
      }
      if (focusable instanceof SessionTab) {
        return ((SessionTab) focusable).tabs;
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
      if (focused instanceof SessionDropdown) {
        SessionDropdown dropdown = (SessionDropdown) focused;
        dropdown.open(!dropdown.open);
        recorder.onActivate(dropdown.id);
        return new UiHit(dropdown.id, true);
      }
      if (focused instanceof SessionDropdownItem) {
        SessionDropdownItem item = (SessionDropdownItem) focused;
        item.dropdown.pick(item);
        return new UiHit(item.id, true);
      }
      if (focused instanceof SessionListItem) {
        SessionListItem item = (SessionListItem) focused;
        item.list.select(item, recorder);
        return new UiHit(item.id, true);
      }
      if (focused instanceof SessionTab) {
        SessionTab tab = (SessionTab) focused;
        tab.tabs.select(tab.id, recorder);
        return new UiHit(tab.id, true);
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

    void rejectIfUpdateConsumedText(Input candidate) {
      UiSession.this.rejectIfUpdateConsumedText(candidate);
    }

    void markTextConsumedByPoll(Input candidate) {
      UiSession.this.markTextConsumed(candidate, false);
    }

    float clockSeconds() {
      return UiSession.this.clockSeconds();
    }

    void armTextRepeat(Key key, float now) {
      UiSession.this.textRepeatKey = key;
      UiSession.this.textRepeatNextSeconds = now + TEXT_REPEAT_DELAY;
    }

    void clearTextRepeat(Key key) {
      if (UiSession.this.textRepeatKey == key) {
        UiSession.this.textRepeatKey = null;
      }
    }

    boolean textRepeatDue(Key key, float now) {
      return UiSession.this.textRepeatKey == key && now + 0.0001f >= UiSession.this.textRepeatNextSeconds;
    }

    void advanceTextRepeat(float now) {
      UiSession.this.textRepeatNextSeconds = now + TEXT_REPEAT_INTERVAL;
    }
  }
}
