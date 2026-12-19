package io.github.worldsmiths.core.ui;

/** Tab ring for focusable leaves. */
public interface FocusScope {

  void add(Focusable focusable);

  void focusNext();

  void focusPrev();

  /**
   * Move focus toward the neighboring cell above in a parent {@link Grid}, or previous sibling in a
   * parent {@link VBox}/{@link RadioGroup}, when applicable; otherwise walks the focus ring in
   * reverse add-order.
   */
  void focusUp();

  /**
   * Move focus toward the neighboring cell below in a parent {@link Grid}, or next sibling in a
   * parent {@link VBox}/{@link RadioGroup}, when applicable; otherwise walks the focus ring in
   * add-order.
   */
  void focusDown();

  /**
   * When the focused leaf is an enabled {@link Slider}, steps value down by one step; when an
   * enabled {@link TextField}, moves the caret left; otherwise moves to the left neighbor cell in a
   * parent {@link Grid}, or among {@link HBox} Focusable siblings when applicable; else no-op.
   */
  void focusLeft();

  /**
   * When the focused leaf is an enabled {@link Slider}, steps value up by one step; when an enabled
   * {@link TextField}, moves the caret right; otherwise moves to the right neighbor cell in a parent
   * {@link Grid}, or among {@link HBox} Focusable siblings when applicable; else no-op.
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

  /**
   * Move focus to {@code id}. Unknown or hidden ids throw {@link
   * io.github.worldsmiths.core.EngineException} and leave the current focus unchanged.
   */
  void focus(String id);
}
