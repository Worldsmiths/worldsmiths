package io.github.worldsmiths.core.ui;

/** Leaf identity for toolkit recording. */
enum UiLeafType {
  BUTTON,
  LABEL,
  PANEL,
  VBOX,
  HBOX,
  SCROLL,
  MODAL,
  TOGGLE,
  SLIDER,
  PROGRESS,
  IMAGE,
  CHECKBOX,
  RADIO,
  RADIO_GROUP,
  SPACER,
  /** @deprecated jam tray; demoted from stock UiKit factories (T2). */
  @Deprecated
  TRAY_SLOT,
  /** @deprecated jam swatch; demoted from stock UiKit factories (T2). */
  @Deprecated
  SWATCH
}
