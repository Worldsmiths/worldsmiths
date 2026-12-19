package io.github.worldsmiths.core.ui;

/** Modal overlay with dismiss control; captures hit while visible. */
public interface ModalOverlay extends UiNode {

  /** Host {@code child} in the dialog body. */
  ModalOverlay add(UiNode child);

  Button dismiss(String dismissId, String label);

  /**
   * Key-bound dismiss. Widget {@code dismissId} is distinct from the localization {@code key}.
   * {@link UiKit#refreshLocalized(Localization)} updates the label in place.
   */
  Button dismissKey(String dismissId, String key);

  /**
   * When true (default), {@code ui_cancel} dismisses this dialog. Authors may opt out.
   */
  ModalOverlay dismissOnCancel(boolean dismissOnCancel);

  boolean dismissOnCancel();

  /** Unparent {@code child} and dispose that subtree. */
  ModalOverlay remove(UiNode child);
}
