package io.github.worldsmiths.core.ui;

import io.github.worldsmiths.core.Actions;
import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.Files;
import io.github.worldsmiths.core.Input;
import java.util.IdentityHashMap;

/** Package seam so pointer polling reaches the session without branching on Fake vs Default. */
abstract class SessionUiKit implements UiKit {
  UiSession session;
  Files files;

  @Override
  public UiHit update(Input input, Actions actions) {
    return session.update(input, actions);
  }

  @Override
  public UiNode find(String id) {
    if (id == null || id.isEmpty()) {
      return null;
    }
    return session.findById(id);
  }

  @Override
  public Button findButton(String id) {
    return typed(id, Button.class);
  }

  @Override
  public Toggle findToggle(String id) {
    return typed(id, Toggle.class);
  }

  @Override
  public Label findLabel(String id) {
    return typed(id, Label.class);
  }

  @Override
  public Slider findSlider(String id) {
    return typed(id, Slider.class);
  }

  @Override
  public CheckBox findCheckBox(String id) {
    return typed(id, CheckBox.class);
  }

  @Override
  public Dropdown findDropdown(String id) {
    return typed(id, Dropdown.class);
  }

  @Override
  public Panel findPanel(String id) {
    return typed(id, Panel.class);
  }

  @Override
  public VBox findVBox(String id) {
    return typed(id, VBox.class);
  }

  @Override
  public HBox findHBox(String id) {
    return typed(id, HBox.class);
  }

  @Override
  public Grid findGrid(String id) {
    return typed(id, Grid.class);
  }

  @Override
  public ModalOverlay findModal(String id) {
    return typed(id, ModalOverlay.class);
  }

  @Override
  public Image findImage(String id) {
    return typed(id, Image.class);
  }

  @Override
  public ColorRect findColorRect(String id) {
    return typed(id, ColorRect.class);
  }

  @Override
  public ProgressBar findProgress(String id) {
    return typed(id, ProgressBar.class);
  }

  @Override
  public TextField findTextField(String id) {
    return typed(id, TextField.class);
  }

  @Override
  public RadioGroup findRadioGroup(String id) {
    return typed(id, RadioGroup.class);
  }

  @Override
  public Radio findRadio(String id) {
    return typed(id, Radio.class);
  }

  @Override
  public Scroll findScroll(String id) {
    return typed(id, Scroll.class);
  }

  @Override
  public List findList(String id) {
    return typed(id, List.class);
  }

  @Override
  public Tabs findTabs(String id) {
    return typed(id, Tabs.class);
  }

  @Override
  public Spacer findSpacer(String id) {
    return typed(id, Spacer.class);
  }

  private <T> T typed(String id, Class<T> type) {
    UiNode node = find(id);
    return type.isInstance(node) ? type.cast(node) : null;
  }

  @Override
  public void load(String path) {
    if (files == null) {
      throw new EngineException("UiKit Files are not wired");
    }
    if (path == null || path.isEmpty()) {
      throw new EngineException("UI document path must be non-empty");
    }
    String json;
    try {
      json = files.readString(path);
    } catch (EngineException e) {
      throw wrapLoadFailure(path, e);
    } catch (RuntimeException e) {
      throw wrapLoadFailure(path, e);
    }
    UiSession scratch = new UiSession(null, UiRecorder.NONE);
    Theme namedTheme = null;
    try {
      UiCodec.instantiate(json, scratch);
      String themePath = UiCodec.themePath(json);
      if (themePath != null) {
        namedTheme = readTheme(themePath);
      }
    } catch (EngineException e) {
      scratch.clear();
      throw wrapLoadFailure(path, e);
    } catch (RuntimeException e) {
      scratch.clear();
      throw wrapLoadFailure(path, e);
    }
    session.clear();
    try {
      UiCodec.instantiate(json, session);
    } catch (RuntimeException e) {
      scratch.clear();
      throw wrapLoadFailure(path, e);
    }
    scratch.clear();
    if (namedTheme != null) {
      session.setTheme(namedTheme);
    }
  }

