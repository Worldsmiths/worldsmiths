package io.github.worldsmiths.core.ui;

import io.github.worldsmiths.core.EngineException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/** Color and typography roles for a {@link UiKit} session. */
public final class Theme {

  public final float panelR;
  public final float panelG;
  public final float panelB;
  public final float panelA;
  public final float buttonR;
  public final float buttonG;
  public final float buttonB;
  public final float buttonA;
  public final float focusR;
  public final float focusG;
  public final float focusB;
  public final float focusA;
  public final float toggleOnR;
  public final float toggleOnG;
  public final float toggleOnB;
  public final float toggleOnA;
  public final float toggleOffR;
  public final float toggleOffG;
  public final float toggleOffB;
  public final float toggleOffA;
  public final float sliderTrackR;
  public final float sliderTrackG;
  public final float sliderTrackB;
  public final float sliderTrackA;
  public final float sliderFillR;
  public final float sliderFillG;
  public final float sliderFillB;
  public final float sliderFillA;
  public final float sliderThumbR;
  public final float sliderThumbG;
  public final float sliderThumbB;
  public final float sliderThumbA;
  public final float scrollTrackR;
  public final float scrollTrackG;
  public final float scrollTrackB;
  public final float scrollTrackA;
  public final float progressTrackR;
  public final float progressTrackG;
  public final float progressTrackB;
  public final float progressTrackA;
  public final float progressFillR;
  public final float progressFillG;
  public final float progressFillB;
  public final float progressFillA;
  /** Checkbox box fill; also used as Radio outer ring chrome. */
  public final float checkboxBoxR;
  public final float checkboxBoxG;
  public final float checkboxBoxB;
  public final float checkboxBoxA;
  /** Checkbox mark fill; also used as Radio selected-dot chrome. */
  public final float checkboxMarkR;
  public final float checkboxMarkG;
  public final float checkboxMarkB;
  public final float checkboxMarkA;
  /** TextField procedural fill chrome. */
  public final float fieldFillR;
  public final float fieldFillG;
  public final float fieldFillB;
  public final float fieldFillA;
  /** TextField caret chrome. */
  public final float fieldCaretR;
  public final float fieldCaretG;
  public final float fieldCaretB;
  public final float fieldCaretA;
  /** TextField placeholder text chrome. */
  public final float fieldPlaceholderR;
  public final float fieldPlaceholderG;
  public final float fieldPlaceholderB;
  public final float fieldPlaceholderA;
  /** Absolute logical px for body leaves (default role). */
  public final TextStyle body;
  /** Absolute logical px for title leaves. */
  public final TextStyle title;
  /**
   * Optional internal path for Panel nine-slice chrome. Null or blank keeps procedural {@code
   * UiGlyphs} Panel fill. When set, Panel draw paints via {@link
   * io.github.worldsmiths.core.Draw2D#nineSlice} with texel borders below.
   */
  public final String panelNinePath;
  /** Left border inset in texels when {@link #panelNinePath} is set. */
  public final float panelNineLeft;
  /** Right border inset in texels when {@link #panelNinePath} is set. */
  public final float panelNineRight;
  /** Top border inset in texels when {@link #panelNinePath} is set. */
  public final float panelNineTop;
  /** Bottom border inset in texels when {@link #panelNinePath} is set. */
  public final float panelNineBottom;
  /** Hover fill for pointer rest on a control. */
  public final float hoverR;
  public final float hoverG;
  public final float hoverB;
  public final float hoverA;
  /** Pressed fill while the pointer is down on a control. */
  public final float pressedR;
  public final float pressedG;
  public final float pressedB;
  public final float pressedA;
  /**
   * Selected fill for an unset {@link Button} with {@code selected true}. Distinct from {@link
   * #buttonR} rest fill and from the kit-owned focus ring.
   */
  public final float selectedR;
  public final float selectedG;
  public final float selectedB;
  public final float selectedA;

  private final Map<String, ButtonVariation> buttonVariations;
  private final Map<String, RadioVariation> radioVariations;
  private final Map<String, LabelVariation> labelVariations;

  /** Named Button fill and selected chrome authored through {@link #withButtonVariation}. */
  public static final class ButtonVariation {
    public final float fillR;
    public final float fillG;
    public final float fillB;
    public final float fillA;
    public final float selectedR;
    public final float selectedG;
    public final float selectedB;
    public final float selectedA;

    ButtonVariation(
        float fillR,
        float fillG,
        float fillB,
        float fillA,
        float selectedR,
        float selectedG,
        float selectedB,
        float selectedA) {
      this.fillR = fillR;
      this.fillG = fillG;
      this.fillB = fillB;
      this.fillA = fillA;
      this.selectedR = selectedR;
      this.selectedG = selectedG;
      this.selectedB = selectedB;
      this.selectedA = selectedA;
    }
  }

  /** Named Radio fill authored through {@link #withRadioVariation}. */
  public static final class RadioVariation {
    public final float fillR;
    public final float fillG;
    public final float fillB;
    public final float fillA;

    RadioVariation(float fillR, float fillG, float fillB, float fillA) {
      this.fillR = fillR;
      this.fillG = fillG;
      this.fillB = fillB;
      this.fillA = fillA;
    }
  }

  /** Named Label text color and fill authored through {@link #withLabelVariation}. */
  public static final class LabelVariation {
    public final float colorR;
    public final float colorG;
    public final float colorB;
    public final float colorA;
    public final float fillR;
    public final float fillG;
    public final float fillB;
    public final float fillA;

    LabelVariation(
        float colorR,
        float colorG,
        float colorB,
        float colorA,
        float fillR,
        float fillG,
        float fillB,
        float fillA) {
      this.colorR = colorR;
      this.colorG = colorG;
      this.colorB = colorB;
      this.colorA = colorA;
      this.fillR = fillR;
      this.fillG = fillG;
      this.fillB = fillB;
      this.fillA = fillA;
    }
  }

  public static Theme defaults() {
    return new Theme(
        0.12f,
        0.12f,
        0.14f,
        0.9f,
        0.25f,
        0.45f,
        0.85f,
        1f,
        1f,
        0.85f,
        0.2f,
        1f,
        0.2f,
        0.7f,
        0.35f,
        1f,
        0.35f,
        0.35f,
        0.4f,
        1f,
        0.22f,
        0.22f,
        0.26f,
        1f,
        0.25f,
        0.55f,
        0.9f,
        1f,
        0.95f,
        0.95f,
        0.98f,
        1f,
        0.08f,
        0.08f,
        0.1f,
        0.55f,
        0.18f,
        0.18f,
        0.22f,
        1f,
        0.3f,
        0.7f,
        0.4f,
        1f,
        0.4f,
        0.4f,
        0.45f,
        1f,
        0.25f,
        0.75f,
        0.4f,
        1f,
        TextStyle.body(),
        TextStyle.title());
  }

