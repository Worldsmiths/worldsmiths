package io.github.worldsmiths.core.ui;

/**
 * Control that can associate a pointer {@link Label} hit proxy via {@link #labelledBy(Label)}.
 * {@link UiKit#clear()} drops the link.
 */
public interface Labellable {

  /**
   * Pointer release on {@code label} targets this control. The label stays out of the focus ring.
   * {@code null} clears the link. A label that is not a leaf of this session fails closed.
   */
  Labellable labelledBy(Label label);
}
