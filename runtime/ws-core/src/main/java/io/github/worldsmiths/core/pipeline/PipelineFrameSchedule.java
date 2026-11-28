package io.github.worldsmiths.core.pipeline;

import io.github.worldsmiths.core.WorldsmithsGame;
import java.util.List;

/**
 * Shared frame order for Fake and GDX pipeline adapters: update → world (author + retained extra) →
 * optional post → overlay ({@link WorldsmithsGame#renderOverlay()} + AFTER_POST hooks).
 */
public final class PipelineFrameSchedule {
    private PipelineFrameSchedule() {}

    /**
     * Drives one frame. {@code onPassWorld} / {@code onPost} / {@code onPassOverlay} are optional
     * recording or GPU hooks around the fixed author callbacks.
     */
    public static void run(
            WorldsmithsGame game,
            float delta,
            Runnable worldPassExtra,
            boolean stockTintEnabled,
            Runnable onPassWorld,
            Runnable onPost,
            Runnable onPassOverlay,
            List<PipelineHook> afterPostHooks) {
        if (game == null) {
            throw new IllegalArgumentException("game must be non-null");
        }
        game.update(delta);
        if (onPassWorld != null) {
            onPassWorld.run();
        }
        game.render();
        if (worldPassExtra != null) {
            worldPassExtra.run();
        }
        if (stockTintEnabled && onPost != null) {
            onPost.run();
        }
        if (onPassOverlay != null) {
            onPassOverlay.run();
        }
        game.renderOverlay();
        if (afterPostHooks != null && !afterPostHooks.isEmpty()) {
            PipelineContext context = new FrameContext(delta);
            for (int i = 0; i < afterPostHooks.size(); i++) {
                afterPostHooks.get(i).invoke(context);
            }
        }
    }

    private static final class FrameContext implements PipelineContext {
        private final float delta;

        FrameContext(float delta) {
            this.delta = delta;
        }

        @Override
        public float delta() {
            return delta;
        }
    }
}
