package io.github.worldsmiths.core.ui;

/**
 * Exclusive set of {@link Radio} options. Packs children with VBox semantics. After the first
 * selection, at least one option remains selected.
 */
public interface RadioGroup extends UiNode {

  /** Adds a radio option; only {@link Radio} children are accepted. */
  RadioGroup add(Radio radio);

  /** Unparent {@code radio} and dispose that leaf. */
  RadioGroup remove(Radio radio);

  /** Id of the selected radio, or {@code null} before any selection. */
  String selectedId();

  /**
   * Selects the radio with {@code id}. After a selection exists, clearing (unknown id / empty) is
   * refused and the prior selection remains.
   */
  RadioGroup selected(String id);
}
