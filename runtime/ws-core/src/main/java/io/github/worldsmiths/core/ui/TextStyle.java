package io.github.worldsmiths.core.ui;

/** Named text role within a {@link Theme}. Absolute logical px sizes — not face-relative. */
public final class TextStyle {

  /** Leaf typography role; default on factories is {@link #BODY}. */
  public enum Role {
    BODY,
    TITLE
  }

  public final float size;

  public TextStyle(float size) {
    this.size = size;
  }

  public static TextStyle body() {
    return new TextStyle(14f);
  }

  public static TextStyle title() {
    return new TextStyle(22f);
  }
}