  /**
   * Returns a copy of this theme with optional Panel nine-slice skin. Border units are texels.
   * Blank or null {@code path} clears the skin (procedural chrome).
   */
  public Theme withPanelNine(
      String path, float left, float right, float top, float bottom) {
    return new Theme(
        panelR,
        panelG,
        panelB,
        panelA,
        buttonR,
        buttonG,
        buttonB,
        buttonA,
        focusR,
        focusG,
        focusB,
        focusA,
        toggleOnR,
        toggleOnG,
        toggleOnB,
        toggleOnA,
        toggleOffR,
        toggleOffG,
        toggleOffB,
        toggleOffA,
        sliderTrackR,
        sliderTrackG,
        sliderTrackB,
        sliderTrackA,
        sliderFillR,
        sliderFillG,
        sliderFillB,
        sliderFillA,
        sliderThumbR,
        sliderThumbG,
        sliderThumbB,
        sliderThumbA,
        scrollTrackR,
        scrollTrackG,
        scrollTrackB,
        scrollTrackA,
        progressTrackR,
        progressTrackG,
        progressTrackB,
        progressTrackA,
        progressFillR,
        progressFillG,
        progressFillB,
        progressFillA,
        checkboxBoxR,
        checkboxBoxG,
        checkboxBoxB,
        checkboxBoxA,
        checkboxMarkR,
        checkboxMarkG,
        checkboxMarkB,
        checkboxMarkA,
        fieldFillR,
        fieldFillG,
        fieldFillB,
        fieldFillA,
        fieldCaretR,
        fieldCaretG,
        fieldCaretB,
        fieldCaretA,
        fieldPlaceholderR,
        fieldPlaceholderG,
        fieldPlaceholderB,
        fieldPlaceholderA,
        body,
        title,
        path,
        left,
        right,
        top,
        bottom,
        hoverR,
        hoverG,
        hoverB,
        hoverA,
        pressedR,
        pressedG,
        pressedB,
        pressedA,
        selectedR,
        selectedG,
        selectedB,
        selectedA,
        buttonVariations,
        radioVariations,
        labelVariations);
  }

  /**
   * Returns a copy of this theme with hover and pressed fill RGBA. Existing constructors keep the
   * default hover {@code 0.32/0.55/0.95/1} and pressed {@code 0.18/0.35/0.75/1}.
   */
  public Theme withHoverPressed(
      float hoverR,
      float hoverG,
      float hoverB,
      float hoverA,
      float pressedR,
      float pressedG,
      float pressedB,
      float pressedA) {
    return new Theme(
        panelR,
        panelG,
        panelB,
        panelA,
        buttonR,
        buttonG,
        buttonB,
        buttonA,
        focusR,
        focusG,
        focusB,
        focusA,
        toggleOnR,
        toggleOnG,
        toggleOnB,
        toggleOnA,
        toggleOffR,
        toggleOffG,
        toggleOffB,
        toggleOffA,
        sliderTrackR,
        sliderTrackG,
        sliderTrackB,
        sliderTrackA,
        sliderFillR,
        sliderFillG,
        sliderFillB,
        sliderFillA,
        sliderThumbR,
        sliderThumbG,
        sliderThumbB,
        sliderThumbA,
        scrollTrackR,
        scrollTrackG,
        scrollTrackB,
        scrollTrackA,
        progressTrackR,
        progressTrackG,
        progressTrackB,
        progressTrackA,
        progressFillR,
        progressFillG,
        progressFillB,
        progressFillA,
        checkboxBoxR,
        checkboxBoxG,
        checkboxBoxB,
        checkboxBoxA,
        checkboxMarkR,
        checkboxMarkG,
        checkboxMarkB,
        checkboxMarkA,
        fieldFillR,
        fieldFillG,
        fieldFillB,
        fieldFillA,
        fieldCaretR,
        fieldCaretG,
        fieldCaretB,
        fieldCaretA,
        fieldPlaceholderR,
        fieldPlaceholderG,
        fieldPlaceholderB,
        fieldPlaceholderA,
        body,
        title,
        panelNinePath,
        panelNineLeft,
        panelNineRight,
        panelNineTop,
        panelNineBottom,
        hoverR,
        hoverG,
        hoverB,
        hoverA,
        pressedR,
        pressedG,
        pressedB,
        pressedA,
        selectedR,
        selectedG,
        selectedB,
        selectedA,
        buttonVariations,
        radioVariations,
        labelVariations);
  }

  /**
   * Returns a copy of this theme with a named Button variation. Names are author-owned strings, not
   * a closed enum. Blank or null {@code name} fails closed. Unknown names on a Button fail at {@code
   * layout()} / {@code draw()}.
   */
  public Theme withButtonVariation(
      String name,
      float fillR,
      float fillG,
      float fillB,
      float fillA,
      float selectedR,
      float selectedG,
      float selectedB,
      float selectedA) {
    if (name == null || name.isEmpty()) {
      throw new EngineException("Button variation name must be non-empty");
    }
    Map<String, ButtonVariation> next =
        new LinkedHashMap<String, ButtonVariation>(buttonVariations);
    next.put(
        name,
        new ButtonVariation(
            fillR, fillG, fillB, fillA, selectedR, selectedG, selectedB, selectedA));
    return new Theme(
        panelR,
        panelG,
        panelB,
        panelA,
        buttonR,
        buttonG,
        buttonB,
        buttonA,
        focusR,
        focusG,
        focusB,
        focusA,
        toggleOnR,
        toggleOnG,
        toggleOnB,
        toggleOnA,
        toggleOffR,
        toggleOffG,
        toggleOffB,
        toggleOffA,
        sliderTrackR,
        sliderTrackG,
        sliderTrackB,
        sliderTrackA,
        sliderFillR,
        sliderFillG,
        sliderFillB,
        sliderFillA,
        sliderThumbR,
        sliderThumbG,
        sliderThumbB,
        sliderThumbA,
        scrollTrackR,
        scrollTrackG,
        scrollTrackB,
        scrollTrackA,
        progressTrackR,
        progressTrackG,
        progressTrackB,
        progressTrackA,
        progressFillR,
        progressFillG,
        progressFillB,
        progressFillA,
        checkboxBoxR,
        checkboxBoxG,
        checkboxBoxB,
        checkboxBoxA,
        checkboxMarkR,
        checkboxMarkG,
        checkboxMarkB,
        checkboxMarkA,
        fieldFillR,
        fieldFillG,
        fieldFillB,
        fieldFillA,
        fieldCaretR,
        fieldCaretG,
        fieldCaretB,
        fieldCaretA,
        fieldPlaceholderR,
        fieldPlaceholderG,
        fieldPlaceholderB,
        fieldPlaceholderA,
        body,
        title,
        panelNinePath,
        panelNineLeft,
        panelNineRight,
        panelNineTop,
        panelNineBottom,
        hoverR,
        hoverG,
        hoverB,
        hoverA,
        pressedR,
        pressedG,
        pressedB,
        pressedA,
        this.selectedR,
        this.selectedG,
        this.selectedB,
        this.selectedA,
        next,
        radioVariations,
        labelVariations);
  }

