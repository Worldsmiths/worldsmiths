package io.github.worldsmiths.core.gdx;

import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.FakeGraphics;
import io.github.worldsmiths.core.SceneSeatFeed;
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
     * Applies a <strong>window</strong> resize (platform logical-pixel width/height). Non-positive
     * width or height is ignored (no fan-out). On success: {@link Viewport#onWindowResize} → {@link
     * FakeGraphics#setSize} when graphics is Fake → {@code pipeline().onResize(renderW, renderH)}
     * with policy <em>render</em> size → engine-owned bag {@code worldCamera()} logical viewport
     * + {@code update()} → {@link WorldsmithsGame#resize}(windowW, windowH). Author-created
     * cameras are not resized. Under EXTEND, world size is {@link Viewport#logicalWidth()}/{@link
     * Viewport#logicalHeight()} after the policy step — not these window ints.
     */
    public static void resize(
            EngineServices services, WorldsmithsGame game, int windowWidth, int windowHeight) {
        if (services == null || game == null) {
            throw new IllegalArgumentException("services and game must be non-null");
        }
        if (windowWidth <= 0 || windowHeight <= 0) {
            return;
        }
        Viewport viewport = services.viewport();
        viewport.onWindowResize(windowWidth, windowHeight);
        if (services.graphics() instanceof FakeGraphics) {
            ((FakeGraphics) services.graphics()).setSize(windowWidth, windowHeight);
        }
        services.pipeline().onResize(viewport.renderWidth(), viewport.renderHeight());
        SceneSeatFeed.applyLogicalViewport(services);
        game.resize(windowWidth, windowHeight);
    }
}
