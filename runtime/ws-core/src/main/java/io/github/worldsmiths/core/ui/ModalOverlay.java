package io.github.worldsmiths.core.ui;

/** Modal overlay with dismiss control; captures hit while visible. */
public interface ModalOverlay extends UiNode {

  Button dismiss(String dismissId, String label);

  /**
   * Key-bound dismiss. Widget {@code dismissId} is distinct from the localization {@code key}.
   * {@link UiKit#refreshLocalized(Localization)} updates the label in place.
   */
  Button dismissKey(String dismissId, String key);
}
