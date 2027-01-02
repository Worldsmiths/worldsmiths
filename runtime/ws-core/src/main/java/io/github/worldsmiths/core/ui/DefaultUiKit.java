package io.github.worldsmiths.core.ui;

import io.github.worldsmiths.core.Draw2D;
import io.github.worldsmiths.core.Files;
import io.github.worldsmiths.core.Font;
import io.github.worldsmiths.core.Localization;
import io.github.worldsmiths.core.Textures;
import java.util.Objects;

/** Pure-Java session kit for production bags. */
public final class DefaultUiKit extends SessionUiKit {

  public DefaultUiKit() {
    this(null);
  }

  /** Bag wiring: Image layout and draw resolve paths through this cache. */
  public DefaultUiKit(Textures textures) {
    this(textures, null);
  }

  /** Bag wiring: Textures for Image paths and Files for {@link #load(String)}, {@link #add(String)}, {@link #pack(String)}, {@link #instance(String, String, UiNode)}, and {@link #loadTheme(String)}. */
  public DefaultUiKit(Textures textures, Files files) {
    session = new UiSession(null, UiRecorder.NONE);
    session.bindTextures(textures);
    this.files = files;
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
    Objects.requireNonNull(font, "font");
    session.bindMeasure(new FontUiMeasure(font, session));
  }

  @Override
  public void clear() {
    session.clear();
    session.unbindMeasure();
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
  public List list(String id) {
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
}
