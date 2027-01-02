package io.github.worldsmiths.core.ui;

import io.github.worldsmiths.core.Actions;
import io.github.worldsmiths.core.Draw2D;
import io.github.worldsmiths.core.Font;
import io.github.worldsmiths.core.Input;
import io.github.worldsmiths.core.Localization;

/**
 * Session widget toolkit: retained containers and leaves, layout, hit, focus, and draw via {@link
 * Draw2D} / {@link Font}. Obtain via {@link io.github.worldsmiths.core.EngineServices#uiKit()}.
 *
 * <p>Menus use {@link #vbox(String)} / {@link #hbox(String)} to place multiple buttons. Two or more
 * bare root buttons without a container fail closed at {@link #layout()}.
 *
 * <p>Key-bound leaves ({@link #buttonKey}/{@link #labelKey}/{@link #checkboxKey}/{@link #radioKey})
 * store opaque localization keys; call {@link #refreshLocalized(Localization)} after {@code
 * setLocale} to re-resolve text in place. Literal setters detach those keys.
 */
public interface UiKit {

  void setTheme(Theme theme);

  void setViewport(int width, int height, Insets insets, float uiScale);

  /**
   * Bind {@code font} as the layout measure source. Required before {@link #layout()} on production
   * kits. Rebind invalidates prior layout. After {@link #clear()}, call again before the next
   * layout. Fake kits install this font for unseeded strings; {@code seedMeasureAdvance} and
   * {@code seedMeasureLineHeight} still override it.
   */
  void bindMeasure(Font font);

  /**
   * Bind bag {@link Input} so focusing a {@link TextField} calls {@link Input#requestTextFocus()}
   * and leaving it calls {@link Input#releaseTextFocus()}. Production bags auto-bind. Fake kits
   * still require this before focusing a TextField — unbound focus throws {@link EngineException}
   * mentioning {@code bindInput} (same honesty as unbound {@link #bindMeasure}).
   */
  void bindInput(Input input);

  /** Drop all roots and labelledBy links; idempotent. Production kits also drop the bound measure. */
  void clear();

  /**
   * Load a packaged UI document from {@code path} and replace the live widget tree on success.
   * Failed load keeps the previous tree. Does not unbind measure. Key-bound text stays empty until
   * {@link #refreshLocalized}. A document that omits {@code theme} keeps the session Theme. A
   * document that names {@code theme} applies that Theme asset on success.
   */
  void load(String path);

  /**
   * Join a packaged UI document from {@code path} onto the live widget tree and return a handle
   * for that attach. Document ids stay. Document {@code theme} is ignored. Failed add keeps the
   * live tree. Missing path names the path.
   */
  UiInstance add(String path);

  /**
   * Decode a packaged UI document from {@code path} into an author-held {@link PackedUi}. Does not
   * join the live tree. Packing the same path twice yields two handles. Missing path names the
   * path and keeps the live tree. Document {@code theme} is ignored.
   */
  PackedUi pack(String path);

  /**
   * Join a packed prototype onto the live tree with document ids. Document {@code theme} is
   * ignored. Failed add keeps the live tree.
   */
  UiInstance add(PackedUi packed);

  /**
   * Clone {@code packed} onto the live tree with ids rewritten as {@code prefix + "/" + id}.
   * {@code parent == null} joins as extra roots. A non-null parent grafts a single-root document.
   * Blank or null prefix fails closed. Failed instance keeps the live tree.
   */
  UiInstance instance(PackedUi packed, String prefix, UiNode parent);

  /**
   * Read {@code path} and instance it with {@code prefix}. Missing path names the path and keeps
   * the live tree. Same prefix, parent, and rewrite rules as {@link #instance(PackedUi, String,
   * UiNode)}.
   */
  UiInstance instance(String path, String prefix, UiNode parent);

  /**
   * Load a packaged Theme asset from {@code path} and replace the session Theme on success. Decode
   * starts from {@link Theme#defaults()}; omitted roles keep those defaults. Failed load keeps the
   * previous Theme.
   */
  void loadTheme(String path);

  /**
   * First live widget whose {@link UiNode#id()} equals {@code id}, walking roots then descendants.
   * Hidden widgets still match. Dropdown, list, and tab item ids return as {@link UiNode}. Returns
   * {@code null} on a miss, when {@code id} is {@code null}, or when {@code id} is blank.
   */
  UiNode find(String id);

