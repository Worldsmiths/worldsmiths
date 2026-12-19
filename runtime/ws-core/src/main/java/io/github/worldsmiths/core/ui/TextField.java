package io.github.worldsmiths.core.ui;

/** Focusable single-line text leaf. */
public interface TextField extends Focusable, Labellable {

  String text();

  TextField text(String text);

  int caret();

  TextField caret(int index);

  /** Selection origin. Equals {@link #caret()} when nothing is selected. */
  int selectionAnchor();

  TextField selectionAnchor(int index);

  String placeholder();

  TextField placeholder(String placeholder);

  TextField enabled(boolean enabled);

  /**
   * Pointer release on {@code label} focuses this field and does not change text from that release
   * alone. The label stays out of the focus ring. {@link UiKit#clear()} drops the link.
   */
  @Override
  TextField labelledBy(Label label);
}
