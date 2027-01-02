package io.github.worldsmiths.core.ui;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.SerializationException;
import io.github.worldsmiths.core.EngineException;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * Theme asset decode. Public API stays GDX-free; LibGDX {@link JsonReader} is used inside ws-core
 * the way {@link UiCodec} uses LibGDX JSON.
 */
final class ThemeCodec {

  static final int SCHEMA_VERSION = 1;

  private ThemeCodec() {}

  static Theme decode(String json) {
    if (json == null) {
      throw new EngineException("Theme JSON must be non-null");
    }
    JsonValue root;
    try {
      root = new JsonReader().parse(json);
    } catch (SerializationException e) {
      throw new EngineException("Theme is not valid JSON", e);
    }
    if (root == null || !root.isObject()) {
      throw new EngineException("Theme must be a JSON object");
    }
    requireKeys(root, THEME_KEYS, "theme");
    if (!root.has("schemaVersion")) {
      throw new EngineException("Theme schemaVersion is required");
    }
    int version = root.getInt("schemaVersion");
    if (version != SCHEMA_VERSION) {
      throw new EngineException("Unsupported schemaVersion: " + version);
    }
    Theme defaults = Theme.defaults();
    float[] panel = role(root, "panel", defaults.panelR, defaults.panelG, defaults.panelB, defaults.panelA);
    float[] button =
        role(root, "button", defaults.buttonR, defaults.buttonG, defaults.buttonB, defaults.buttonA);
    float[] focus = role(root, "focus", defaults.focusR, defaults.focusG, defaults.focusB, defaults.focusA);
    float[] toggleOn =
        role(root, "toggleOn", defaults.toggleOnR, defaults.toggleOnG, defaults.toggleOnB, defaults.toggleOnA);
    float[] toggleOff =
        role(
            root,
            "toggleOff",
            defaults.toggleOffR,
            defaults.toggleOffG,
            defaults.toggleOffB,
            defaults.toggleOffA);
    float[] sliderTrack =
        role(
            root,
            "sliderTrack",
            defaults.sliderTrackR,
            defaults.sliderTrackG,
            defaults.sliderTrackB,
            defaults.sliderTrackA);
    float[] sliderFill =
        role(
            root,
            "sliderFill",
            defaults.sliderFillR,
            defaults.sliderFillG,
            defaults.sliderFillB,
            defaults.sliderFillA);
    float[] sliderThumb =
        role(
            root,
            "sliderThumb",
            defaults.sliderThumbR,
            defaults.sliderThumbG,
            defaults.sliderThumbB,
            defaults.sliderThumbA);
    float[] scrollTrack =
        role(
            root,
            "scrollTrack",
            defaults.scrollTrackR,
            defaults.scrollTrackG,
            defaults.scrollTrackB,
            defaults.scrollTrackA);
    float[] progressTrack =
        role(
            root,
            "progressTrack",
            defaults.progressTrackR,
            defaults.progressTrackG,
            defaults.progressTrackB,
            defaults.progressTrackA);
    float[] progressFill =
        role(
            root,
            "progressFill",
            defaults.progressFillR,
            defaults.progressFillG,
            defaults.progressFillB,
            defaults.progressFillA);
    float[] checkboxBox =
        role(
            root,
            "checkboxBox",
            defaults.checkboxBoxR,
            defaults.checkboxBoxG,
            defaults.checkboxBoxB,
            defaults.checkboxBoxA);
    float[] checkboxMark =
        role(
            root,
            "checkboxMark",
            defaults.checkboxMarkR,
            defaults.checkboxMarkG,
            defaults.checkboxMarkB,
            defaults.checkboxMarkA);
    float[] fieldFill =
        role(
            root,
            "fieldFill",
            defaults.fieldFillR,
            defaults.fieldFillG,
            defaults.fieldFillB,
            defaults.fieldFillA);
    float[] fieldCaret =
        role(
            root,
            "fieldCaret",
            defaults.fieldCaretR,
            defaults.fieldCaretG,
            defaults.fieldCaretB,
            defaults.fieldCaretA);
    float[] fieldPlaceholder =
        role(
            root,
            "fieldPlaceholder",
            defaults.fieldPlaceholderR,
            defaults.fieldPlaceholderG,
            defaults.fieldPlaceholderB,
            defaults.fieldPlaceholderA);
    float[] hover = role(root, "hover", defaults.hoverR, defaults.hoverG, defaults.hoverB, defaults.hoverA);
    float[] pressed =
        role(root, "pressed", defaults.pressedR, defaults.pressedG, defaults.pressedB, defaults.pressedA);
    float[] selected =
        role(
            root,
            "selected",
            defaults.selectedR,
            defaults.selectedG,
            defaults.selectedB,
            defaults.selectedA);
    TextStyle body = size(root, "body", defaults.body);
    TextStyle title = size(root, "title", defaults.title);
    String panelNinePath = defaults.panelNinePath;
    float panelNineLeft = defaults.panelNineLeft;
    float panelNineRight = defaults.panelNineRight;
    float panelNineTop = defaults.panelNineTop;
    float panelNineBottom = defaults.panelNineBottom;
    if (root.has("panelNine")) {
      JsonValue nine = root.get("panelNine");
      if (nine == null || !nine.isObject()) {
        throw new EngineException("Theme panelNine must be a JSON object");
      }
      requireKeys(nine, PANEL_NINE_KEYS, "panelNine");
      if (!nine.has("path")
          || !nine.has("left")
          || !nine.has("right")
          || !nine.has("top")
          || !nine.has("bottom")) {
        throw new EngineException("Theme panelNine requires path, left, right, top, and bottom");
      }
      panelNinePath = nine.getString("path");
      panelNineLeft = finite(nine.getFloat("left"), "panelNine.left");
      panelNineRight = finite(nine.getFloat("right"), "panelNine.right");
      panelNineTop = finite(nine.getFloat("top"), "panelNine.top");
      panelNineBottom = finite(nine.getFloat("bottom"), "panelNine.bottom");
    }
    Theme theme =
        new Theme(
            panel[0],
            panel[1],
            panel[2],
            panel[3],
            button[0],
            button[1],
            button[2],
            button[3],
            focus[0],
            focus[1],
            focus[2],
            focus[3],
            toggleOn[0],
            toggleOn[1],
            toggleOn[2],
            toggleOn[3],
            toggleOff[0],
            toggleOff[1],
            toggleOff[2],
            toggleOff[3],
            sliderTrack[0],
            sliderTrack[1],
            sliderTrack[2],
            sliderTrack[3],
            sliderFill[0],
            sliderFill[1],
            sliderFill[2],
            sliderFill[3],
            sliderThumb[0],
            sliderThumb[1],
            sliderThumb[2],
            sliderThumb[3],
            scrollTrack[0],
            scrollTrack[1],
            scrollTrack[2],
            scrollTrack[3],
            progressTrack[0],
            progressTrack[1],
            progressTrack[2],
            progressTrack[3],
            progressFill[0],
            progressFill[1],
            progressFill[2],
            progressFill[3],
            checkboxBox[0],
            checkboxBox[1],
            checkboxBox[2],
            checkboxBox[3],
            checkboxMark[0],
            checkboxMark[1],
            checkboxMark[2],
            checkboxMark[3],
            fieldFill[0],
            fieldFill[1],
            fieldFill[2],
            fieldFill[3],
            fieldCaret[0],
            fieldCaret[1],
            fieldCaret[2],
            fieldCaret[3],
            fieldPlaceholder[0],
            fieldPlaceholder[1],
            fieldPlaceholder[2],
            fieldPlaceholder[3],
            body,
            title,
            panelNinePath,
            panelNineLeft,
            panelNineRight,
            panelNineTop,
            panelNineBottom,
            hover[0],
            hover[1],
            hover[2],
            hover[3],
            pressed[0],
            pressed[1],
            pressed[2],
            pressed[3],
            selected[0],
            selected[1],
            selected[2],
            selected[3],
            Collections.<String, Theme.ButtonVariation>emptyMap(),
            Collections.<String, Theme.RadioVariation>emptyMap(),
            Collections.<String, Theme.LabelVariation>emptyMap());
    if (root.has("buttonVariations")) {
      theme = decodeButtonVariations(root.get("buttonVariations"), theme);
    }
    if (root.has("radioVariations")) {
      theme = decodeRadioVariations(root.get("radioVariations"), theme);
    }
    if (root.has("labelVariations")) {
      theme = decodeLabelVariations(root.get("labelVariations"), theme);
    }
    return theme;
  }

