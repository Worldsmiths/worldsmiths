package io.github.worldsmiths.core.ui;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.SerializationException;
import io.github.worldsmiths.core.EngineException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

/**
 * UI document decode. Public API stays GDX-free; LibGDX {@link JsonReader} is used inside ws-core
 * the way {@link io.github.worldsmiths.core.SceneCodec} uses LibGDX JSON.
 */
public final class UiCodec {

  public static final int SCHEMA_VERSION = 1;

  private UiCodec() {}

  static void instantiate(String json, UiSession session) {
    instantiate(json, session, null, true);
  }

  static void instantiate(String json, UiSession session, String prefix, boolean checkLegalRoots) {
    if (json == null) {
      throw new EngineException("UI document JSON must be non-null");
    }
    JsonValue root;
    try {
      root = new JsonReader().parse(json);
    } catch (SerializationException e) {
      throw new EngineException("UI document is not valid JSON", e);
    }
    if (root == null || !root.isObject()) {
      throw new EngineException("UI document must be a JSON object");
    }
    requireKeys(root, DOCUMENT_KEYS, "document");
    if (!root.has("schemaVersion")) {
      throw new EngineException("UI document schemaVersion is required");
    }
    int version = root.getInt("schemaVersion");
    if (version != SCHEMA_VERSION) {
      throw new EngineException("Unsupported schemaVersion: " + version);
    }
    if (root.has("theme")) {
      themePath(root);
    }
    JsonValue roots = root.get("roots");
    if (roots == null || !roots.isArray()) {
      throw new EngineException("UI document roots must be an array");
    }
    Decode decode = new Decode(session, prefix);
    for (JsonValue child = roots.child; child != null; child = child.next) {
      UiNode node = decode.widget(child, true);
      if (child.has("dock")) {
        session.dock(node, parseEnum(Dock.class, child.getString("dock"), "dock"));
      }
    }
    decode.applyLabelledBy();
    if (checkLegalRoots) {
      decode.requireLegalRoots();
    }
  }

  static String themePath(String json) {
    if (json == null) {
      throw new EngineException("UI document JSON must be non-null");
    }
    JsonValue root;
    try {
      root = new JsonReader().parse(json);
    } catch (SerializationException e) {
      throw new EngineException("UI document is not valid JSON", e);
    }
    if (root == null || !root.isObject()) {
      throw new EngineException("UI document must be a JSON object");
    }
    return themePath(root);
  }

  private static String themePath(JsonValue root) {
    if (!root.has("theme")) {
      return null;
    }
    JsonValue theme = root.get("theme");
    if (theme == null || !theme.isString()) {
      throw new EngineException("UI document theme must be a path string");
    }
    String path = theme.asString();
    if (path == null || path.isEmpty()) {
      throw new EngineException("UI document theme path must be non-empty");
    }
    return path;
  }

  private static final Set<String> DOCUMENT_KEYS = keys("schemaVersion", "theme", "roots");

  private static final Set<String> COMMON_KEYS =
      keys("type", "id", "visible", "tooltip", "tooltipKey", "accessibleName", "accessibleNameKey", "dock");

  private static Set<String> keys(String... names) {
    HashSet<String> set = new HashSet<String>();
    for (String name : names) {
      set.add(name);
    }
    return set;
  }

  private static Set<String> withCommon(String... names) {
    HashSet<String> set = new HashSet<String>(COMMON_KEYS);
    for (String name : names) {
      set.add(name);
    }
    return set;
  }

  private static void requireKeys(JsonValue object, Set<String> allowed, String where) {
    if (object == null || !object.isObject()) {
      throw new EngineException("UI " + where + " must be a JSON object");
    }
    for (JsonValue child = object.child; child != null; child = child.next) {
      if (!allowed.contains(child.name)) {
        throw new EngineException("Unknown UI key '" + child.name + "' on " + where);
      }
    }
  }

  private static <E extends Enum<E>> E parseEnum(Class<E> type, String raw, String field) {
    if (raw == null || raw.isEmpty()) {
      throw new EngineException("UI " + field + " must be a non-empty name");
    }
    try {
      return Enum.valueOf(type, raw);
    } catch (IllegalArgumentException e) {
      throw new EngineException("Unknown UI " + field + ": " + raw);
    }
  }