  @Override
  public UiInstance add(String path) {
    if (files == null) {
      throw new EngineException("UiKit Files are not wired");
    }
    if (path == null || path.isEmpty()) {
      throw new EngineException("UI document path must be non-empty");
    }
    String json;
    try {
      json = files.readString(path);
    } catch (EngineException e) {
      throw wrapAddFailure(path, e);
    } catch (RuntimeException e) {
      throw wrapAddFailure(path, e);
    }
    UiSession scratch = new UiSession(null, UiRecorder.NONE);
    try {
      UiCodec.instantiate(json, scratch);
      session.requireJoinable(scratch);
    } catch (EngineException e) {
      scratch.clear();
      throw wrapAddFailure(path, e);
    } catch (RuntimeException e) {
      scratch.clear();
      throw wrapAddFailure(path, e);
    }
    IdentityHashMap<UiSession.SessionRoot, Boolean> before = session.snapshotRoots();
    try {
      UiCodec.instantiate(json, session);
    } catch (RuntimeException e) {
      session.rollbackRootsNotIn(before);
      scratch.clear();
      throw wrapAddFailure(path, e);
    }
    scratch.clear();
    final java.util.List<UiSession.SessionRoot> attached = session.rootsNotIn(before);
    return handle(attached, null, null);
  }

  @Override
  public PackedUi pack(String path) {
    String json = readUiDocument(path);
    UiSession scratch = new UiSession(null, UiRecorder.NONE);
    try {
      UiCodec.instantiate(json, scratch);
    } catch (EngineException e) {
      scratch.clear();
      throw wrapPackFailure(path, e);
    } catch (RuntimeException e) {
      scratch.clear();
      throw wrapPackFailure(path, e);
    }
    scratch.clear();
    return new PackedUi(json, path);
  }

  @Override
  public UiInstance add(PackedUi packed) {
    if (packed == null) {
      throw new EngineException("PackedUi must be non-null");
    }
    return joinPacked(packed.json(), packed.path(), null, null);
  }

  @Override
  public UiInstance instance(PackedUi packed, String prefix, UiNode parent) {
    requirePrefix(prefix);
    if (packed == null) {
      throw new EngineException("PackedUi must be non-null");
    }
    return joinPacked(packed.json(), packed.path(), prefix, parent);
  }

  @Override
  public UiInstance instance(String path, String prefix, UiNode parent) {
    requirePrefix(prefix);
    String json = readUiDocument(path);
    return joinPacked(json, path, prefix, parent);
  }

  private UiInstance joinPacked(String json, String path, String prefix, UiNode parent) {
    boolean grafting = parent != null;
    UiSession scratch = new UiSession(null, UiRecorder.NONE);
    try {
      UiCodec.instantiate(json, scratch, prefix, true);
      if (grafting) {
        session.requireSingleRoot(scratch);
        session.requireIdsFree(scratch);
      } else {
        session.requireJoinable(scratch);
      }
    } catch (EngineException e) {
      scratch.clear();
      throw wrapJoinFailure(path, e);
    } catch (RuntimeException e) {
      scratch.clear();
      throw wrapJoinFailure(path, e);
    }
    IdentityHashMap<UiSession.SessionRoot, Boolean> before = session.snapshotRoots();
    UiSession.SessionRoot grafted = null;
    try {
      UiCodec.instantiate(json, session, prefix, !grafting);
      if (grafting) {
        java.util.List<UiSession.SessionRoot> incoming = session.rootsNotIn(before);
        if (incoming.size() != 1) {
          throw new EngineException("graft requires a single-root UI document");
        }
        grafted = incoming.get(0);
        session.graft(parent, grafted);
        session.requireLegalLiveRoots();
      }
    } catch (RuntimeException e) {
      if (grafted != null) {
        session.disposeGrafted(grafted);
      }
      session.rollbackRootsNotIn(before);
      scratch.clear();
      throw wrapJoinFailure(path, e);
    }
    scratch.clear();
    if (grafting) {
      return handle(java.util.Collections.<UiSession.SessionRoot>emptyList(), grafted, prefix);
    }
    return handle(session.rootsNotIn(before), null, prefix);
  }

