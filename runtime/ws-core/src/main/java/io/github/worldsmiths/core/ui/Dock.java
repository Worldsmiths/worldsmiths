package io.github.worldsmiths.core.ui;

/**
 * Root placement against the content area edge. Undocked roots keep top-pack.
 *
 * <p>Prismatrix bottom chrome may keep the inset double-layout hack until a later migration onto
 * {@link UiKit#dock(UiNode, Dock)}.
 */
public enum Dock {
  TOP,
  BOTTOM
}