  private static float[] rgba(JsonValue node, String field) {
    JsonValue value = node.get(field);
    if (value == null || !value.isArray() || value.size != 4) {
      throw new EngineException("UI " + field + " must be an RGBA array of 4 numbers");
    }
    float[] out = new float[4];
    int i = 0;
    for (JsonValue c = value.child; c != null; c = c.next) {
      out[i++] = c.asFloat();
    }
    return out;
  }

  private static float[] size2(JsonValue node) {
    JsonValue value = node.get("size");
    if (value == null || !value.isArray() || value.size != 2) {
      throw new EngineException("UI size must be an array of 2 numbers");
    }
    return new float[] {value.child.asFloat(), value.child.next.asFloat()};
  }

  private static final class LabelBind {
    final Labellable control;
    final String labelId;

    LabelBind(Labellable control, String labelId) {
      this.control = control;
      this.labelId = labelId;
    }
  }

  private static final class Decode {
    private final UiSession session;
    private final String prefix;
    private final ArrayList<LabelBind> labelledBy = new ArrayList<LabelBind>();

    Decode(UiSession session, String prefix) {
      this.session = session;
      this.prefix = prefix;
    }

    String rewrite(String id) {
      if (id == null || prefix == null || prefix.isEmpty()) {
        return id;
      }
      return prefix + "/" + id;
    }

    UiNode widget(JsonValue node) {
      return widget(node, false);
    }

    UiNode widget(JsonValue node, boolean root) {
      if (node == null || !node.isObject()) {
        throw new EngineException("UI widget must be a JSON object");
      }
      String type = node.getString("type", null);
      String id = node.getString("id", null);
      if (type == null || type.isEmpty()) {
        throw new EngineException("UI widget type is required");
      }
      if (id == null || id.isEmpty()) {
        throw new EngineException("UiKit id must be non-empty");
      }
      id = rewrite(id);
      if (node.has("dock") && !root) {
        throw new EngineException("dock requires a root node; nested children cannot be docked");
      }
      UiNode created = create(type, id, node);
      applyCommon(created, node);
      return created;
    }

    private UiNode create(String type, String id, JsonValue node) {
      if ("Button".equals(type)) {
        return button(id, node);
      }
      if ("Label".equals(type)) {
        return label(id, node);
      }
      if ("Toggle".equals(type)) {
        return toggle(id, node);
      }
      if ("Slider".equals(type)) {
        return slider(id, node);
      }
      if ("TextField".equals(type)) {
        return textField(id, node);
      }
      if ("ProgressBar".equals(type)) {
        return progress(id, node);
      }
      if ("Image".equals(type)) {
        return image(id, node);
      }
      if ("ColorRect".equals(type)) {
        return colorRect(id, node);
      }
      if ("CheckBox".equals(type)) {
        return checkbox(id, node);
      }
      if ("RadioGroup".equals(type)) {
        return radioGroup(id, node);
      }
      if ("Radio".equals(type)) {
        return radio(id, node);
      }
      if ("Panel".equals(type)) {
        return panel(id, node);
      }
      if ("VBox".equals(type)) {
        return vbox(id, node);
      }
      if ("HBox".equals(type)) {
        return hbox(id, node);
      }
      if ("Grid".equals(type)) {
        return grid(id, node);
      }
      if ("Spacer".equals(type)) {
        return spacer(id, node);
      }
      if ("Scroll".equals(type)) {
        return scroll(id, node);
      }
      if ("ModalOverlay".equals(type)) {
        return modal(id, node);
      }
      if ("Dropdown".equals(type)) {
        return dropdown(id, node);
      }
      if ("List".equals(type)) {
        return list(id, node);
      }
      if ("Tabs".equals(type)) {
        return tabs(id, node);
      }
      throw new EngineException("Unknown widget type " + type);
    }