  /**
   * Returns a copy of this theme with a named Radio variation. Names are author-owned strings, not a
   * closed enum. Blank or null {@code name} fails closed. Unknown names on a Radio fail at {@code
   * layout()} / {@code draw()}.
   */
  public Theme withRadioVariation(
      String name, float fillR, float fillG, float fillB, float fillA) {
    if (name == null || name.isEmpty()) {
      throw new EngineException("Radio variation name must be non-empty");
    }
    Map<String, RadioVariation> next =
        new LinkedHashMap<String, RadioVariation>(radioVariations);
    next.put(name, new RadioVariation(fillR, fillG, fillB, fillA));
    return new Theme(
        panelR,
        panelG,
        panelB,
        panelA,
        buttonR,
        buttonG,
        buttonB,
        buttonA,
        focusR,
        focusG,
        focusB,
        focusA,
        toggleOnR,
        toggleOnG,
        toggleOnB,
        toggleOnA,
        toggleOffR,
        toggleOffG,
        toggleOffB,
        toggleOffA,
        sliderTrackR,
        sliderTrackG,
        sliderTrackB,
        sliderTrackA,
        sliderFillR,
        sliderFillG,
        sliderFillB,
        sliderFillA,
        sliderThumbR,
        sliderThumbG,
        sliderThumbB,
        sliderThumbA,
        scrollTrackR,
        scrollTrackG,
        scrollTrackB,
        scrollTrackA,
        progressTrackR,
        progressTrackG,
        progressTrackB,
        progressTrackA,
        progressFillR,
        progressFillG,
        progressFillB,
        progressFillA,
        checkboxBoxR,
        checkboxBoxG,
        checkboxBoxB,
        checkboxBoxA,
        checkboxMarkR,
        checkboxMarkG,
        checkboxMarkB,
        checkboxMarkA,
        fieldFillR,
        fieldFillG,
        fieldFillB,
        fieldFillA,
        fieldCaretR,
        fieldCaretG,
        fieldCaretB,
        fieldCaretA,
        fieldPlaceholderR,
        fieldPlaceholderG,
        fieldPlaceholderB,
        fieldPlaceholderA,
        body,
        title,
        panelNinePath,
        panelNineLeft,
        panelNineRight,
        panelNineTop,
        panelNineBottom,
        hoverR,
        hoverG,
        hoverB,
        hoverA,
        pressedR,
        pressedG,
        pressedB,
        pressedA,
        selectedR,
        selectedG,
        selectedB,
        selectedA,
        buttonVariations,
        next,
        labelVariations);
  }

  /**
   * Returns a copy of this theme with a named Label variation. Names are author-owned strings, not a
   * closed enum. Blank or null {@code name} fails closed. Unknown names on a Label fail at {@code
   * layout()} / {@code draw()}.
   */
  public Theme withLabelVariation(
      String name,
      float colorR,
      float colorG,
      float colorB,
      float colorA,
      float fillR,
      float fillG,
      float fillB,
      float fillA) {
    if (name == null || name.isEmpty()) {
      throw new EngineException("Label variation name must be non-empty");
    }
    Map<String, LabelVariation> next =
        new LinkedHashMap<String, LabelVariation>(labelVariations);
    next.put(
        name, new LabelVariation(colorR, colorG, colorB, colorA, fillR, fillG, fillB, fillA));
    return new Theme(
        panelR,
        panelG,
        panelB,
        panelA,
        buttonR,
        buttonG,
        buttonB,
        buttonA,
        focusR,
        focusG,
        focusB,
        focusA,
        toggleOnR,
        toggleOnG,
        toggleOnB,
        toggleOnA,
        toggleOffR,
        toggleOffG,
        toggleOffB,
        toggleOffA,
        sliderTrackR,
        sliderTrackG,
        sliderTrackB,
        sliderTrackA,
        sliderFillR,
        sliderFillG,
        sliderFillB,
        sliderFillA,
        sliderThumbR,
        sliderThumbG,
        sliderThumbB,
        sliderThumbA,
        scrollTrackR,
        scrollTrackG,
        scrollTrackB,
        scrollTrackA,
        progressTrackR,
        progressTrackG,
        progressTrackB,
        progressTrackA,
        progressFillR,
        progressFillG,
        progressFillB,
        progressFillA,
        checkboxBoxR,
        checkboxBoxG,
        checkboxBoxB,
        checkboxBoxA,
        checkboxMarkR,
        checkboxMarkG,
        checkboxMarkB,
        checkboxMarkA,
        fieldFillR,
        fieldFillG,
        fieldFillB,
        fieldFillA,
        fieldCaretR,
        fieldCaretG,
        fieldCaretB,
        fieldCaretA,
        fieldPlaceholderR,
        fieldPlaceholderG,
        fieldPlaceholderB,
        fieldPlaceholderA,
        body,
        title,
        panelNinePath,
        panelNineLeft,
        panelNineRight,
        panelNineTop,
        panelNineBottom,
        hoverR,
        hoverG,
        hoverB,
        hoverA,
        pressedR,
        pressedG,
        pressedB,
        pressedA,
        selectedR,
        selectedG,
        selectedB,
        selectedA,
        buttonVariations,
        radioVariations,
        next);
  }

