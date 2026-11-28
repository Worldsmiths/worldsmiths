package io.github.worldsmiths.samples.postfx;

import io.github.worldsmiths.core.Draw2D;
import io.github.worldsmiths.core.DrawMode;
import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.Scene;
import io.github.worldsmiths.core.WorldsmithsGame;

/**
 * Stock-tint proof for ticket 05b: enables {@code pipeline().setStockTint}, draws clear world content
 * in {@link #render()}, and sharp UI/HUD in {@link #renderOverlay()}. Game sources stay free of
 * LibGDX types.
 */
public final class PostfxGame implements WorldsmithsGame {

    /** Stock tint RGBA grade (cool blue) — visible on world, not on overlay. */
    static final float TINT_R = 0.2f;
    static final float TINT_G = 0.4f;
    static final float TINT_B = 1.0f;
    static final float TINT_A = 0.35f;

    private EngineServices services;
    private boolean drewWorld;
    private boolean drewOverlay;

    @Override
    public void create(EngineServices services) {
        if (services == null) {
            throw new NullPointerException("services");
        }
        this.services = services;
        services.scenes().switchTo(new Scene("postfx"));
        services.graphics().setTitle("Postfx");
        services.pipeline().setStockTint(TINT_R, TINT_G, TINT_B, TINT_A);
    }

    @Override
    public void update(float delta) {
        // Static demo — tint + draws only.
    }

    @Override
    public void render() {
        if (services == null) {
            return;
        }
        float w = services.graphics().getWidth();
        float h = services.graphics().getHeight();
        if (w <= 0f) {
            w = 800f;
        }
        if (h <= 0f) {
            h = 600f;
        }
        Draw2D g = services.draw2d();
        g.setOrtho2D(0f, 0f, w, h);
        g.begin(DrawMode.FILLED);
        // Bright world panel — stock tint should visibly grade this.
        g.setColor(1f, 0.85f, 0.2f, 1f);
        g.rect(w * 0.2f, h * 0.25f, w * 0.6f, h * 0.5f);
        g.end();
        drewWorld = true;
    }

    @Override
    public void renderOverlay() {
        if (services == null) {
            return;
        }
        float w = services.graphics().getWidth();
        float h = services.graphics().getHeight();
        if (w <= 0f) {
            w = 800f;
        }
        if (h <= 0f) {
            h = 600f;
        }
        Draw2D g = services.draw2d();
        g.setOrtho2D(0f, 0f, w, h);
        g.begin(DrawMode.FILLED);
        // Sharp white HUD bar after post — must remain untinted.
        g.setColor(1f, 1f, 1f, 1f);
        g.rect(16f, h - 48f, 220f, 28f);
        g.end();
        drewOverlay = true;
    }

    @Override
    public void dispose() {
        if (services != null) {
            services.draw2d().dispose();
        }
    }

    /** Package-visible for headless tests. */
    boolean drewWorld() {
        return drewWorld;
    }

    /** Package-visible for headless tests. */
    boolean drewOverlay() {
        return drewOverlay;
    }
}
