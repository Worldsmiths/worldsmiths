package io.github.worldsmiths.core.ui;

/** Tab ring for focusable leaves. */
public interface FocusScope {

  void add(Button button);

  void focusNext();

  void focusPrev();

  /**
   * Move focus one step toward earlier add-order (interim container order until VBox/HBox wire
   * sibling child order in a later task).
   */
  void focusUp();

  /**
   * Move focus one step toward later add-order (interim container order until VBox/HBox wire sibling
   * child order in a later task).
   */
  void focusDown();

  /**
   * Enter / Space activate on the focused enabled button.
   *
   * @return hit identifying the focused id; {@code activated} is true only when the focused button
   *     was enabled and activation was recorded
   */
  UiHit activateFocused();

  String focusedId();
}