  /** Panel / button / focus roles; toggle, slider, scroll, progress, and typography use defaults. */
  public Theme(
      float panelR,
      float panelG,
      float panelB,
      float panelA,
      float buttonR,
      float buttonG,
      float buttonB,
      float buttonA,
      float focusR,
      float focusG,
      float focusB,
      float focusA) {
    this(
        panelR,
        panelG,
        panelB,
        panelA,
        buttonR,
        buttonG,
        buttonB,
        buttonA,
        focusR,
        focusG,
        focusB,
        focusA,
        0.2f,
        0.7f,
        0.35f,
        1f,
        0.35f,
        0.35f,
        0.4f,
        1f,
        0.22f,
        0.22f,
        0.26f,
        1f,
        0.25f,
        0.55f,
        0.9f,
        1f,
        0.95f,
        0.95f,
        0.98f,
        1f,
        0.08f,
        0.08f,
        0.1f,
        0.55f,
        0.18f,
        0.18f,
        0.22f,
        1f,
        0.3f,
        0.7f,
        0.4f,
        1f,
        TextStyle.body(),
        TextStyle.title());
  }

  /** Full color roles without progress; progress and typography use defaults. */
  public Theme(
      float panelR,
      float panelG,
      float panelB,
      float panelA,
      float buttonR,
      float buttonG,
      float buttonB,
      float buttonA,
      float focusR,
      float focusG,
      float focusB,
      float focusA,
      float toggleOnR,
      float toggleOnG,
      float toggleOnB,
      float toggleOnA,
      float toggleOffR,
      float toggleOffG,
      float toggleOffB,
      float toggleOffA,
      float sliderTrackR,
      float sliderTrackG,
      float sliderTrackB,
      float sliderTrackA,
      float sliderFillR,
      float sliderFillG,
      float sliderFillB,
      float sliderFillA,
      float sliderThumbR,
      float sliderThumbG,
      float sliderThumbB,
      float sliderThumbA,
      float scrollTrackR,
      float scrollTrackG,
      float scrollTrackB,
      float scrollTrackA) {
    this(
        panelR,
        panelG,
        panelB,
        panelA,
        buttonR,
        buttonG,
        buttonB,
        buttonA,
        focusR,
        focusG,
        focusB,
        focusA,
        toggleOnR,
        toggleOnG,
        toggleOnB,
        toggleOnA,
        toggleOffR,
        toggleOffG,
        toggleOffB,
        toggleOffA,
        sliderTrackR,
        sliderTrackG,
        sliderTrackB,
        sliderTrackA,
        sliderFillR,
        sliderFillG,
        sliderFillB,
        sliderFillA,
        sliderThumbR,
        sliderThumbG,
        sliderThumbB,
        sliderThumbA,
        scrollTrackR,
        scrollTrackG,
        scrollTrackB,
        scrollTrackA,
        0.18f,
        0.18f,
        0.22f,
        1f,
        0.3f,
        0.7f,
        0.4f,
        1f,
        TextStyle.body(),
        TextStyle.title());
  }

  /**
   * Full color roles including progress track/fill; checkbox and typography use defaults ({@link
   * TextStyle#body()} / {@link TextStyle#title()}).
   */
  public Theme(
      float panelR,
      float panelG,
      float panelB,
      float panelA,
      float buttonR,
      float buttonG,
      float buttonB,
      float buttonA,
      float focusR,
      float focusG,
      float focusB,
      float focusA,
      float toggleOnR,
      float toggleOnG,
      float toggleOnB,
      float toggleOnA,
      float toggleOffR,
      float toggleOffG,
      float toggleOffB,
      float toggleOffA,
      float sliderTrackR,
      float sliderTrackG,
      float sliderTrackB,
      float sliderTrackA,
      float sliderFillR,
      float sliderFillG,
      float sliderFillB,
      float sliderFillA,
      float sliderThumbR,
      float sliderThumbG,
      float sliderThumbB,
      float sliderThumbA,
      float scrollTrackR,
      float scrollTrackG,
      float scrollTrackB,
      float scrollTrackA,
      float progressTrackR,
      float progressTrackG,
      float progressTrackB,
      float progressTrackA,
      float progressFillR,
      float progressFillG,
      float progressFillB,
      float progressFillA) {
    this(
        panelR,
        panelG,
        panelB,
        panelA,
        buttonR,
        buttonG,
        buttonB,
        buttonA,
        focusR,
        focusG,
        focusB,
        focusA,
        toggleOnR,
        toggleOnG,
        toggleOnB,
        toggleOnA,
        toggleOffR,
        toggleOffG,
        toggleOffB,
        toggleOffA,
        sliderTrackR,
        sliderTrackG,
        sliderTrackB,
        sliderTrackA,
        sliderFillR,
        sliderFillG,
        sliderFillB,
        sliderFillA,
        sliderThumbR,
        sliderThumbG,
        sliderThumbB,
        sliderThumbA,
        scrollTrackR,
        scrollTrackG,
        scrollTrackB,
        scrollTrackA,
        progressTrackR,
        progressTrackG,
        progressTrackB,
        progressTrackA,
        progressFillR,
        progressFillG,
        progressFillB,
        progressFillA,
        0.4f,
        0.4f,
        0.45f,
        1f,
        0.25f,
        0.75f,
        0.4f,
        1f,
        TextStyle.body(),
        TextStyle.title());
  }

  /** Full color roles without progress; progress and checkbox use defaults. */
  public Theme(
      float panelR,
      float panelG,
      float panelB,
      float panelA,
      float buttonR,
      float buttonG,
      float buttonB,
      float buttonA,
      float focusR,
      float focusG,
      float focusB,
      float focusA,
      float toggleOnR,
      float toggleOnG,
      float toggleOnB,
      float toggleOnA,
      float toggleOffR,
      float toggleOffG,
      float toggleOffB,
      float toggleOffA,
      float sliderTrackR,
      float sliderTrackG,
      float sliderTrackB,
      float sliderTrackA,
      float sliderFillR,
      float sliderFillG,
      float sliderFillB,
      float sliderFillA,
      float sliderThumbR,
      float sliderThumbG,
      float sliderThumbB,
      float sliderThumbA,
      float scrollTrackR,
      float scrollTrackG,
      float scrollTrackB,
      float scrollTrackA,
      TextStyle body,
      TextStyle title) {
    this(
        panelR,
        panelG,
        panelB,
        panelA,
        buttonR,
        buttonG,
        buttonB,
        buttonA,
        focusR,
        focusG,
        focusB,
        focusA,
        toggleOnR,
        toggleOnG,
        toggleOnB,
        toggleOnA,
        toggleOffR,
        toggleOffG,
        toggleOffB,
        toggleOffA,
        sliderTrackR,
        sliderTrackG,
        sliderTrackB,
        sliderTrackA,
        sliderFillR,
        sliderFillG,
        sliderFillB,
        sliderFillA,
        sliderThumbR,
        sliderThumbG,
        sliderThumbB,
        sliderThumbA,
        scrollTrackR,
        scrollTrackG,
        scrollTrackB,
        scrollTrackA,
        0.18f,
        0.18f,
        0.22f,
        1f,
        0.3f,
        0.7f,
        0.4f,
        1f,
        0.4f,
        0.4f,
        0.45f,
        1f,
        0.25f,
        0.75f,
        0.4f,
        1f,
        body,
        title);
  }

