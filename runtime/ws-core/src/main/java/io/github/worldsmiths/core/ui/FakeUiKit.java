package io.github.worldsmiths.core.ui;

import io.github.worldsmiths.core.Draw2D;
import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.Files;
import io.github.worldsmiths.core.Font;
import io.github.worldsmiths.core.Localization;
import io.github.worldsmiths.core.Textures;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Recording {@link UiKit} for headless tests. Leaf Kind recording plus sparse Draw2D/Font paint when
 * drawing through fakes.
 */
public final class FakeUiKit extends SessionUiKit {

  private final List<Command> commands = new ArrayList<Command>();
  private final Map<String, Float> measureSeeds = new HashMap<String, Float>();
  private Float seededLineHeight;
  private Font boundFont;
  private final FakeUiMeasure measure = new FakeUiMeasure();

  public FakeUiKit() {
    session =
        new UiSession(
            measure,
            new UiRecorder() {
              @Override
              public void onCreate(String id, UiLeafType type) {
                commands.add(Command.create(id, type));
              }

              @Override
              public void onLayout(String id, float x, float y, float w, float h) {
                commands.add(Command.layout(id, x, y, w, h));
              }

              @Override
              public void onHit(String id, boolean activated) {
                commands.add(Command.hit(id, activated));
              }

              @Override
              public void onFocus(String id) {
                commands.add(Command.focus(id));
              }

              @Override
              public void onActivate(String id) {
                commands.add(Command.activate(id));
              }

              @Override
              public void onValue(String id, float value) {
                commands.add(Command.value(id, value));
              }

              @Override
              public void onText(String id, String text) {
                commands.add(Command.text(id, text));
              }

              @Override
              public void onDispose(String id) {
                commands.add(Command.dispose(id));
              }

              @Override
              public void onDraw(UiLeafType type, String id) {
                commands.add(Command.draw(type, id));
              }
            });
  }

  /**
   * Seeds horizontal text advance for {@code text} on the toolkit layout path (Fake-only).
   *
   * @throws EngineException if {@code text} is already seeded
   */
  public void seedMeasureAdvance(String text, float advance) {
    if (text == null) {
      throw new IllegalArgumentException("text must be non-null");
    }
    if (measureSeeds.containsKey(text)) {
      throw new EngineException("measure already seeded for: " + text);
    }
    measureSeeds.put(text, advance);
  }

  /**
   * Seeds Fake layout line height (logical px, multiplied by {@code uiScale} once). Prefer this over
   * any hidden advance-map key.
   *
   * @throws EngineException if line height is already seeded
   */
  public void seedMeasureLineHeight(float lineHeight) {
    if (seededLineHeight != null) {
      throw new EngineException("measure lineHeight already seeded");
    }
    seededLineHeight = lineHeight;
  }

  @Override
  public void setTheme(Theme theme) {
    session.setTheme(theme);
  }

  @Override
  public void setViewport(int width, int height, Insets insets, float uiScale) {
    session.setViewport(width, height, insets, uiScale);
  }

  @Override
  public void bindMeasure(Font font) {
    boundFont = Objects.requireNonNull(font, "font");
    commands.add(Command.bindMeasure());
  }

  @Override
  public void clear() {
    session.clear();
    boundFont = null;
  }

  @Override
  public Button button(String id, String label) {
    return session.button(id, label);
  }

  @Override
  public Button buttonKey(String id, String key) {
    return session.buttonKey(id, key);
  }

  @Override
  public Label label(String id, String text) {
    return session.label(id, text);
  }

  @Override
  public Label labelKey(String id, String key) {
    return session.labelKey(id, key);
  }

  @Override
  public Toggle toggle(String id) {
    return session.toggle(id);
  }

  @Override
  public Slider slider(String id) {
    return session.slider(id);
  }

  @Override
  public TextField textField(String id) {
    return session.textField(id);
  }

  @Override
  public TextField textFieldKey(String id, String key) {
    return session.textFieldKey(id, key);
  }

  @Override
  public ProgressBar progress(String id) {
    return session.progress(id);
  }

  @Override
  public Image image(String id, String path) {
    return session.image(id, path);
  }

  @Override
  public ColorRect colorRect(String id) {
    return session.colorRect(id);
  }

  /** Bag wiring: Image layout resolves paths through the same cache as {@link io.github.worldsmiths.core.Draw2D}. */
  public void bindTextures(Textures textures) {
    session.bindTextures(textures);
  }

  /** Bag wiring: {@link #load(String)}, {@link #add(String)}, {@link #pack(String)}, {@link #instance(String, String, UiNode)}, and {@link #loadTheme(String)} read packaged files from this Files. */
  public void bindFiles(Files files) {
    this.files = files;
  }

  /** Bag wiring: focused TextFields request/release text focus on this {@link Input}. */
  @Override
  public void bindInput(io.github.worldsmiths.core.Input input) {
    session.bindInput(input);
  }

