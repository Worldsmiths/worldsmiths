package io.github.worldsmiths.core.gdx;

import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.FakeGraphics;
import io.github.worldsmiths.core.WorldsmithsGame;
import io.github.worldsmiths.core.viewport.Viewport;

/**
 * Shared backend resize fan-out: viewport policy → Fake graphics size → pipeline render targets →
 * {@link WorldsmithsGame#resize}. Platform listeners call this instead of bare {@code
 * pipeline().onResize}. Not part of the author-facing API.
 */
public final class GdxViewportResize {
    private GdxViewportResize() {}

    /**
     * Applies a logical window resize. Non-positive width or height is ignored (no fan-out). On
     * success: {@link Viewport#onWindowResize} → {@link FakeGraphics#setSize} when graphics is Fake
     * → {@code pipeline().onResize(renderW, renderH)} → {@link WorldsmithsGame#resize}(logical).
     */
    public static void resize(
            EngineServices services, WorldsmithsGame game, int logicalWidth, int logicalHeight) {
        if (services == null || game == null) {
            throw new IllegalArgumentException("services and game must be non-null");
        }
        if (logicalWidth <= 0 || logicalHeight <= 0) {
            return;
        }
        Viewport viewport = services.viewport();
        viewport.onWindowResize(logicalWidth, logicalHeight);
        if (services.graphics() instanceof FakeGraphics) {
            ((FakeGraphics) services.graphics()).setSize(logicalWidth, logicalHeight);
        }
        services.pipeline().onResize(viewport.renderWidth(), viewport.renderHeight());
        game.resize(logicalWidth, logicalHeight);
    }
}