    private Button button(String id, JsonValue node) {
      requireKeys(
          node,
          withCommon("label", "labelKey", "enabled", "role", "variation", "selected", "icon", "iconTint"),
          "Button");
      Button button =
          node.has("labelKey")
              ? session.buttonKey(id, node.getString("labelKey"))
              : session.button(id, node.getString("label", ""));
      if (node.has("label") && node.has("labelKey")) {
        throw new EngineException("Button cannot set both label and labelKey");
      }
      if (node.has("enabled")) {
        button.enabled(node.getBoolean("enabled"));
      }
      if (node.has("role")) {
        button.role(parseEnum(TextStyle.Role.class, node.getString("role"), "role"));
      }
      if (node.has("variation")) {
        button.variation(node.getString("variation"));
      }
      if (node.has("selected")) {
        button.selected(node.getBoolean("selected"));
      }
      if (node.has("icon")) {
        button.icon(node.getString("icon"));
      }
      if (node.has("iconTint")) {
        float[] c = rgba(node, "iconTint");
        button.iconTint(c[0], c[1], c[2], c[3]);
      }
      return button;
    }

    private Label label(String id, JsonValue node) {
      requireKeys(node, withCommon("text", "textKey", "role", "wrap", "color", "fill", "variation"), "Label");
      Label label =
          node.has("textKey")
              ? session.labelKey(id, node.getString("textKey"))
              : session.label(id, node.getString("text", ""));
      if (node.has("text") && node.has("textKey")) {
        throw new EngineException("Label cannot set both text and textKey");
      }
      applyLabelProps(label, node);
      return label;
    }

    private void applyLabelProps(Label label, JsonValue node) {
      if (node.has("role")) {
        label.role(parseEnum(TextStyle.Role.class, node.getString("role"), "role"));
      }
      if (node.has("wrap")) {
        label.wrap(node.getBoolean("wrap"));
      }
      if (node.has("color")) {
        float[] c = rgba(node, "color");
        label.color(c[0], c[1], c[2], c[3]);
      }
      if (node.has("fill")) {
        float[] c = rgba(node, "fill");
        label.fill(c[0], c[1], c[2], c[3]);
      }
      if (node.has("variation")) {
        label.variation(node.getString("variation"));
      }
    }

    private Toggle toggle(String id, JsonValue node) {
      requireKeys(node, withCommon("checked", "enabled", "labelledBy"), "Toggle");
      Toggle toggle = session.toggle(id);
      if (node.has("checked")) {
        toggle.checked(node.getBoolean("checked"));
      }
      if (node.has("enabled")) {
        toggle.enabled(node.getBoolean("enabled"));
      }
      bindLabel(toggle, node);
      return toggle;
    }

    private Slider slider(String id, JsonValue node) {
      requireKeys(node, withCommon("min", "max", "step", "value", "enabled", "labelledBy"), "Slider");
      Slider slider = session.slider(id);
      if (node.has("max")) {
        slider.max(node.getFloat("max"));
      }
      if (node.has("min")) {
        slider.min(node.getFloat("min"));
      }
      if (node.has("step")) {
        slider.step(node.getFloat("step"));
      }
      if (node.has("value")) {
        slider.value(node.getFloat("value"));
      }
      if (node.has("enabled")) {
        slider.enabled(node.getBoolean("enabled"));
      }
      bindLabel(slider, node);
      return slider;
    }

    private TextField textField(String id, JsonValue node) {
      requireKeys(
          node,
          withCommon("text", "caret", "selectionAnchor", "placeholder", "placeholderKey", "enabled", "labelledBy"),
          "TextField");
      TextField field =
          node.has("placeholderKey")
              ? session.textFieldKey(id, node.getString("placeholderKey"))
              : session.textField(id);
      if (node.has("placeholder") && node.has("placeholderKey")) {
        throw new EngineException("TextField cannot set both placeholder and placeholderKey");
      }
      if (node.has("text")) {
        field.text(node.getString("text"));
      }
      if (node.has("caret")) {
        field.caret(node.getInt("caret"));
      }
      if (node.has("selectionAnchor")) {
        field.selectionAnchor(node.getInt("selectionAnchor"));
      }
      if (node.has("placeholder")) {
        field.placeholder(node.getString("placeholder"));
      }
      if (node.has("enabled")) {
        field.enabled(node.getBoolean("enabled"));
      }
      bindLabel(field, node);
      return field;
    }

