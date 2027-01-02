package io.github.worldsmiths.core.ui;

import java.util.List;

/**
 * Handle from {@link UiKit#add(String)}. {@link #dispose()} unloads only the widgets this handle
 * attached. Idempotent, including after {@link UiKit#clear()} or replace-{@link UiKit#load(String)}.
 */
public final class UiInstance {
  interface Disposer {
    void dispose(UiInstance instance);
  }

  private final Disposer disposer;
  final List<UiSession.SessionRoot> roots;
  private boolean disposed;

  UiInstance(Disposer disposer, List<UiSession.SessionRoot> roots) {
    if (disposer == null) {
      throw new NullPointerException("disposer");
    }
    this.disposer = disposer;
    this.roots = roots;
  }

  /**
   * Drops only the widgets this handle attached. The rest of the live tree stays. A later call, or a
   * call after {@link UiKit#clear()} or replace-{@link UiKit#load(String)}, is a no-op.
   */
  public void dispose() {
    if (disposed) {
      return;
    }
    disposed = true;
    disposer.dispose(this);
  }
}
