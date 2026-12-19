package io.github.worldsmiths.core.ui;

/**
 * Closed field plus items. Opening pushes a light overlay on the same stack as {@link
 * ModalOverlay}. Pick writes {@link #selectedId()}. Cancel or an outside click closes the popup.
 */
public interface Dropdown extends Focusable {

  /** Adds a literal item. Item ids join the session-wide unique id set. */
  Dropdown item(String itemId, String label);

  /**
   * Adds a key-bound item. Widget {@code itemId} is distinct from the localization {@code key}.
   * {@link UiKit#refreshLocalized} re-resolves the label in place.
   */
  Dropdown itemKey(String itemId, String key);

  /** Selects {@code id} without opening the popup. Unknown ids leave the prior selection. */
  Dropdown selected(String id);

  /** Id of the selected item, or {@code null} before any selection. */
  String selectedId();

  /** Label shown on the closed field, or empty when nothing is selected. */
  String selected();

  boolean open();

  /** Opens or closes the popup. Empty dropdowns may open an empty popup. */
  Dropdown open(boolean open);

  Dropdown enabled(boolean enabled);
}
