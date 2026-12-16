package io.github.worldsmiths.core.ui;

/** Package seam so pointer polling reaches the session without branching on Fake vs Default. */
abstract class SessionUiKit implements UiKit {
  UiSession session;
}
