package io.github.worldsmiths.core.ui;

/** Container leaf for HUD regions and nested cards. */
public interface Panel extends UiNode {

  /**
   * Nest {@code child} in this Panel. Nested Panels lay out as padded cards. A root undocked Panel
   * keeps the HUD band this slice.
   */
  Panel add(UiNode child);

  /** Unparent {@code child} and dispose that subtree. */
  Panel remove(UiNode child);

  Label label(String labelId, String text);

  /**
   * Key-bound chrome label. Widget {@code labelId} is distinct from the localization {@code key}.
   * {@link UiKit#refreshLocalized(Localization)} updates the text in place.
   */
  Label labelKey(String labelId, String key);

  /**
   * Uniform inset on all sides in logical px, multiplied by {@code uiScale} at layout. Default is
   * 0. Nested labels are placed inside the padded area. Negative or non-finite values fail closed
   * with {@code EngineException}.
   */
  Panel pad(float logicalPx);
}
