package io.github.worldsmiths.core.ui;

/**
 * Root placement against the content area edge. Undocked roots keep top-pack.
 *
 * <p>Multi-root same-edge dock is last-wins: only the latest root docked to a given edge pins to
 * that edge; earlier same-edge docks fall back to undocked top-pack.
 *
 * <p>Prismatrix bottom chrome may keep the inset double-layout hack until a later migration onto
 * {@link UiKit#dock(UiNode, Dock)}.
 */
public enum Dock {
  TOP,
  BOTTOM,
  LEFT,
  RIGHT
}