  /** Optional draw-time clock for TextField caret blink. */
  public void bindClock(io.github.worldsmiths.core.Clock clock) {
    session.bindClock(clock);
  }

  @Override
  public CheckBox checkbox(String id, String label) {
    return session.checkbox(id, label);
  }

  @Override
  public CheckBox checkboxKey(String id, String key) {
    return session.checkboxKey(id, key);
  }

  @Override
  public RadioGroup radioGroup(String id) {
    return session.radioGroup(id);
  }

  @Override
  public Radio radio(String id, String label) {
    return session.radio(id, label);
  }

  @Override
  public Radio radioKey(String id, String key) {
    return session.radioKey(id, key);
  }

  @Override
  public Panel panel(String id) {
    return session.panel(id);
  }

  @Override
  public VBox vbox(String id) {
    return session.vbox(id);
  }

  @Override
  public HBox hbox(String id) {
    return session.hbox(id);
  }

  @Override
  public Grid grid(String id) {
    return session.grid(id);
  }

  @Override
  public Spacer spacer(String id) {
    return session.spacer(id);
  }

  @Override
  public Scroll scroll(String id) {
    return session.scroll(id);
  }

  @Override
  public ModalOverlay modalOverlay(String id) {
    return session.modalOverlay(id);
  }

  @Override
  public Dropdown dropdown(String id) {
    return session.dropdown(id, null);
  }

  @Override
  public Dropdown dropdownKey(String id, String key) {
    return session.dropdown(id, key == null ? "" : key);
  }

  @Override
  public io.github.worldsmiths.core.ui.List list(String id) {
    return session.list(id);
  }

  @Override
  public Tabs tabs(String id) {
    return session.tabs(id);
  }

  @Override
  public FocusScope focusScope() {
    return session.focusScope();
  }

  @Override
  public void dock(UiNode node, Dock dock) {
    session.dock(node, dock);
  }

  @Override
  public void refreshLocalized(Localization localization) {
    session.refreshLocalized(localization);
  }

  @Override
  public void layout() {
    session.layout();
  }

  @Override
  public UiHit hit(float x, float y) {
    return session.hit(x, y);
  }

  @Override
  public void draw(Draw2D draw2d, Font font) {
    session.draw(draw2d, font);
  }

  /** Append-only interaction log. */
  public List<Command> commands() {
    return Collections.unmodifiableList(commands);
  }

  /** Clears the recording log only (not a full session reset). */
  public void clearCommands() {
    commands.clear();
  }

  /** Immutable Fake recording entry. */
  public static final class Command {
    public enum Kind {
      CREATE,
      LAYOUT,
      BIND_MEASURE,
      HIT,
      FOCUS,
      ACTIVATE,
      VALUE,
      /** String payload for TextField; float {@link #VALUE} stays numeric-only. */
      TEXT,
      DISPOSE,
      DRAW_BUTTON,
      DRAW_LABEL,
      DRAW_PANEL,
      DRAW_TOGGLE,
      DRAW_SLIDER,
      DRAW_PROGRESS,
      DRAW_IMAGE,
      DRAW_COLOR_RECT,
      DRAW_CHECKBOX,
      DRAW_RADIO,
      DRAW_MODAL,
      DRAW_SCROLL,
      DRAW_TEXTFIELD,
      DRAW_DROPDOWN,
      DRAW_LIST,
      DRAW_TABS,
      DRAW_TOOLTIP
    }

    public final Kind kind;
    public final String id;
    public final UiLeafType leafType;
    public final float x;
    public final float y;
    public final float width;
    public final float height;
    public final boolean activated;
    /** Payload for {@link Kind#VALUE}; otherwise {@link Float#NaN}. */
    public final float value;
    /** Payload for {@link Kind#TEXT}; otherwise null. */
    public final String text;

    private Command(
        Kind kind,
        String id,
        UiLeafType leafType,
        float x,
        float y,
        float width,
        float height,
        boolean activated,
        float value) {
      this(kind, id, leafType, x, y, width, height, activated, value, null);
    }

    private Command(
        Kind kind,
        String id,
        UiLeafType leafType,
        float x,
        float y,
        float width,
        float height,
        boolean activated,
        float value,
        String text) {
      this.kind = kind;
      this.id = id;
      this.leafType = leafType;
      this.x = x;
      this.y = y;
      this.width = width;
      this.height = height;
      this.activated = activated;
      this.value = value;
      this.text = text;
    }

    static Command create(String id, UiLeafType type) {
      return new Command(
          Kind.CREATE, id, type, Float.NaN, Float.NaN, Float.NaN, Float.NaN, false, Float.NaN);
    }

    static Command bindMeasure() {
      return new Command(
          Kind.BIND_MEASURE,
          null,
          null,
          Float.NaN,
          Float.NaN,
          Float.NaN,
          Float.NaN,
          false,
          Float.NaN);
    }

    static Command layout(String id, float x, float y, float w, float h) {
      return new Command(Kind.LAYOUT, id, null, x, y, w, h, false, Float.NaN);
    }