  private static final Set<String> THEME_KEYS =
      keys(
          "schemaVersion",
          "panel",
          "button",
          "focus",
          "toggleOn",
          "toggleOff",
          "sliderTrack",
          "sliderFill",
          "sliderThumb",
          "scrollTrack",
          "progressTrack",
          "progressFill",
          "checkboxBox",
          "checkboxMark",
          "fieldFill",
          "fieldCaret",
          "fieldPlaceholder",
          "body",
          "title",
          "panelNine",
          "hover",
          "pressed",
          "selected",
          "buttonVariations",
          "radioVariations",
          "labelVariations");

  private static final Set<String> PANEL_NINE_KEYS = keys("path", "left", "right", "top", "bottom");

  private static final Set<String> BUTTON_VARIATION_KEYS = keys("fill", "selected");

  private static final Set<String> RADIO_VARIATION_KEYS = keys("fill", "selected");

  private static final Set<String> LABEL_VARIATION_KEYS = keys("color", "fill");

  private static Theme decodeButtonVariations(JsonValue node, Theme theme) {
    if (node == null || !node.isObject()) {
      throw new EngineException("Theme buttonVariations must be a JSON object");
    }
    Theme next = theme;
    for (JsonValue child = node.child; child != null; child = child.next) {
      if (child.name == null || child.name.isEmpty()) {
        throw new EngineException("Button variation name must be non-empty");
      }
      if (!child.isObject()) {
        throw new EngineException("Theme button variation '" + child.name + "' must be a JSON object");
      }
      requireKeys(child, BUTTON_VARIATION_KEYS, "buttonVariations." + child.name);
      float[] fill = rgba(child, "fill", "buttonVariations." + child.name + ".fill");
      float[] selected = rgba(child, "selected", "buttonVariations." + child.name + ".selected");
      next =
          next.withButtonVariation(
              child.name,
              fill[0],
              fill[1],
              fill[2],
              fill[3],
              selected[0],
              selected[1],
              selected[2],
              selected[3]);
    }
    return next;
  }

