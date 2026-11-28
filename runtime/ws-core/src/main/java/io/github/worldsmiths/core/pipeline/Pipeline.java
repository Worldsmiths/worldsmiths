package io.github.worldsmiths.core.pipeline;

import io.github.worldsmiths.core.WorldsmithsGame;

/**
 * Bag-owned ordered frame driver: world → optional stock post → overlays/hooks. Authors configure
 * stock tint and register stage hooks; backends call {@link #runFrame} / {@link #onResize}.
 */
public interface Pipeline {

    /**
     * Enables or replaces the stock fullscreen tint as an RGBA grade: world RGB is mixed toward
     * {@code (r,g,b)} by strength {@code a} (0 = unchanged, 1 = full tint color). Fail-closed:
     * throws {@link io.github.worldsmiths.core.EngineException} when the adapter cannot build the
     * effect; enable does not stick.
     */
    void setStockTint(float r, float g, float b, float a);

    /** Registers a hook for {@code stage}. Multiple hooks at the same stage append in registration order. */
    void addHook(PipelineStage stage, PipelineHook hook);

    /**
     * One displayed frame: update, world pass, optional post, overlay/hook stage. Called by
     * platform listeners (not typically by game code).
     *
     * @param worldPassExtra nullable retained-scene (or other) work after {@link
     *     WorldsmithsGame#render()} during the world pass; backends pass this per frame — there is
     *     no sticky author setter
     */
    void runFrame(WorldsmithsGame game, float delta, Runnable worldPassExtra);

    /**
     * Convenience for tests / callers with no retained extra — equivalent to {@code runFrame(game,
     * delta, null)}.
     */
    default void runFrame(WorldsmithsGame game, float delta) {
        runFrame(game, delta, null);
    }

    /**
     * Render-target size change — recreate opaque offscreen targets (Fake records without GPU).
     * Dimensions are the policy <em>render</em> size from {@code services.viewport()} (display-matched
     * or fixed render resolution), not necessarily the logical window size.
     */
    void onResize(int width, int height);
}
