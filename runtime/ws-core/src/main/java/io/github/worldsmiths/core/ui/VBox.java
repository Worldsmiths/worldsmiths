package io.github.worldsmiths.core.ui;

/** Vertical stack container; children laid out top-to-bottom in add order. */
public interface VBox {

  String id();

  VBox add(Button button);

  VBox add(Label label);

  UiBounds bounds();
}
