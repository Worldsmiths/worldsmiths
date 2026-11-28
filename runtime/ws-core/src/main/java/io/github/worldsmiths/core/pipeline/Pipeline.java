package io.github.worldsmiths.core.pipeline;

import io.github.worldsmiths.core.WorldsmithsGame;

/**
 * Bag-owned ordered frame driver: world → optional stock post → overlays/hooks. Authors configure
 * stock tint and register stage hooks; backends call {@link #runFrame} / {@link #onResize}.
 */
public interface Pipeline {

    /**
     * Enables or replaces the stock fullscreen tint (RGBA grade). Fail-closed: throws {@link
     * io.github.worldsmiths.core.EngineException} when the adapter cannot build the effect; enable
     * does not stick.
     */
    void setStockTint(float r, float g, float b, float a);

    /** Registers a hook for {@code stage}. Multiple hooks at the same stage append in registration order. */
    void addHook(PipelineStage stage, PipelineHook hook);

    /**
     * Backend-owned: invoked during the world pass after {@link WorldsmithsGame#render()}, typically
     * retained-scene draw. Authors do not call this.
     */
    void setWorldPassExtra(Runnable extra);

    /**
     * One displayed frame: update, world pass, optional post, overlay/hook stage. Called by
     * platform listeners (not typically by game code).
     */
    void runFrame(WorldsmithsGame game, float delta);

    /** Back-buffer size change — recreate opaque offscreen targets (Fake records without GPU). */
    void onResize(int width, int height);
}
