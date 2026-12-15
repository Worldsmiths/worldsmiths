package io.github.worldsmiths.core.ui;

/** Tab ring for focusable leaves. */
public interface FocusScope {

  void add(Focusable focusable);

  void focusNext();

  void focusPrev();

  /**
   * Move focus toward the previous sibling in a parent {@link VBox} or {@link RadioGroup} child
   * order when applicable; otherwise walks the focus ring in reverse add-order.
   */
  void focusUp();

  /**
   * Move focus toward the next sibling in a parent {@link VBox} or {@link RadioGroup} child order
   * when applicable; otherwise walks the focus ring in add-order.
   */
  void focusDown();

  /**
   * When the focused leaf is an enabled {@link Slider}, steps value down by one step; otherwise
   * moves among {@link HBox} Focusable siblings when applicable; else no-op.
   */
  void focusLeft();

  /**
   * When the focused leaf is an enabled {@link Slider}, steps value up by one step; otherwise moves
   * among {@link HBox} Focusable siblings when applicable; else no-op.
   */
  void focusRight();

  /**
   * Enter / Space activate on the focused enabled control.
   *
   * @return hit identifying the focused id; {@code activated} is true only when the focused
   *     control was enabled and activation was recorded
   */
  UiHit activateFocused();

  String focusedId();
}
