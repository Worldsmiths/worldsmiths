package io.github.worldsmiths.core.ui;

/**
 * Vertical single-select list. {@link #followFocus()} defaults to true so a focused item below the
 * fold scrolls into the list viewport.
 */
public interface List extends UiNode {

  /** Adds a literal item. Item ids join the session-wide unique id set. */
  List item(String itemId, String label);

  /**
   * Adds a key-bound item. Widget {@code itemId} is distinct from the localization {@code key}.
   * {@link UiKit#refreshLocalized} re-resolves the label in place.
   */
  List itemKey(String itemId, String key);

  /** Selects {@code id}. Unknown ids leave the prior selection. */
  List selected(String id);

  /** Id of the selected item, or {@code null} before any selection. */
  String selectedId();

  /** When true (default), focusing an off-viewport item adjusts the list offset. */
  boolean followFocus();

  List followFocus(boolean enabled);

  /**
   * Fixed viewport height in logical px. When unset ({@code <= 0}), layout uses the content height.
   */
  float viewportHeight();

  List viewportHeight(float height);
}
