package io.github.worldsmiths.core.ui;

/**
 * Color swatch leaf.
 *
 * @deprecated Demoted from stock {@link UiKit} factories in ticket 11 T2; not a first-class menu
 *     API. Prefer {@link Panel} / Draw2D for chrome. Types remain for transitional compile only.
 */
@Deprecated
public interface Swatch {

  String id();

  Swatch color(float r, float g, float b, float a);

  UiBounds bounds();
}