  private static Theme decodeRadioVariations(JsonValue node, Theme theme) {
    if (node == null || !node.isObject()) {
      throw new EngineException("Theme radioVariations must be a JSON object");
    }
    Theme next = theme;
    for (JsonValue child = node.child; child != null; child = child.next) {
      if (child.name == null || child.name.isEmpty()) {
        throw new EngineException("Radio variation name must be non-empty");
      }
      if (!child.isObject()) {
        throw new EngineException("Theme radio variation '" + child.name + "' must be a JSON object");
      }
      requireKeys(child, RADIO_VARIATION_KEYS, "radioVariations." + child.name);
      float[] fill = rgba(child, "fill", "radioVariations." + child.name + ".fill");
      if (child.has("selected")) {
        float[] selected = rgba(child, "selected", "radioVariations." + child.name + ".selected");
        next =
            next.withRadioVariation(
                child.name,
                fill[0],
                fill[1],
                fill[2],
                fill[3],
                selected[0],
                selected[1],
                selected[2],
                selected[3]);
      } else {
        next = next.withRadioVariation(child.name, fill[0], fill[1], fill[2], fill[3]);
      }
    }
    return next;
  }

  private static Theme decodeLabelVariations(JsonValue node, Theme theme) {
    if (node == null || !node.isObject()) {
      throw new EngineException("Theme labelVariations must be a JSON object");
    }
    Theme next = theme;
    for (JsonValue child = node.child; child != null; child = child.next) {
      if (child.name == null || child.name.isEmpty()) {
        throw new EngineException("Label variation name must be non-empty");
      }
      if (!child.isObject()) {
        throw new EngineException("Theme label variation '" + child.name + "' must be a JSON object");
      }
      requireKeys(child, LABEL_VARIATION_KEYS, "labelVariations." + child.name);
      float[] color = rgba(child, "color", "labelVariations." + child.name + ".color");
      float[] fill = rgba(child, "fill", "labelVariations." + child.name + ".fill");
      next =
          next.withLabelVariation(
              child.name, color[0], color[1], color[2], color[3], fill[0], fill[1], fill[2], fill[3]);
    }
    return next;
  }

  private static float[] role(
      JsonValue root, String field, float r, float g, float b, float a) {
    if (!root.has(field)) {
      return new float[] {r, g, b, a};
    }
    return rgba(root, field, field);
  }

  private static TextStyle size(JsonValue root, String field, TextStyle fallback) {
    if (!root.has(field)) {
      return fallback;
    }
    JsonValue value = root.get(field);
    if (value == null || !value.isNumber()) {
      throw new EngineException("Theme " + field + " must be a finite size");
    }
    return new TextStyle(finite(value.asFloat(), field));
  }

  private static float[] rgba(JsonValue node, String field, String where) {
    if (!node.has(field)) {
      throw new EngineException("Theme " + where + " is required");
    }
    JsonValue value = node.get(field);
    if (value == null || !value.isArray() || value.size != 4) {
      throw new EngineException("Theme " + where + " must be an RGBA array of 4 numbers");
    }
    float[] out = new float[4];
    int i = 0;
    for (JsonValue c = value.child; c != null; c = c.next) {
      if (c == null || !c.isNumber()) {
        throw new EngineException("Theme " + where + " must be finite RGBA");
      }
      out[i] = finite(c.asFloat(), where);
      i++;
    }
    return out;
  }

  private static float finite(float value, String where) {
    if (!Float.isFinite(value)) {
      throw new EngineException("Theme " + where + " must be finite");
    }
    return value;
  }

  private static void requireKeys(JsonValue object, Set<String> allowed, String where) {
    if (object == null || !object.isObject()) {
      throw new EngineException("Theme " + where + " must be a JSON object");
    }
    for (JsonValue child = object.child; child != null; child = child.next) {
      if (!allowed.contains(child.name)) {
        throw new EngineException("Unknown Theme key '" + child.name + "' on " + where);
      }
    }
  }

  private static Set<String> keys(String... names) {
    HashSet<String> set = new HashSet<String>();
    for (String name : names) {
      set.add(name);
    }
    return set;
  }
}