  /** Full color roles including progress; checkbox uses defaults. */
  public Theme(
      float panelR,
      float panelG,
      float panelB,
      float panelA,
      float buttonR,
      float buttonG,
      float buttonB,
      float buttonA,
      float focusR,
      float focusG,
      float focusB,
      float focusA,
      float toggleOnR,
      float toggleOnG,
      float toggleOnB,
      float toggleOnA,
      float toggleOffR,
      float toggleOffG,
      float toggleOffB,
      float toggleOffA,
      float sliderTrackR,
      float sliderTrackG,
      float sliderTrackB,
      float sliderTrackA,
      float sliderFillR,
      float sliderFillG,
      float sliderFillB,
      float sliderFillA,
      float sliderThumbR,
      float sliderThumbG,
      float sliderThumbB,
      float sliderThumbA,
      float scrollTrackR,
      float scrollTrackG,
      float scrollTrackB,
      float scrollTrackA,
      float progressTrackR,
      float progressTrackG,
      float progressTrackB,
      float progressTrackA,
      float progressFillR,
      float progressFillG,
      float progressFillB,
      float progressFillA,
      TextStyle body,
      TextStyle title) {
    this(
        panelR,
        panelG,
        panelB,
        panelA,
        buttonR,
        buttonG,
        buttonB,
        buttonA,
        focusR,
        focusG,
        focusB,
        focusA,
        toggleOnR,
        toggleOnG,
        toggleOnB,
        toggleOnA,
        toggleOffR,
        toggleOffG,
        toggleOffB,
        toggleOffA,
        sliderTrackR,
        sliderTrackG,
        sliderTrackB,
        sliderTrackA,
        sliderFillR,
        sliderFillG,
        sliderFillB,
        sliderFillA,
        sliderThumbR,
        sliderThumbG,
        sliderThumbB,
        sliderThumbA,
        scrollTrackR,
        scrollTrackG,
        scrollTrackB,
        scrollTrackA,
        progressTrackR,
        progressTrackG,
        progressTrackB,
        progressTrackA,
        progressFillR,
        progressFillG,
        progressFillB,
        progressFillA,
        0.4f,
        0.4f,
        0.45f,
        1f,
        0.25f,
        0.75f,
        0.4f,
        1f,
        body,
        title);
  }

  /** Full color and typography roles; Panel nine-slice skin unset (procedural chrome). */
  public Theme(
      float panelR,
      float panelG,
      float panelB,
      float panelA,
      float buttonR,
      float buttonG,
      float buttonB,
      float buttonA,
      float focusR,
      float focusG,
      float focusB,
      float focusA,
      float toggleOnR,
      float toggleOnG,
      float toggleOnB,
      float toggleOnA,
      float toggleOffR,
      float toggleOffG,
      float toggleOffB,
      float toggleOffA,
      float sliderTrackR,
      float sliderTrackG,
      float sliderTrackB,
      float sliderTrackA,
      float sliderFillR,
      float sliderFillG,
      float sliderFillB,
      float sliderFillA,
      float sliderThumbR,
      float sliderThumbG,
      float sliderThumbB,
      float sliderThumbA,
      float scrollTrackR,
      float scrollTrackG,
      float scrollTrackB,
      float scrollTrackA,
      float progressTrackR,
      float progressTrackG,
      float progressTrackB,
      float progressTrackA,
      float progressFillR,
      float progressFillG,
      float progressFillB,
      float progressFillA,
      float checkboxBoxR,
      float checkboxBoxG,
      float checkboxBoxB,
      float checkboxBoxA,
      float checkboxMarkR,
      float checkboxMarkG,
      float checkboxMarkB,
      float checkboxMarkA,
      TextStyle body,
      TextStyle title) {
    this(
        panelR,
        panelG,
        panelB,
        panelA,
        buttonR,
        buttonG,
        buttonB,
        buttonA,
        focusR,
        focusG,
        focusB,
        focusA,
        toggleOnR,
        toggleOnG,
        toggleOnB,
        toggleOnA,
        toggleOffR,
        toggleOffG,
        toggleOffB,
        toggleOffA,
        sliderTrackR,
        sliderTrackG,
        sliderTrackB,
        sliderTrackA,
        sliderFillR,
        sliderFillG,
        sliderFillB,
        sliderFillA,
        sliderThumbR,
        sliderThumbG,
        sliderThumbB,
        sliderThumbA,
        scrollTrackR,
        scrollTrackG,
        scrollTrackB,
        scrollTrackA,
        progressTrackR,
        progressTrackG,
        progressTrackB,
        progressTrackA,
        progressFillR,
        progressFillG,
        progressFillB,
        progressFillA,
        checkboxBoxR,
        checkboxBoxG,
        checkboxBoxB,
        checkboxBoxA,
        checkboxMarkR,
        checkboxMarkG,
        checkboxMarkB,
        checkboxMarkA,
        0.08f,
        0.08f,
        0.1f,
        1f,
        0.95f,
        0.95f,
        0.98f,
        1f,
        0.55f,
        0.55f,
        0.6f,
        1f,
        body,
        title,
        null,
        0f,
        0f,
        0f,
        0f);
  }

