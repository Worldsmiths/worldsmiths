package io.github.worldsmiths.core.gdx;

import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.Scene;
import io.github.worldsmiths.core.WorldsmithsGame;
import io.github.worldsmiths.core.pipeline.Pipeline;
import java.util.Collections;
import java.util.List;

/**
 * Shared backend wiring: bind retained-scene draw into {@link Pipeline#runFrame}'s world-pass extra.
 * Platform listeners call this instead of pasting identical anonymous {@link Runnable}s. Not part of
 * the author-facing API.
 */
public final class GdxPipelineFrames {
    private GdxPipelineFrames() {}

    /**
     * Drives one frame with retained-scene work bound into the world pass after {@link
     * WorldsmithsGame#render()}. {@code retainedDraw} may be {@code null} (no world-pass extra).
     */
    public static void runFrame(
            Pipeline pipeline,
            WorldsmithsGame game,
            float delta,
            EngineServices services,
            RetainedScenePass retainedDraw) {
        if (pipeline == null) {
            throw new IllegalArgumentException("pipeline must be non-null");
        }
        pipeline.runFrame(game, delta, worldPassExtra(services, retainedDraw));
    }

    /**
     * Builds the nullable world-pass {@link Runnable} that resolves {@code services.scenes().roots()}
     * in registry insert order and invokes {@code retainedDraw}. Returns {@code null} when {@code
     * retainedDraw} is null.
     */
    public static Runnable worldPassExtra(
            final EngineServices services, final RetainedScenePass retainedDraw) {
        if (retainedDraw == null) {
            return null;
        }
        return new Runnable() {
            @Override
            public void run() {
                List<Scene> roots =
                        services == null
                                ? Collections.<Scene>emptyList()
                                : services.scenes().roots();
                retainedDraw.draw(roots);
            }
        };
    }

    /**
     * Backend callback: draw all live retained roots in registry insert order (or no-op when the
     * renderer is absent / roots empty).
     */
    @FunctionalInterface
    public interface RetainedScenePass {
        void draw(List<Scene> roots);
    }
}