  /**
   * Typed lookup of a {@link Button}. Returns the matching Button, or {@code null} on a miss or
   * wrong type.
   */
  Button findButton(String id);

  /** Typed lookup of a {@link Toggle}. Null on a miss or wrong type. */
  Toggle findToggle(String id);

  /** Typed lookup of a {@link Label}. Null on a miss or wrong type. */
  Label findLabel(String id);

  /** Typed lookup of a {@link Slider}. Null on a miss or wrong type. */
  Slider findSlider(String id);

  /** Typed lookup of a {@link CheckBox}. Null on a miss or wrong type. */
  CheckBox findCheckBox(String id);

  /** Typed lookup of a {@link Dropdown}. Null on a miss or wrong type. */
  Dropdown findDropdown(String id);

  /** Typed lookup of a {@link Panel}. Null on a miss or wrong type. */
  Panel findPanel(String id);

  /** Typed lookup of a {@link VBox}. Null on a miss or wrong type. */
  VBox findVBox(String id);

  /** Typed lookup of an {@link HBox}. Null on a miss or wrong type. */
  HBox findHBox(String id);

  /** Typed lookup of a {@link Grid}. Null on a miss or wrong type. */
  Grid findGrid(String id);

  /** Typed lookup of a {@link ModalOverlay}. Null on a miss or wrong type. */
  ModalOverlay findModal(String id);

  /** Typed lookup of an {@link Image}. Null on a miss or wrong type. */
  Image findImage(String id);

  /** Typed lookup of a {@link ColorRect}. Null on a miss or wrong type. */
  ColorRect findColorRect(String id);

  /** Typed lookup of a {@link ProgressBar}. Null on a miss or wrong type. */
  ProgressBar findProgress(String id);

  /** Typed lookup of a {@link TextField}. Null on a miss or wrong type. */
  TextField findTextField(String id);

  /** Typed lookup of a {@link RadioGroup}. Null on a miss or wrong type. */
  RadioGroup findRadioGroup(String id);

  /** Typed lookup of a {@link Radio}. Null on a miss or wrong type. */
  Radio findRadio(String id);

  /** Typed lookup of a {@link Scroll}. Null on a miss or wrong type. */
  Scroll findScroll(String id);

  /** Typed lookup of a {@link List}. Null on a miss or wrong type. */
  List findList(String id);

  /** Typed lookup of {@link Tabs}. Null on a miss or wrong type. */
  Tabs findTabs(String id);

  /** Typed lookup of a {@link Spacer}. Null on a miss or wrong type. */
  Spacer findSpacer(String id);

  Button button(String id, String label);

  /** Key-bound button: widget {@code id} is distinct from opaque localization {@code key}. */
  Button buttonKey(String id, String key);

  Label label(String id, String text);

  /** Key-bound label: widget {@code id} is distinct from opaque localization {@code key}. */
  Label labelKey(String id, String key);

  /**
   * Unlabeled boolean control; pair with a {@link Label} in an {@link HBox} for settings rows.
   * {@link Toggle#labelledBy(Label)} makes a pointer release on that label flip the toggle. The
   * label stays out of the focus ring.
   */
  Toggle toggle(String id);

  /**
   * Interactive range control with {@link Slider#min(float)} / {@link Slider#max(float)} / step.
   * {@link Slider#labelledBy(Label)} focuses the slider on label release without changing value from
   * that release alone.
   */
  Slider slider(String id);

  /**
   * Single-line text entry. {@link TextField#labelledBy(Label)} focuses the field on label release
   * without changing text from that release alone. Optional {@link TextField#placeholder(String)};
   * key-bound placeholder via {@link #textFieldKey(String, String)} (widget {@code id} ≠ key).
   */
  TextField textField(String id);

  /**
   * Key-bound text field placeholder: widget {@code id} is distinct from opaque localization {@code
   * key}. Call {@link #refreshLocalized(Localization)} after {@code setLocale} to re-resolve the
   * placeholder in place.
   */
  TextField textFieldKey(String id, String key);

  /** Determinate progress leaf with {@link ProgressBar#min(float)} / {@link ProgressBar#max(float)} / value. */
  ProgressBar progress(String id);

  /**
   * Textured icon. {@link Image#size(float, float)} is required before {@link #layout()}. The path
   * is resolved through the bag {@link io.github.worldsmiths.core.Textures} cache on layout and
   * draw.
   */
  Image image(String id, String path);