    private ProgressBar progress(String id, JsonValue node) {
      requireKeys(node, withCommon("min", "max", "value"), "ProgressBar");
      ProgressBar progress = session.progress(id);
      if (node.has("max")) {
        progress.max(node.getFloat("max"));
      }
      if (node.has("min")) {
        progress.min(node.getFloat("min"));
      }
      if (node.has("value")) {
        progress.value(node.getFloat("value"));
      }
      return progress;
    }

    private Image image(String id, JsonValue node) {
      requireKeys(node, withCommon("path", "size", "tint"), "Image");
      if (!node.has("path")) {
        throw new EngineException("Image path is required");
      }
      Image image = session.image(id, node.getString("path"));
      if (node.has("size")) {
        float[] s = size2(node);
        image.size(s[0], s[1]);
      }
      if (node.has("tint")) {
        float[] c = rgba(node, "tint");
        image.tint(c[0], c[1], c[2], c[3]);
      }
      return image;
    }

    private ColorRect colorRect(String id, JsonValue node) {
      requireKeys(node, withCommon("size", "color", "shape"), "ColorRect");
      ColorRect fill = session.colorRect(id);
      if (node.has("size")) {
        float[] s = size2(node);
        fill.size(s[0], s[1]);
      }
      if (node.has("color")) {
        float[] c = rgba(node, "color");
        fill.color(c[0], c[1], c[2], c[3]);
      }
      if (node.has("shape")) {
        fill.shape(parseEnum(ColorRect.Shape.class, node.getString("shape"), "shape"));
      }
      return fill;
    }

    private CheckBox checkbox(String id, JsonValue node) {
      requireKeys(node, withCommon("label", "labelKey", "checked", "enabled"), "CheckBox");
      CheckBox box =
          node.has("labelKey")
              ? session.checkboxKey(id, node.getString("labelKey"))
              : session.checkbox(id, node.getString("label", ""));
      if (node.has("label") && node.has("labelKey")) {
        throw new EngineException("CheckBox cannot set both label and labelKey");
      }
      if (node.has("checked")) {
        box.checked(node.getBoolean("checked"));
      }
      if (node.has("enabled")) {
        box.enabled(node.getBoolean("enabled"));
      }
      return box;
    }

    private RadioGroup radioGroup(String id, JsonValue node) {
      requireKeys(node, withCommon("orientation", "wrap", "selected", "children"), "RadioGroup");
      RadioGroup group = session.radioGroup(id);
      if (node.has("orientation")) {
        group.orientation(parseEnum(RadioGroup.Orientation.class, node.getString("orientation"), "orientation"));
      }
      if (node.has("wrap")) {
        group.wrap(node.getBoolean("wrap"));
      }
      JsonValue children = node.get("children");
      if (children != null) {
        if (!children.isArray()) {
          throw new EngineException("RadioGroup children must be an array");
        }
        for (JsonValue child = children.child; child != null; child = child.next) {
          UiNode radio = widget(child);
          if (!(radio instanceof Radio)) {
            throw new EngineException("RadioGroup children must be Radio");
          }
          group.add((Radio) radio);
        }
      }
      if (node.has("selected")) {
        group.selected(rewrite(node.getString("selected")));
      }
      return group;
    }

    private Radio radio(String id, JsonValue node) {
      requireKeys(node, withCommon("label", "labelKey", "enabled", "variation"), "Radio");
      Radio radio =
          node.has("labelKey")
              ? session.radioKey(id, node.getString("labelKey"))
              : session.radio(id, node.getString("label", ""));
      if (node.has("label") && node.has("labelKey")) {
        throw new EngineException("Radio cannot set both label and labelKey");
      }
      if (node.has("enabled")) {
        radio.enabled(node.getBoolean("enabled"));
      }
      if (node.has("variation")) {
        radio.variation(node.getString("variation"));
      }
      return radio;
    }

    private Panel panel(String id, JsonValue node) {
      requireKeys(node, withCommon("pad", "children"), "Panel");
      Panel panel = session.panelForDocument(id);
      if (node.has("pad")) {
        panel.pad(node.getFloat("pad"));
      }
      addChildren(panel, node.get("children"));
      return panel;
    }

