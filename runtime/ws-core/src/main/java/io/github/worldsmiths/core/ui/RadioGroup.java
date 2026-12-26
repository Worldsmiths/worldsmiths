package io.github.worldsmiths.core.ui;

/**
 * Exclusive set of {@link Radio} options. Default packing is vertical, wrap false. After the first
 * selection, at least one option remains selected.
 */
public interface RadioGroup extends UiNode {

  /** Packing axis. Default is {@link #VERTICAL}. */
  enum Orientation {
    VERTICAL,
    HORIZONTAL
  }

  /** Adds a radio option; only {@link Radio} children are accepted. */
  RadioGroup add(Radio radio);

  /**
   * Sets packing orientation. Default {@link Orientation#VERTICAL}. {@code null} restores the
   * default.
   */
  RadioGroup orientation(Orientation orientation);

  /** Current packing orientation. */
  Orientation orientation();

  /**
   * When {@code true} and orientation is {@link Orientation#HORIZONTAL}, radios wrap onto the next
   * row. Default {@code false}. Wrap on vertical fails closed at {@code layout()}.
   */
  RadioGroup wrap(boolean wrap);

  /** Whether wrap is requested. */
  boolean wrap();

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
