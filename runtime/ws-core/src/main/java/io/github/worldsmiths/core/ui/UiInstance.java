package io.github.worldsmiths.core.ui;

import java.util.List;

/**
 * Handle from {@link UiKit#add(String)}, {@link UiKit#add(PackedUi)}, or {@link
 * UiKit#instance(PackedUi, String, UiNode)}. {@link #dispose()} unloads only the widgets this
 * handle attached. Idempotent, including after {@link UiKit#clear()} or replace-{@link
 * UiKit#load(String)}. Handle {@link #find(String)} uses the document id local to this copy.
 */
public final class UiInstance {
  interface Disposer {
    void dispose(UiInstance instance);
  }

  interface Finder {
    UiNode findById(String id);
  }

  private final Disposer disposer;
  private final Finder finder;
  final List<UiSession.SessionRoot> roots;
  final UiSession.SessionRoot graft;
  final String prefix;
  private boolean disposed;

  UiInstance(
      Disposer disposer,
      Finder finder,
      List<UiSession.SessionRoot> roots,
      UiSession.SessionRoot graft,
      String prefix) {
    if (disposer == null) {
      throw new NullPointerException("disposer");
    }
    this.disposer = disposer;
    this.finder = finder;
    this.roots = roots;
    this.graft = graft;
    this.prefix = prefix;
  }

  /**
   * Drops only the widgets this handle attached. The rest of the live tree stays. A later call, or a
   * call after {@link UiKit#clear()} or replace-{@link UiKit#load(String)}, is a no-op.
   */
  public void dispose() {
    if (disposed) {
      return;
    }
    disposed = true;
    disposer.dispose(this);
  }

  /**
   * Widget whose document id equals {@code id} inside this copy. After prefix rewrite, kit lookup
   * uses {@code prefix + "/" + id}. Returns {@code null} on a miss, blank id, or after dispose.
   */
  public UiNode find(String id) {
    if (disposed || finder == null || id == null || id.isEmpty()) {
      return null;
    }
    String liveId = prefix == null || prefix.isEmpty() ? id : prefix + "/" + id;
    UiNode node = finder.findById(liveId);
    return owns(node) ? node : null;
  }

  /** Typed lookup of a {@link Button} inside this copy. Null on a miss or wrong type. */
  public Button findButton(String id) {
    return typed(id, Button.class);
  }

  /** Typed lookup of a {@link Toggle} inside this copy. Null on a miss or wrong type. */
  public Toggle findToggle(String id) {
    return typed(id, Toggle.class);
  }

  /** Typed lookup of a {@link Label} inside this copy. Null on a miss or wrong type. */
  public Label findLabel(String id) {
    return typed(id, Label.class);
  }

  /** Typed lookup of a {@link Slider} inside this copy. Null on a miss or wrong type. */
  public Slider findSlider(String id) {
    return typed(id, Slider.class);
  }

  /** Typed lookup of a {@link CheckBox} inside this copy. Null on a miss or wrong type. */
  public CheckBox findCheckBox(String id) {
    return typed(id, CheckBox.class);
  }

  /** Typed lookup of a {@link Dropdown} inside this copy. Null on a miss or wrong type. */
  public Dropdown findDropdown(String id) {
    return typed(id, Dropdown.class);
  }

  /** Typed lookup of a {@link Panel} inside this copy. Null on a miss or wrong type. */
  public Panel findPanel(String id) {
    return typed(id, Panel.class);
  }

  /** Typed lookup of a {@link VBox} inside this copy. Null on a miss or wrong type. */
  public VBox findVBox(String id) {
    return typed(id, VBox.class);
  }

  /** Typed lookup of an {@link HBox} inside this copy. Null on a miss or wrong type. */
  public HBox findHBox(String id) {
    return typed(id, HBox.class);
  }

  /** Typed lookup of a {@link Grid} inside this copy. Null on a miss or wrong type. */
  public Grid findGrid(String id) {
    return typed(id, Grid.class);
  }

  /** Typed lookup of a {@link ModalOverlay} inside this copy. Null on a miss or wrong type. */
  public ModalOverlay findModal(String id) {
    return typed(id, ModalOverlay.class);
  }

  /** Typed lookup of an {@link Image} inside this copy. Null on a miss or wrong type. */
  public Image findImage(String id) {
    return typed(id, Image.class);
  }

  /** Typed lookup of a {@link ColorRect} inside this copy. Null on a miss or wrong type. */
  public ColorRect findColorRect(String id) {
    return typed(id, ColorRect.class);
  }