  /**
   * Full color and typography roles with optional Panel nine-slice skin. Border units are texels.
   * Null or blank {@code panelNinePath} keeps procedural Panel chrome. Field roles use defaults.
   */
  public Theme(
      float panelR,
      float panelG,
      float panelB,
      float panelA,
      float buttonR,
      float buttonG,
      float buttonB,
      float buttonA,
      float focusR,
      float focusG,
      float focusB,
      float focusA,
      float toggleOnR,
      float toggleOnG,
      float toggleOnB,
      float toggleOnA,
      float toggleOffR,
      float toggleOffG,
      float toggleOffB,
      float toggleOffA,
      float sliderTrackR,
      float sliderTrackG,
      float sliderTrackB,
      float sliderTrackA,
      float sliderFillR,
      float sliderFillG,
      float sliderFillB,
      float sliderFillA,
      float sliderThumbR,
      float sliderThumbG,
      float sliderThumbB,
      float sliderThumbA,
      float scrollTrackR,
      float scrollTrackG,
      float scrollTrackB,
      float scrollTrackA,
      float progressTrackR,
      float progressTrackG,
      float progressTrackB,
      float progressTrackA,
      float progressFillR,
      float progressFillG,
      float progressFillB,
      float progressFillA,
      float checkboxBoxR,
      float checkboxBoxG,
      float checkboxBoxB,
      float checkboxBoxA,
      float checkboxMarkR,
      float checkboxMarkG,
      float checkboxMarkB,
      float checkboxMarkA,
      TextStyle body,
      TextStyle title,
      String panelNinePath,
      float panelNineLeft,
      float panelNineRight,
      float panelNineTop,
      float panelNineBottom) {
    this(
        panelR,
        panelG,
        panelB,
        panelA,
        buttonR,
        buttonG,
        buttonB,
        buttonA,
        focusR,
        focusG,
        focusB,
        focusA,
        toggleOnR,
        toggleOnG,
        toggleOnB,
        toggleOnA,
        toggleOffR,
        toggleOffG,
        toggleOffB,
        toggleOffA,
        sliderTrackR,
        sliderTrackG,
        sliderTrackB,
        sliderTrackA,
        sliderFillR,
        sliderFillG,
        sliderFillB,
        sliderFillA,
        sliderThumbR,
        sliderThumbG,
        sliderThumbB,
        sliderThumbA,
        scrollTrackR,
        scrollTrackG,
        scrollTrackB,
        scrollTrackA,
        progressTrackR,
        progressTrackG,
        progressTrackB,
        progressTrackA,
        progressFillR,
        progressFillG,
        progressFillB,
        progressFillA,
        checkboxBoxR,
        checkboxBoxG,
        checkboxBoxB,
        checkboxBoxA,
        checkboxMarkR,
        checkboxMarkG,
        checkboxMarkB,
        checkboxMarkA,
        0.08f,
        0.08f,
        0.1f,
        1f,
        0.95f,
        0.95f,
        0.98f,
        1f,
        0.55f,
        0.55f,
        0.6f,
        1f,
        body,
        title,
        panelNinePath,
        panelNineLeft,
        panelNineRight,
        panelNineTop,
        panelNineBottom);
  }

  /**
   * Full color and typography roles including TextField field* chrome and optional Panel nine-slice
   * skin. Border units are texels. Null or blank {@code panelNinePath} keeps procedural Panel chrome.
   */
  public Theme(
      float panelR,
      float panelG,
      float panelB,
      float panelA,
      float buttonR,
      float buttonG,
      float buttonB,
      float buttonA,
      float focusR,
      float focusG,
      float focusB,
      float focusA,
      float toggleOnR,
      float toggleOnG,
      float toggleOnB,
      float toggleOnA,
      float toggleOffR,
      float toggleOffG,
      float toggleOffB,
      float toggleOffA,
      float sliderTrackR,
      float sliderTrackG,
      float sliderTrackB,
      float sliderTrackA,
      float sliderFillR,
      float sliderFillG,
      float sliderFillB,
      float sliderFillA,
      float sliderThumbR,
      float sliderThumbG,
      float sliderThumbB,
      float sliderThumbA,
      float scrollTrackR,
      float scrollTrackG,
      float scrollTrackB,
      float scrollTrackA,
      float progressTrackR,
      float progressTrackG,
      float progressTrackB,
      float progressTrackA,
      float progressFillR,
      float progressFillG,
      float progressFillB,
      float progressFillA,
      float checkboxBoxR,
      float checkboxBoxG,
      float checkboxBoxB,
      float checkboxBoxA,
      float checkboxMarkR,
      float checkboxMarkG,
      float checkboxMarkB,
      float checkboxMarkA,
      float fieldFillR,
      float fieldFillG,
      float fieldFillB,
      float fieldFillA,
      float fieldCaretR,
      float fieldCaretG,
      float fieldCaretB,
      float fieldCaretA,
      float fieldPlaceholderR,
      float fieldPlaceholderG,
      float fieldPlaceholderB,
      float fieldPlaceholderA,
      TextStyle body,
      TextStyle title,
      String panelNinePath,
      float panelNineLeft,
      float panelNineRight,
      float panelNineTop,
      float panelNineBottom) {
    this(
        panelR,
        panelG,
        panelB,
        panelA,
        buttonR,
        buttonG,
        buttonB,
        buttonA,
        focusR,
        focusG,
        focusB,
        focusA,
        toggleOnR,
        toggleOnG,
        toggleOnB,
        toggleOnA,
        toggleOffR,
        toggleOffG,
        toggleOffB,
        toggleOffA,
        sliderTrackR,
        sliderTrackG,
        sliderTrackB,
        sliderTrackA,
        sliderFillR,
        sliderFillG,
        sliderFillB,
        sliderFillA,
        sliderThumbR,
        sliderThumbG,
        sliderThumbB,
        sliderThumbA,
        scrollTrackR,
        scrollTrackG,
        scrollTrackB,
        scrollTrackA,
        progressTrackR,
        progressTrackG,
        progressTrackB,
        progressTrackA,
        progressFillR,
        progressFillG,
        progressFillB,
        progressFillA,
        checkboxBoxR,
        checkboxBoxG,
        checkboxBoxB,
        checkboxBoxA,
        checkboxMarkR,
        checkboxMarkG,
        checkboxMarkB,
        checkboxMarkA,
        fieldFillR,
        fieldFillG,
        fieldFillB,
        fieldFillA,
        fieldCaretR,
        fieldCaretG,
        fieldCaretB,
        fieldCaretA,
        fieldPlaceholderR,
        fieldPlaceholderG,
        fieldPlaceholderB,
        fieldPlaceholderA,
        body,
        title,
        panelNinePath,
        panelNineLeft,
        panelNineRight,
        panelNineTop,
        panelNineBottom,
        0.32f,
        0.55f,
        0.95f,
        1f,
        0.18f,
        0.35f,
        0.75f,
        1f);
  }

