package io.github.worldsmiths.core.ui;

/** Container leaf for HUD regions. */
public interface Panel extends UiNode {

  Label label(String labelId, String text);

  /**
   * Key-bound chrome label. Widget {@code labelId} is distinct from the localization {@code key}.
   * {@link UiKit#refreshLocalized(Localization)} updates the text in place.
   */
  Label labelKey(String labelId, String key);
}