    private VBox vbox(String id, JsonValue node) {
      requireKeys(node, withCommon("gap", "pad", "align", "expand", "children"), "VBox");
      VBox box = session.vbox(id);
      if (node.has("gap")) {
        box.gap(node.getFloat("gap"));
      }
      if (node.has("pad")) {
        box.pad(node.getFloat("pad"));
      }
      if (node.has("align")) {
        box.align(parseEnum(Align.class, node.getString("align"), "align"));
      }
      addChildren(box, node.get("children"));
      applyExpand(box, node.get("expand"));
      return box;
    }

    private HBox hbox(String id, JsonValue node) {
      requireKeys(node, withCommon("gap", "pad", "align", "expand", "children"), "HBox");
      HBox box = session.hbox(id);
      if (node.has("gap")) {
        box.gap(node.getFloat("gap"));
      }
      if (node.has("pad")) {
        box.pad(node.getFloat("pad"));
      }
      if (node.has("align")) {
        box.align(parseEnum(Align.class, node.getString("align"), "align"));
      }
      addChildren(box, node.get("children"));
      applyExpand(box, node.get("expand"));
      return box;
    }

    private Grid grid(String id, JsonValue node) {
      requireKeys(node, withCommon("columns", "gap", "pad", "cellSize", "children"), "Grid");
      Grid grid = session.grid(id);
      if (node.has("columns")) {
        grid.columns(node.getInt("columns"));
      }
      if (node.has("gap")) {
        grid.gap(node.getFloat("gap"));
      }
      if (node.has("pad")) {
        grid.pad(node.getFloat("pad"));
      }
      if (node.has("cellSize")) {
        grid.cellSize(node.getFloat("cellSize"));
      }
      addChildren(grid, node.get("children"));
      return grid;
    }

    private Spacer spacer(String id, JsonValue node) {
      requireKeys(node, withCommon("size"), "Spacer");
      Spacer spacer = session.spacer(id);
      if (node.has("size")) {
        spacer.size(node.getFloat("size"));
      }
      return spacer;
    }

    private Scroll scroll(String id, JsonValue node) {
      requireKeys(node, withCommon("axis", "offset", "followFocus", "viewportHeight", "viewportWidth", "children"), "Scroll");
      Scroll scroll = session.scroll(id);
      if (node.has("axis")) {
        scroll.axis(parseEnum(Scroll.Axis.class, node.getString("axis"), "axis"));
      }
      if (node.has("offset")) {
        scroll.offset(node.getFloat("offset"));
      }
      if (node.has("followFocus")) {
        scroll.followFocus(node.getBoolean("followFocus"));
      }
      if (node.has("viewportHeight")) {
        scroll.viewportHeight(node.getFloat("viewportHeight"));
      }
      if (node.has("viewportWidth")) {
        scroll.viewportWidth(node.getFloat("viewportWidth"));
      }
      JsonValue children = node.get("children");
      if (children != null) {
        if (!children.isArray() || children.size > 1) {
          throw new EngineException("Scroll children must be an array of at most one widget");
        }
        if (children.child != null) {
          scroll.add(widget(children.child));
        }
      }
      return scroll;
    }

    private ModalOverlay modal(String id, JsonValue node) {
      requireKeys(node, withCommon("children", "dismissId", "dismiss", "dismissKey", "dismissOnCancel"), "ModalOverlay");
      ModalOverlay modal = session.modalOverlay(id);
      addChildren(modal, node.get("children"));
      if (node.has("dismiss") && node.has("dismissKey")) {
        throw new EngineException("ModalOverlay cannot set both dismiss and dismissKey");
      }
      if (node.has("dismiss") || node.has("dismissKey")) {
        if (!node.has("dismissId")) {
          throw new EngineException("ModalOverlay dismiss requires dismissId");
        }
        if (node.has("dismissKey")) {
          modal.dismissKey(rewrite(node.getString("dismissId")), node.getString("dismissKey"));
        } else {
          modal.dismiss(rewrite(node.getString("dismissId")), node.getString("dismiss"));
        }
      }
      if (node.has("dismissOnCancel")) {
        modal.dismissOnCancel(node.getBoolean("dismissOnCancel"));
      }
      return modal;
    }

