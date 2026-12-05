package io.github.worldsmiths.core.ui;

/** Horizontal row container; children laid out left-to-right in add order. */
public interface HBox {

  String id();

  HBox add(Button button);

  HBox add(Label label);

  UiBounds bounds();
}