  /**
   * Art-free color fill. {@link ColorRect#size(float, float)} is required before {@link #layout()}.
   * Not focusable. Default shape is a rectangle; {@link ColorRect.Shape#CIRCLE} is opt-in.
   */
  ColorRect colorRect(String id);

  /** Labeled boolean control; separate leaf from unlabeled {@link #toggle(String)} switch. */
  CheckBox checkbox(String id, String label);

  /**
   * Key-bound checkbox: widget {@code id} is distinct from opaque localization {@code key}. Call {@link
   * #refreshLocalized(Localization)} after {@code setLocale} to re-resolve the label in place.
   */
  CheckBox checkboxKey(String id, String key);

  /** Exclusive radio set; add options via {@link RadioGroup#add(Radio)} only. */
  RadioGroup radioGroup(String id);

  /** Labeled radio option; must be added to a {@link RadioGroup}. */
  Radio radio(String id, String label);

  /**
   * Key-bound radio: widget {@code id} is distinct from opaque localization {@code key}. Call {@link
   * #refreshLocalized(Localization)} after {@code setLocale} to re-resolve the label in place.
   */
  Radio radioKey(String id, String key);

  Panel panel(String id);

  VBox vbox(String id);

  HBox hbox(String id);

  /**
   * Fixed-column grid; set {@link Grid#columns(int)} then {@link Grid#add(UiNode)} children in
   * row-major order. Optional {@link Grid#gap}/{@link Grid#pad}/{@link Grid#cellSize}.
   */
  Grid grid(String id);

  /**
   * Empty main-axis leaf. Call {@link Spacer#size(float)} before {@link #layout()}. Gap still
   * applies around it like any other child. Not focusable and not painted.
   */
  Spacer spacer(String id);

  /** Scroll viewport with one content child, offset, and optional follow_focus. */
  Scroll scroll(String id);

  ModalOverlay modalOverlay(String id);

  /** Closed field plus items. Opening pushes a light overlay on the modal stack. */
  Dropdown dropdown(String id);

  /**
   * Key-bound dropdown placeholder used when nothing is selected. Widget {@code id} is distinct
   * from the localization {@code key}. Item keys still refresh via {@link #refreshLocalized}.
   */
  Dropdown dropdownKey(String id, String key);

  /** Vertical single-select list. {@link List#followFocus()} defaults to true. */
  List list(String id);

  /** Tab bar plus one visible page. Inactive pages are hidden. */
  Tabs tabs(String id);

  FocusScope focusScope();

  /**
   * Reserve a band on the content-area edge for a root on the next {@link #layout()}. {@link
   * Dock#TOP}/{@link Dock#BOTTOM} reserve vertical height; {@link Dock#LEFT}/{@link Dock#RIGHT}
   * reserve horizontal width. Bands apply in order TOP→BOTTOM→LEFT→RIGHT; undocked roots top-pack in
   * the remaining flow rectangle (no overlay).
   *
   * <p>Breaking change from overlay-style TOP/BOTTOM dock: flow geometry shrinks when chrome is
   * docked. Nested (non-root) nodes are refused. A second root on the same edge throws {@link
   * io.github.worldsmiths.core.EngineException} and leaves the first dock unchanged.
   */
  void dock(UiNode node, Dock dock);

  /**
   * Re-resolve key-bound strings via {@link Localization#tr(String)}. Literal factories and later
   * literal setters ({@link Label#text(String)}, {@link Button#label(String)}, matching CheckBox /
   * Radio setters, {@link UiNode#tooltip(String)}, {@link UiNode#accessibleName(String)}) stay.
   * Includes dropdown item keys, list item keys, tab keys, tooltip keys, and accessible-name keys.
   * Does not clear or recreate widgets. {@link ModalOverlay#dismissKey} and {@link Panel#labelKey}
   * are included.
   */
  void refreshLocalized(Localization localization);

  void layout();

  UiHit hit(float x, float y);

  /**
   * Optional per-frame poll of focus navigation, pointer gestures, and focused TextField input.
   * Does not tick {@link Actions} and does not activate ordinary buttons — the author still calls
   * {@link FocusScope#activateFocused()} for those. Helpers {@link UiActions}, {@link UiPointers},
   * and {@link UiText} remain. Do not call {@code update} and {@link UiText#poll} in the same
   * frame.
   */
  UiHit update(Input input, Actions actions);

  void draw(Draw2D draw2d, Font font);
}
