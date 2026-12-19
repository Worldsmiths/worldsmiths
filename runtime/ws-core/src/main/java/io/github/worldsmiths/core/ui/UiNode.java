package io.github.worldsmiths.core.ui;

/** Retained widget in a UiKit session tree (leaf or container). */
public interface UiNode {

  String id();

  UiBounds bounds();

  /**
   * Hide or show this node. Hidden nodes skip layout, hit, draw, and focus. Default is visible.
   */
  UiNode visible(boolean visible);

  boolean visible();

  /**
   * Literal tooltip text. Detaches any previous {@link #tooltipKey(String)}. Focused controls show
   * this hint on every host; desktop and web also show it after 400 ms pointer rest.
   */
  UiNode tooltip(String text);

  /**
   * Key-bound tooltip. Widget id stays distinct from the localization key. {@link
   * UiKit#refreshLocalized} re-resolves the text in place.
   */
  UiNode tooltipKey(String key);
}
