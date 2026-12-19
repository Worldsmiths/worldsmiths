package io.github.worldsmiths.core.ui;

import io.github.worldsmiths.core.Actions;
import io.github.worldsmiths.core.Input;

/** Package seam so pointer polling reaches the session without branching on Fake vs Default. */
abstract class SessionUiKit implements UiKit {
  UiSession session;

  @Override
  public UiHit update(Input input, Actions actions) {
    return session.update(input, actions);
  }
}
