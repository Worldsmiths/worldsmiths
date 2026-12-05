package io.github.worldsmiths.core.ui;

/**
 * Ordered dynamic tray row (Puzzle / PvP).
 *
 * @deprecated Demoted from stock {@link UiKit} factories in ticket 11 T2; not a first-class menu
 *     API. Prefer {@link VBox}/{@link HBox}. Types remain for transitional compile only.
 */
@Deprecated
public interface TraySlot {

  String id();

  /** Number of slots in the row (0 or more). */
  TraySlot length(int count);

  int length();

  Button slot(int index, String slotId, String label);

  UiBounds bounds();
}
