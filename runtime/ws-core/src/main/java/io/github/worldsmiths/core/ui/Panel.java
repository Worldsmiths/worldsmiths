package io.github.worldsmiths.core.ui;

/** Container leaf for HUD regions. */
public interface Panel extends UiNode {

  Label label(String labelId, String text);
}