    private Dropdown dropdown(String id, JsonValue node) {
      requireKeys(node, withCommon("placeholderKey", "items", "selected", "open", "enabled"), "Dropdown");
      Dropdown dropdown =
          node.has("placeholderKey")
              ? session.dropdown(id, node.getString("placeholderKey"))
              : session.dropdown(id, null);
      addItems(dropdown, node.get("items"));
      if (node.has("selected")) {
        dropdown.selected(rewrite(node.getString("selected")));
      }
      if (node.has("open")) {
        dropdown.open(node.getBoolean("open"));
      }
      if (node.has("enabled")) {
        dropdown.enabled(node.getBoolean("enabled"));
      }
      return dropdown;
    }

    private io.github.worldsmiths.core.ui.List list(String id, JsonValue node) {
      requireKeys(node, withCommon("items", "selected", "followFocus", "viewportHeight"), "List");
      io.github.worldsmiths.core.ui.List list = session.list(id);
      addItems(list, node.get("items"));
      if (node.has("selected")) {
        list.selected(rewrite(node.getString("selected")));
      }
      if (node.has("followFocus")) {
        list.followFocus(node.getBoolean("followFocus"));
      }
      if (node.has("viewportHeight")) {
        list.viewportHeight(node.getFloat("viewportHeight"));
      }
      return list;
    }

    private Tabs tabs(String id, JsonValue node) {
      requireKeys(node, withCommon("tabs", "selected"), "Tabs");
      Tabs tabs = session.tabs(id);
      JsonValue tabValues = node.get("tabs");
      if (tabValues != null) {
        if (!tabValues.isArray()) {
          throw new EngineException("Tabs tabs must be an array");
        }
        for (JsonValue tab = tabValues.child; tab != null; tab = tab.next) {
          requireKeys(tab, keys("id", "label", "labelKey", "page"), "tab");
          String tabId = tab.getString("id", null);
          if (tabId == null || tabId.isEmpty()) {
            throw new EngineException("tab id must be non-empty");
          }
          tabId = rewrite(tabId);
          if (tab.has("label") && tab.has("labelKey")) {
            throw new EngineException("tab cannot set both label and labelKey");
          }
          if (tab.has("labelKey")) {
            tabs.tabKey(tabId, tab.getString("labelKey"));
          } else {
            tabs.tab(tabId, tab.getString("label", ""));
          }
          if (tab.has("page")) {
            tabs.page(tabId, widget(tab.get("page")));
          }
        }
      }
      if (node.has("selected")) {
        tabs.selected(rewrite(node.getString("selected")));
      }
      return tabs;
    }

    private void addItems(Dropdown dropdown, JsonValue items) {
      if (items == null) {
        return;
      }
      if (!items.isArray()) {
        throw new EngineException("Dropdown items must be an array");
      }
      for (JsonValue item = items.child; item != null; item = item.next) {
        requireKeys(item, keys("id", "label", "labelKey"), "item");
        String itemId = item.getString("id", null);
        if (itemId == null || itemId.isEmpty()) {
          throw new EngineException("item id must be non-empty");
        }
        itemId = rewrite(itemId);
        if (item.has("label") && item.has("labelKey")) {
          throw new EngineException("item cannot set both label and labelKey");
        }
        if (item.has("labelKey")) {
          dropdown.itemKey(itemId, item.getString("labelKey"));
        } else {
          dropdown.item(itemId, item.getString("label", ""));
        }
      }
    }

    private void addItems(io.github.worldsmiths.core.ui.List list, JsonValue items) {
      if (items == null) {
        return;
      }
      if (!items.isArray()) {
        throw new EngineException("List items must be an array");
      }
      for (JsonValue item = items.child; item != null; item = item.next) {
        requireKeys(item, keys("id", "label", "labelKey"), "item");
        String itemId = item.getString("id", null);
        if (itemId == null || itemId.isEmpty()) {
          throw new EngineException("item id must be non-empty");
        }
        itemId = rewrite(itemId);
        if (item.has("label") && item.has("labelKey")) {
          throw new EngineException("item cannot set both label and labelKey");
        }
        if (item.has("labelKey")) {
          list.itemKey(itemId, item.getString("labelKey"));
        } else {
          list.item(itemId, item.getString("label", ""));
        }
      }
    }

