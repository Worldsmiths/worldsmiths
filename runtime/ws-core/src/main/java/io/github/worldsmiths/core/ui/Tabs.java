package io.github.worldsmiths.core.ui;

/**
 * Tab bar plus one visible page. Inactive pages are {@link UiNode#visible(boolean) hidden}.
 * Switching tabs does not {@link UiKit#clear()} the screen.
 */
public interface Tabs extends UiNode {

  /** Adds a literal tab. Tab ids join the session-wide unique id set. */
  Tabs tab(String tabId, String label);

  /**
   * Adds a key-bound tab. Widget {@code tabId} is distinct from the localization {@code key}.
   * {@link UiKit#refreshLocalized} re-resolves the label in place.
   */
  Tabs tabKey(String tabId, String key);

  /**
   * Hosts {@code page} on {@code tabId}. The page must belong to this session. Inactive pages are
   * {@code visible(false)}.
   */
  Tabs page(String tabId, UiNode page);

  /** Selects {@code tabId} without rebuilding the screen. Unknown ids leave the prior selection. */
  Tabs selected(String tabId);

  /** Id of the selected tab, or {@code null} before any tab is added. */
  String selectedId();
}