  /**
   * Full color, typography, Panel nine-slice, TextField, hover, and pressed roles. Existing
   * constructors omit hover/pressed and keep the defaults.
   */
  public Theme(
      float panelR,
      float panelG,
      float panelB,
      float panelA,
      float buttonR,
      float buttonG,
      float buttonB,
      float buttonA,
      float focusR,
      float focusG,
      float focusB,
      float focusA,
      float toggleOnR,
      float toggleOnG,
      float toggleOnB,
      float toggleOnA,
      float toggleOffR,
      float toggleOffG,
      float toggleOffB,
      float toggleOffA,
      float sliderTrackR,
      float sliderTrackG,
      float sliderTrackB,
      float sliderTrackA,
      float sliderFillR,
      float sliderFillG,
      float sliderFillB,
      float sliderFillA,
      float sliderThumbR,
      float sliderThumbG,
      float sliderThumbB,
      float sliderThumbA,
      float scrollTrackR,
      float scrollTrackG,
      float scrollTrackB,
      float scrollTrackA,
      float progressTrackR,
      float progressTrackG,
      float progressTrackB,
      float progressTrackA,
      float progressFillR,
      float progressFillG,
      float progressFillB,
      float progressFillA,
      float checkboxBoxR,
      float checkboxBoxG,
      float checkboxBoxB,
      float checkboxBoxA,
      float checkboxMarkR,
      float checkboxMarkG,
      float checkboxMarkB,
      float checkboxMarkA,
      float fieldFillR,
      float fieldFillG,
      float fieldFillB,
      float fieldFillA,
      float fieldCaretR,
      float fieldCaretG,
      float fieldCaretB,
      float fieldCaretA,
      float fieldPlaceholderR,
      float fieldPlaceholderG,
      float fieldPlaceholderB,
      float fieldPlaceholderA,
      TextStyle body,
      TextStyle title,
      String panelNinePath,
      float panelNineLeft,
      float panelNineRight,
      float panelNineTop,
      float panelNineBottom,
      float hoverR,
      float hoverG,
      float hoverB,
      float hoverA,
      float pressedR,
      float pressedG,
      float pressedB,
      float pressedA) {
    this(
        panelR,
        panelG,
        panelB,
        panelA,
        buttonR,
        buttonG,
        buttonB,
        buttonA,
        focusR,
        focusG,
        focusB,
        focusA,
        toggleOnR,
        toggleOnG,
        toggleOnB,
        toggleOnA,
        toggleOffR,
        toggleOffG,
        toggleOffB,
        toggleOffA,
        sliderTrackR,
        sliderTrackG,
        sliderTrackB,
        sliderTrackA,
        sliderFillR,
        sliderFillG,
        sliderFillB,
        sliderFillA,
        sliderThumbR,
        sliderThumbG,
        sliderThumbB,
        sliderThumbA,
        scrollTrackR,
        scrollTrackG,
        scrollTrackB,
        scrollTrackA,
        progressTrackR,
        progressTrackG,
        progressTrackB,
        progressTrackA,
        progressFillR,
        progressFillG,
        progressFillB,
        progressFillA,
        checkboxBoxR,
        checkboxBoxG,
        checkboxBoxB,
        checkboxBoxA,
        checkboxMarkR,
        checkboxMarkG,
        checkboxMarkB,
        checkboxMarkA,
        fieldFillR,
        fieldFillG,
        fieldFillB,
        fieldFillA,
        fieldCaretR,
        fieldCaretG,
        fieldCaretB,
        fieldCaretA,
        fieldPlaceholderR,
        fieldPlaceholderG,
        fieldPlaceholderB,
        fieldPlaceholderA,
        body,
        title,
        panelNinePath,
        panelNineLeft,
        panelNineRight,
        panelNineTop,
        panelNineBottom,
        hoverR,
        hoverG,
        hoverB,
        hoverA,
        pressedR,
        pressedG,
        pressedB,
        pressedA,
        0.18f,
        0.62f,
        0.48f,
        1f,
        Collections.<String, ButtonVariation>emptyMap(),
        Collections.<String, RadioVariation>emptyMap(),
        Collections.<String, LabelVariation>emptyMap());
  }