  /** Typed lookup of a {@link ProgressBar} inside this copy. Null on a miss or wrong type. */
  public ProgressBar findProgress(String id) {
    return typed(id, ProgressBar.class);
  }

  /** Typed lookup of a {@link TextField} inside this copy. Null on a miss or wrong type. */
  public TextField findTextField(String id) {
    return typed(id, TextField.class);
  }

  /** Typed lookup of a {@link RadioGroup} inside this copy. Null on a miss or wrong type. */
  public RadioGroup findRadioGroup(String id) {
    return typed(id, RadioGroup.class);
  }

  /** Typed lookup of a {@link Radio} inside this copy. Null on a miss or wrong type. */
  public Radio findRadio(String id) {
    return typed(id, Radio.class);
  }

  /** Typed lookup of a {@link Scroll} inside this copy. Null on a miss or wrong type. */
  public Scroll findScroll(String id) {
    return typed(id, Scroll.class);
  }

  /** Typed lookup of a {@link List} inside this copy. Null on a miss or wrong type. */
  public List findList(String id) {
    return typed(id, List.class);
  }

  /** Typed lookup of {@link Tabs} inside this copy. Null on a miss or wrong type. */
  public Tabs findTabs(String id) {
    return typed(id, Tabs.class);
  }

  /** Typed lookup of a {@link Spacer} inside this copy. Null on a miss or wrong type. */
  public Spacer findSpacer(String id) {
    return typed(id, Spacer.class);
  }

  private <T> T typed(String id, Class<T> type) {
    UiNode node = find(id);
    return type.isInstance(node) ? type.cast(node) : null;
  }

  private boolean owns(UiNode node) {
    if (!(node instanceof UiSession.SessionRoot)) {
      return false;
    }
    UiSession.SessionRoot root = (UiSession.SessionRoot) node;
    if (graft != null && contains(graft, root)) {
      return true;
    }
    if (roots != null) {
      for (UiSession.SessionRoot attached : roots) {
        if (contains(attached, root)) {
          return true;
        }
      }
    }
    return false;
  }

  private static boolean contains(UiSession.SessionRoot tree, UiSession.SessionRoot node) {
    if (tree == null || node == null) {
      return false;
    }
    if (tree == node) {
      return true;
    }
    if (tree instanceof UiSession.SessionVBox) {
      for (UiSession.SessionRoot child : ((UiSession.SessionVBox) tree).children) {
        if (contains(child, node)) {
          return true;
        }
      }
    } else if (tree instanceof UiSession.SessionHBox) {
      for (UiSession.SessionRoot child : ((UiSession.SessionHBox) tree).children) {
        if (contains(child, node)) {
          return true;
        }
      }
    } else if (tree instanceof UiSession.SessionGrid) {
      for (UiSession.SessionRoot child : ((UiSession.SessionGrid) tree).children) {
        if (contains(child, node)) {
          return true;
        }
      }
    } else if (tree instanceof UiSession.SessionPanel) {
      for (UiSession.SessionRoot child : ((UiSession.SessionPanel) tree).children) {
        if (contains(child, node)) {
          return true;
        }
      }
    } else if (tree instanceof UiSession.SessionScroll) {
      return contains(((UiSession.SessionScroll) tree).child, node);
    } else if (tree instanceof UiSession.SessionRadioGroup) {
      for (UiSession.SessionRadio child : ((UiSession.SessionRadioGroup) tree).radios) {
        if (contains(child, node)) {
          return true;
        }
      }
    } else if (tree instanceof UiSession.SessionModal) {
      UiSession.SessionModal modal = (UiSession.SessionModal) tree;
      for (UiSession.SessionRoot child : modal.children) {
        if (contains(child, node)) {
          return true;
        }
      }
      if (modal.dismiss == node) {
        return true;
      }
    } else if (tree instanceof UiSession.SessionDropdown) {
      for (UiSession.SessionDropdownItem item : ((UiSession.SessionDropdown) tree).items) {
        if (item == node) {
          return true;
        }
      }
    } else if (tree instanceof UiSession.SessionList) {
      for (UiSession.SessionListItem item : ((UiSession.SessionList) tree).items) {
        if (item == node) {
          return true;
        }
      }
    } else if (tree instanceof UiSession.SessionTabs) {
      UiSession.SessionTabs tabs = (UiSession.SessionTabs) tree;
      for (UiSession.SessionTab tab : tabs.tabs) {
        if (tab == node || contains(tab.page, node)) {
          return true;
        }
      }
    }
    return false;
  }
}
