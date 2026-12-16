package io.github.worldsmiths.core.ui;

/**
 * Reserve-space placement for a root against the content-area edge. Undocked roots keep top-pack in
 * the remaining flow rectangle.
 *
 * <p>{@link #TOP} and {@link #BOTTOM} consume vertical band height; {@link #LEFT} and {@link #RIGHT}
 * consume horizontal band width. Reserve order is TOP, then BOTTOM, then LEFT, then RIGHT; corner
 * cells belong to the vertical dock bands. Flow roots pack only in the rectangle left after all
 * reserved bands.
 *
 * <p>This replaces the earlier overlay-style dock for TOP/BOTTOM: docked chrome now shrinks the
 * flow area instead of painting on top of it. Re-layout call sites that assumed overlay behaviour.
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