    private void addChildren(Panel panel, JsonValue children) {
      eachChild(children, "Panel", panel);
    }

    private void addChildren(VBox box, JsonValue children) {
      eachChild(children, "VBox", box);
    }

    private void addChildren(HBox box, JsonValue children) {
      eachChild(children, "HBox", box);
    }

    private void addChildren(Grid grid, JsonValue children) {
      eachChild(children, "Grid", grid);
    }

    private void addChildren(ModalOverlay modal, JsonValue children) {
      eachChild(children, "ModalOverlay", modal);
    }

    private void eachChild(JsonValue children, String owner, Object container) {
      if (children == null) {
        return;
      }
      if (!children.isArray()) {
        throw new EngineException(owner + " children must be an array");
      }
      for (JsonValue child = children.child; child != null; child = child.next) {
        UiNode node = widget(child);
        if (container instanceof Panel) {
          ((Panel) container).add(node);
        } else if (container instanceof VBox) {
          ((VBox) container).add(node);
        } else if (container instanceof HBox) {
          ((HBox) container).add(node);
        } else if (container instanceof Grid) {
          ((Grid) container).add(node);
        } else if (container instanceof ModalOverlay) {
          ((ModalOverlay) container).add(node);
        }
      }
    }

    private void applyExpand(VBox box, JsonValue expand) {
      if (expand == null) {
        return;
      }
      if (!expand.isArray()) {
        throw new EngineException("VBox expand must be an array of child ids");
      }
      for (JsonValue id = expand.child; id != null; id = id.next) {
        String childId = rewrite(id.asString());
        UiNode child = session.findById(childId);
        if (child == null) {
          throw new EngineException("VBox expand names unknown id " + id.asString());
        }
        box.expand(child);
      }
    }

    private void applyExpand(HBox box, JsonValue expand) {
      if (expand == null) {
        return;
      }
      if (!expand.isArray()) {
        throw new EngineException("HBox expand must be an array of child ids");
      }
      for (JsonValue id = expand.child; id != null; id = id.next) {
        String childId = rewrite(id.asString());
        UiNode child = session.findById(childId);
        if (child == null) {
          throw new EngineException("HBox expand names unknown id " + id.asString());
        }
        box.expand(child);
      }
    }

    private void applyCommon(UiNode node, JsonValue json) {
      if (json.has("visible")) {
        node.visible(json.getBoolean("visible"));
      }
      if (json.has("tooltip") && json.has("tooltipKey")) {
        throw new EngineException("UI widget cannot set both tooltip and tooltipKey");
      }
      if (json.has("tooltip")) {
        node.tooltip(json.getString("tooltip"));
      }
      if (json.has("tooltipKey")) {
        node.tooltipKey(json.getString("tooltipKey"));
      }
      if (json.has("accessibleName") && json.has("accessibleNameKey")) {
        throw new EngineException("UI widget cannot set both accessibleName and accessibleNameKey");
      }
      if (json.has("accessibleName")) {
        node.accessibleName(json.getString("accessibleName"));
      }
      if (json.has("accessibleNameKey")) {
        node.accessibleNameKey(json.getString("accessibleNameKey"));
      }
    }

    private void bindLabel(Labellable control, JsonValue node) {
      if (node.has("labelledBy")) {
        labelledBy.add(new LabelBind(control, rewrite(node.getString("labelledBy"))));
      }
    }

    void applyLabelledBy() {
      for (LabelBind bind : labelledBy) {
        UiNode found = session.findById(bind.labelId);
        if (!(found instanceof Label)) {
          throw new EngineException("labelledBy requires a Label id: " + bind.labelId);
        }
        bind.control.labelledBy((Label) found);
      }
    }

    void requireLegalRoots() {
      int panels = 0;
      int modals = 0;
      for (UiSession.SessionRoot root : session.roots) {
        if (root instanceof UiSession.SessionPanel) {
          panels++;
        } else if (root instanceof UiSession.SessionModal) {
          modals++;
        }
      }
      if (panels > 1) {
        throw new EngineException("second root Panel is not allowed");
      }
      if (modals > 1) {
        throw new EngineException("second Modal is not allowed");
      }
    }
  }
}