  private Theme(
      float panelR,
      float panelG,
      float panelB,
      float panelA,
      float buttonR,
      float buttonG,
      float buttonB,
      float buttonA,
      float focusR,
      float focusG,
      float focusB,
      float focusA,
      float toggleOnR,
      float toggleOnG,
      float toggleOnB,
      float toggleOnA,
      float toggleOffR,
      float toggleOffG,
      float toggleOffB,
      float toggleOffA,
      float sliderTrackR,
      float sliderTrackG,
      float sliderTrackB,
      float sliderTrackA,
      float sliderFillR,
      float sliderFillG,
      float sliderFillB,
      float sliderFillA,
      float sliderThumbR,
      float sliderThumbG,
      float sliderThumbB,
      float sliderThumbA,
      float scrollTrackR,
      float scrollTrackG,
      float scrollTrackB,
      float scrollTrackA,
      float progressTrackR,
      float progressTrackG,
      float progressTrackB,
      float progressTrackA,
      float progressFillR,
      float progressFillG,
      float progressFillB,
      float progressFillA,
      float checkboxBoxR,
      float checkboxBoxG,
      float checkboxBoxB,
      float checkboxBoxA,
      float checkboxMarkR,
      float checkboxMarkG,
      float checkboxMarkB,
      float checkboxMarkA,
      float fieldFillR,
      float fieldFillG,
      float fieldFillB,
      float fieldFillA,
      float fieldCaretR,
      float fieldCaretG,
      float fieldCaretB,
      float fieldCaretA,
      float fieldPlaceholderR,
      float fieldPlaceholderG,
      float fieldPlaceholderB,
      float fieldPlaceholderA,
      TextStyle body,
      TextStyle title,
      String panelNinePath,
      float panelNineLeft,
      float panelNineRight,
      float panelNineTop,
      float panelNineBottom,
      float hoverR,
      float hoverG,
      float hoverB,
      float hoverA,
      float pressedR,
      float pressedG,
      float pressedB,
      float pressedA,
      float selectedR,
      float selectedG,
      float selectedB,
      float selectedA,
      Map<String, ButtonVariation> buttonVariations,
      Map<String, RadioVariation> radioVariations,
      Map<String, LabelVariation> labelVariations) {
    this.panelR = panelR;
    this.panelG = panelG;
    this.panelB = panelB;
    this.panelA = panelA;
    this.buttonR = buttonR;
    this.buttonG = buttonG;
    this.buttonB = buttonB;
    this.buttonA = buttonA;
    this.focusR = focusR;
    this.focusG = focusG;
    this.focusB = focusB;
    this.focusA = focusA;
    this.toggleOnR = toggleOnR;
    this.toggleOnG = toggleOnG;
    this.toggleOnB = toggleOnB;
    this.toggleOnA = toggleOnA;
    this.toggleOffR = toggleOffR;
    this.toggleOffG = toggleOffG;
    this.toggleOffB = toggleOffB;
    this.toggleOffA = toggleOffA;
    this.sliderTrackR = sliderTrackR;
    this.sliderTrackG = sliderTrackG;
    this.sliderTrackB = sliderTrackB;
    this.sliderTrackA = sliderTrackA;
    this.sliderFillR = sliderFillR;
    this.sliderFillG = sliderFillG;
    this.sliderFillB = sliderFillB;
    this.sliderFillA = sliderFillA;
    this.sliderThumbR = sliderThumbR;
    this.sliderThumbG = sliderThumbG;
    this.sliderThumbB = sliderThumbB;
    this.sliderThumbA = sliderThumbA;
    this.scrollTrackR = scrollTrackR;
    this.scrollTrackG = scrollTrackG;
    this.scrollTrackB = scrollTrackB;
    this.scrollTrackA = scrollTrackA;
    this.progressTrackR = progressTrackR;
    this.progressTrackG = progressTrackG;
    this.progressTrackB = progressTrackB;
    this.progressTrackA = progressTrackA;
    this.progressFillR = progressFillR;
    this.progressFillG = progressFillG;
    this.progressFillB = progressFillB;
    this.progressFillA = progressFillA;
    this.checkboxBoxR = checkboxBoxR;
    this.checkboxBoxG = checkboxBoxG;
    this.checkboxBoxB = checkboxBoxB;
    this.checkboxBoxA = checkboxBoxA;
    this.checkboxMarkR = checkboxMarkR;
    this.checkboxMarkG = checkboxMarkG;
    this.checkboxMarkB = checkboxMarkB;
    this.checkboxMarkA = checkboxMarkA;
    this.fieldFillR = fieldFillR;
    this.fieldFillG = fieldFillG;
    this.fieldFillB = fieldFillB;
    this.fieldFillA = fieldFillA;
    this.fieldCaretR = fieldCaretR;
    this.fieldCaretG = fieldCaretG;
    this.fieldCaretB = fieldCaretB;
    this.fieldCaretA = fieldCaretA;
    this.fieldPlaceholderR = fieldPlaceholderR;
    this.fieldPlaceholderG = fieldPlaceholderG;
    this.fieldPlaceholderB = fieldPlaceholderB;
    this.fieldPlaceholderA = fieldPlaceholderA;
    this.body = body == null ? TextStyle.body() : body;
    this.title = title == null ? TextStyle.title() : title;
    this.panelNinePath =
        panelNinePath == null || panelNinePath.isEmpty() ? null : panelNinePath;
    this.panelNineLeft = panelNineLeft;
    this.panelNineRight = panelNineRight;
    this.panelNineTop = panelNineTop;
    this.panelNineBottom = panelNineBottom;
    this.hoverR = hoverR;
    this.hoverG = hoverG;
    this.hoverB = hoverB;
    this.hoverA = hoverA;
    this.pressedR = pressedR;
    this.pressedG = pressedG;
    this.pressedB = pressedB;
    this.pressedA = pressedA;
    this.selectedR = selectedR;
    this.selectedG = selectedG;
    this.selectedB = selectedB;
    this.selectedA = selectedA;
    this.buttonVariations =
        buttonVariations == null || buttonVariations.isEmpty()
            ? Collections.<String, ButtonVariation>emptyMap()
            : Collections.unmodifiableMap(
                new LinkedHashMap<String, ButtonVariation>(buttonVariations));
    this.radioVariations =
        radioVariations == null || radioVariations.isEmpty()
            ? Collections.<String, RadioVariation>emptyMap()
            : Collections.unmodifiableMap(
                new LinkedHashMap<String, RadioVariation>(radioVariations));
    this.labelVariations =
        labelVariations == null || labelVariations.isEmpty()
            ? Collections.<String, LabelVariation>emptyMap()
            : Collections.unmodifiableMap(
                new LinkedHashMap<String, LabelVariation>(labelVariations));
  }

  /** True when Panel draw should use nine-slice instead of procedural chrome. */
  public boolean hasPanelNine() {
    return panelNinePath != null && !panelNinePath.isEmpty();
  }

  /** Authored Button variation, or {@code null} when {@code name} is unset or unknown. */
  public ButtonVariation buttonVariation(String name) {
    if (name == null || name.isEmpty()) {
      return null;
    }
    return buttonVariations.get(name);
  }

  void requireButtonVariation(String name) {
    if (name == null || name.isEmpty()) {
      return;
    }
    if (!buttonVariations.containsKey(name)) {
      throw new EngineException("unknown Button variation: " + name);
    }
  }

  /** Authored Radio variation, or {@code null} when {@code name} is unset or unknown. */
  public RadioVariation radioVariation(String name) {
    if (name == null || name.isEmpty()) {
      return null;
    }
    return radioVariations.get(name);
  }

  void requireRadioVariation(String name) {
    if (name == null || name.isEmpty()) {
      return;
    }
    if (!radioVariations.containsKey(name)) {
      throw new EngineException("unknown Radio variation: " + name);
    }
  }

  /** Authored Label variation, or {@code null} when {@code name} is unset or unknown. */
  public LabelVariation labelVariation(String name) {
    if (name == null || name.isEmpty()) {
      return null;
    }
    return labelVariations.get(name);
  }

  void requireLabelVariation(String name) {
    if (name == null || name.isEmpty()) {
      return;
    }
    if (!labelVariations.containsKey(name)) {
      throw new EngineException("unknown Label variation: " + name);
    }
  }

  TextStyle styleFor(TextStyle.Role role) {
    return role == TextStyle.Role.TITLE ? title : body;
  }
}
