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

  /**
   * Published accessible name. When no override is set, this is the derived default from visible
   * text. Names exist for tests and a later host bridge.
   */
  String accessibleName();

  /**
   * Literal accessible-name override. Empty or {@code null} uses the derived default from visible
   * text. Detaches any previous {@link #accessibleNameKey(String)}.
   */
  UiNode accessibleName(String name);

  /**
   * Key-bound accessible name. Widget id stays distinct from the localization key. {@link
   * UiKit#refreshLocalized} re-resolves the name in place.
   */
  UiNode accessibleNameKey(String key);
}