  private UiInstance handle(
      final java.util.List<UiSession.SessionRoot> attached,
      final UiSession.SessionRoot grafted,
      String prefix) {
    return new UiInstance(
        new UiInstance.Disposer() {
          @Override
          public void dispose(UiInstance instance) {
            if (instance.graft != null) {
              session.disposeGrafted(instance.graft);
            } else {
              session.disposeAttachedRoots(instance.roots);
            }
          }
        },
        new UiInstance.Finder() {
          @Override
          public UiNode findById(String id) {
            return session.findById(id);
          }
        },
        attached,
        grafted,
        prefix);
  }

  private static void requirePrefix(String prefix) {
    if (prefix == null || prefix.trim().isEmpty()) {
      throw new EngineException("instance prefix must be non-empty");
    }
  }

  private String readUiDocument(String path) {
    if (files == null) {
      throw new EngineException("UiKit Files are not wired");
    }
    if (path == null || path.isEmpty()) {
      throw new EngineException("UI document path must be non-empty");
    }
    try {
      return files.readString(path);
    } catch (EngineException e) {
      throw wrapJoinFailure(path, e);
    } catch (RuntimeException e) {
      throw wrapJoinFailure(path, e);
    }
  }

  @Override
  public void loadTheme(String path) {
    Theme decoded = readTheme(path);
    session.setTheme(decoded);
  }

  Theme readTheme(String path) {
    if (files == null) {
      throw new EngineException("UiKit Files are not wired");
    }
    if (path == null || path.isEmpty()) {
      throw new EngineException("Theme path must be non-empty");
    }
    String json;
    try {
      json = files.readString(path);
    } catch (EngineException e) {
      throw wrapThemeFailure(path, e);
    } catch (RuntimeException e) {
      throw wrapThemeFailure(path, e);
    }
    try {
      return ThemeCodec.decode(json);
    } catch (EngineException e) {
      throw wrapThemeFailure(path, e);
    } catch (RuntimeException e) {
      throw wrapThemeFailure(path, e);
    }
  }

  private static EngineException wrapAddFailure(String path, RuntimeException cause) {
    return wrapJoinFailure(path, cause, "Failed to add UI document: ");
  }

  private static EngineException wrapPackFailure(String path, RuntimeException cause) {
    return wrapJoinFailure(path, cause, "Failed to pack UI document: ");
  }

  private static EngineException wrapJoinFailure(String path, RuntimeException cause) {
    return wrapJoinFailure(path, cause, "Failed to join UI document: ");
  }

  private static EngineException wrapJoinFailure(
      String path, RuntimeException cause, String fallback) {
    if (cause instanceof EngineException
        && cause.getMessage() != null
        && cause.getMessage().contains(String.valueOf(path))) {
      return (EngineException) cause;
    }
    String message = cause.getMessage() == null ? fallback + path : cause.getMessage();
    if (path != null && !message.contains(String.valueOf(path))) {
      message = message + ": " + path;
    }
    return new EngineException(message, cause);
  }

  private static EngineException wrapLoadFailure(String path, RuntimeException cause) {
    if (cause instanceof EngineException
        && cause.getMessage() != null
        && cause.getMessage().contains(String.valueOf(path))) {
      return (EngineException) cause;
    }
    String message = cause.getMessage() == null ? "Failed to load UI document: " + path : cause.getMessage();
    if (!message.contains(String.valueOf(path))) {
      message = message + ": " + path;
    }
    return new EngineException(message, cause);
  }

  private static EngineException wrapThemeFailure(String path, RuntimeException cause) {
    if (cause instanceof EngineException
        && cause.getMessage() != null
        && cause.getMessage().contains(String.valueOf(path))) {
      return (EngineException) cause;
    }
    String message =
        cause.getMessage() == null ? "Failed to load Theme asset: " + path : cause.getMessage();
    if (!message.contains(String.valueOf(path))) {
      message = message + ": " + path;
    }
    return new EngineException(message, cause);
  }
}