    static Command hit(String id, boolean activated) {
      return new Command(
          Kind.HIT, id, null, Float.NaN, Float.NaN, Float.NaN, Float.NaN, activated, Float.NaN);
    }

    static Command focus(String id) {
      return new Command(
          Kind.FOCUS, id, null, Float.NaN, Float.NaN, Float.NaN, Float.NaN, false, Float.NaN);
    }

    static Command activate(String id) {
      return new Command(
          Kind.ACTIVATE, id, null, Float.NaN, Float.NaN, Float.NaN, Float.NaN, false, Float.NaN);
    }

    static Command value(String id, float value) {
      return new Command(
          Kind.VALUE, id, null, Float.NaN, Float.NaN, Float.NaN, Float.NaN, false, value);
    }

    static Command text(String id, String text) {
      return new Command(
          Kind.TEXT, id, null, Float.NaN, Float.NaN, Float.NaN, Float.NaN, false, Float.NaN, text);
    }

    static Command dispose(String id) {
      return new Command(
          Kind.DISPOSE, id, null, Float.NaN, Float.NaN, Float.NaN, Float.NaN, false, Float.NaN);
    }

    static Command draw(UiLeafType type, String id) {
      Kind kind;
      switch (type) {
        case BUTTON:
          kind = Kind.DRAW_BUTTON;
          break;
        case LABEL:
          kind = Kind.DRAW_LABEL;
          break;
        case PANEL:
          kind = Kind.DRAW_PANEL;
          break;
        case TOGGLE:
          kind = Kind.DRAW_TOGGLE;
          break;
        case SLIDER:
          kind = Kind.DRAW_SLIDER;
          break;
        case PROGRESS:
          kind = Kind.DRAW_PROGRESS;
          break;
        case IMAGE:
          kind = Kind.DRAW_IMAGE;
          break;
        case COLOR_RECT:
          kind = Kind.DRAW_COLOR_RECT;
          break;
        case CHECKBOX:
          kind = Kind.DRAW_CHECKBOX;
          break;
        case RADIO:
          kind = Kind.DRAW_RADIO;
          break;
        case RADIO_GROUP:
          // Container sentinel: no dedicated DRAW_RADIO_GROUP; reuse DRAW_BUTTON for Fake layout
          // traces (same as VBox/HBox fall-through below).
          kind = Kind.DRAW_BUTTON;
          break;
        case MODAL:
          kind = Kind.DRAW_MODAL;
          break;
        case SCROLL:
          kind = Kind.DRAW_SCROLL;
          break;
        case TEXTFIELD:
          kind = Kind.DRAW_TEXTFIELD;
          break;
        case DROPDOWN:
          kind = Kind.DRAW_DROPDOWN;
          break;
        case LIST:
          kind = Kind.DRAW_LIST;
          break;
        case TABS:
          kind = Kind.DRAW_TABS;
          break;
        case TOOLTIP:
          kind = Kind.DRAW_TOOLTIP;
          break;
        case VBOX:
        case HBOX:
        case GRID:
        default:
          kind = Kind.DRAW_BUTTON;
          break;
      }
      return new Command(kind, id, type, Float.NaN, Float.NaN, Float.NaN, Float.NaN, false, Float.NaN);
    }
  }

  private final class FakeUiMeasure implements UiMeasure {

    @Override
    public float advance(String text, TextStyle.Role role) {
      if (text == null || text.isEmpty()) {
        return 0f;
      }
      Float seeded = measureSeeds.get(text);
      if (seeded != null) {
        // Seeds are logical; apply uiScale once here (same owner as FontUiMeasure).
        return seeded * session.uiScale();
      }
      Float prefix = prefixAdvance(text);
      if (prefix != null) {
        return prefix * session.uiScale();
      }
      if (boundFont != null) {
        return boundFont.measure(text, sizePx(role)).width;
      }
      throw new EngineException("unseeded measure for text: " + text);
    }

    @Override
    public float lineHeight(TextStyle.Role role) {
      if (seededLineHeight != null) {
        return seededLineHeight * session.uiScale();
      }
      if (boundFont != null) {
        return boundFont.measure("", sizePx(role)).lineHeight;
      }
      float base = DefaultUiMeasure.LINE_HEIGHT;
      return base * session.uiScale();
    }

    private Float prefixAdvance(String text) {
      Float best = null;
      int bestLen = Integer.MAX_VALUE;
      for (Map.Entry<String, Float> entry : measureSeeds.entrySet()) {
        String key = entry.getKey();
        if (key != null && key.startsWith(text) && key.length() < bestLen && key.length() > 0) {
          bestLen = key.length();
          best = entry.getValue() * (text.length() / (float) key.length());
        }
      }
      return best;
    }

    private float sizePx(TextStyle.Role role) {
      TextStyle.Role safe = role == null ? TextStyle.Role.BODY : role;
      return session.theme().styleFor(safe).size * session.uiScale();
    }
  }
}
