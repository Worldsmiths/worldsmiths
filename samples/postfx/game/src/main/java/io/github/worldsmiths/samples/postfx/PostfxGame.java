package io.github.worldsmiths.samples.postfx;

import io.github.worldsmiths.core.Draw2D;
import io.github.worldsmiths.core.DrawMode;
import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.Input;
import io.github.worldsmiths.core.Key;
import io.github.worldsmiths.core.Node;
import io.github.worldsmiths.core.Scene;
import io.github.worldsmiths.core.Sprite;
import io.github.worldsmiths.core.Transform2D;
import io.github.worldsmiths.core.WorldsmithsGame;
import io.github.worldsmiths.core.particles.Emitter2D;
import io.github.worldsmiths.core.particles.Emitter2DConfig;
import io.github.worldsmiths.core.particles.ParticlePass;
import io.github.worldsmiths.core.viewport.ScaleMode;
import io.github.worldsmiths.core.viewport.Viewport;

/**
 * Stock-tint + viewport human-AT vehicle: cool-blue world panel, sharp overlay HUD, one retained
 * cyan marker at known logical cells under FIT, WORLD + OVERLAY 2D particle emitters at known
 * logical/display positions (05h), and keys to switch scale modes / fixed-res for letterbox /
 * crop / stretch / extend / upscale. Game sources stay free of LibGDX types.
 *
 * <p>Keys: {@code 1} FIT, {@code 2} FILL, {@code 3} STRETCH, {@code 4} EXTEND, {@code 5} FIT +
 * fixed render 960×540, {@code 0} raw 1:1 (clears fixed res + needs process restart if a mode was
 * set — prefer close/reopen for true raw), {@code T} toggle stock tint. Click: green HUD flash =
 * content hit, red = letterbox gutter miss.
 */
public final class PostfxGame implements WorldsmithsGame {

    /** Design / logical size used for FIT/FILL/STRETCH/EXTEND demos. */
    static final int DESIGN_W = 1280;
    static final int DESIGN_H = 720;

    /** Fixed world/post RT for upscale demo (key 5). */
    static final int FIXED_RENDER_W = 960;
    static final int FIXED_RENDER_H = 540;

    /**
     * Retained FIT marker in scene cells. Logical pixels = cell × {@link
     * io.github.worldsmiths.core.SceneWalk#CELL_SIZE} (640×352 inside the letterboxed world).
     */
    static final int MARKER_CELL_X = 20;
    static final int MARKER_CELL_Y = 11;

    static final String SPARK_TEXTURE = "textures/spark.png";

    /**
     * WORLD emitter in logical / content pixels (near the cyan retained marker under FIT).
     */
    static final float WORLD_SPARK_X = 560f;

    static final float WORLD_SPARK_Y = 400f;

    /**
     * OVERLAY emitter in display / window pixels (near the sharp HUD; may enter gutters under FIT).
     */
    static final float OVERLAY_SPARK_X = 280f;

    static final float OVERLAY_SPARK_FROM_TOP = 120f;

    /** Stock tint RGBA grade (cool blue) — visible on world, not on overlay. */
    static final float TINT_R = 0.2f;
    static final float TINT_G = 0.4f;
    static final float TINT_B = 1.0f;
    static final float TINT_A = 0.35f;

    private EngineServices services;
    private Emitter2D worldSparks;
    private Emitter2D overlaySparks;
    private boolean drewWorld;
    private boolean drewOverlay;
    private boolean tintOn = true;
    private String modeLabel = "FIT";
    private float pickFlashSeconds;
    private boolean lastPickHit;
    private boolean prev1;
    private boolean prev2;
    private boolean prev3;
    private boolean prev4;
    private boolean prev5;
    private boolean prevT;

    @Override
    public void create(EngineServices services) {
        if (services == null) {
            throw new NullPointerException("services");
        }
        this.services = services;
        Scene scene = new Scene("postfx");
        scene.add(
                new Node("retained-marker")
                        .add(new Transform2D(MARKER_CELL_X, MARKER_CELL_Y))
                        .add(retainedMarkerSprite()));
        services.scenes().switchTo(scene);
        services.pipeline().setStockTint(TINT_R, TINT_G, TINT_B, TINT_A);
        tintOn = true;
        applyFit();
        createParticleEmitters();
        refreshTitle();
    }

    @Override
    public void resize(int w, int h) {
        refreshTitle();
    }

    @Override
    public void update(float delta) {
        if (services == null) {
            return;
        }
        pollKeys();
        pollPick();
        if (pickFlashSeconds > 0f) {
            pickFlashSeconds -= delta;
            if (pickFlashSeconds < 0f) {
                pickFlashSeconds = 0f;
            }
        }
    }

    @Override
    public void render() {
        if (services == null) {
            return;
        }
        Viewport vp = services.viewport();
        float w = vp.logicalWidth();
        float h = vp.logicalHeight();
        if (w <= 0f) {
            w = DESIGN_W;
        }
        if (h <= 0f) {
            h = DESIGN_H;
        }
        Draw2D g = services.draw2d();
        g.setOrtho2D(0f, 0f, w, h);
        g.begin(DrawMode.FILLED);
        // Bright world panel — stock tint grades this; aspect makes FIT/FILL/STRETCH obvious.
        g.setColor(1f, 0.85f, 0.2f, 1f);
        g.rect(w * 0.2f, h * 0.25f, w * 0.6f, h * 0.5f);
        // Magenta corner markers — crop (FILL) vs stretch vs letterbox are easy to spot.
        g.setColor(1f, 0f, 1f, 1f);
        float m = Math.min(w, h) * 0.04f;
        g.rect(0f, 0f, m, m);
        g.rect(w - m, 0f, m, m);
        g.rect(0f, h - m, m, m);
        g.rect(w - m, h - m, m, m);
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
        // Sharp white HUD bar after post — must remain untinted / full display.
        g.setColor(1f, 1f, 1f, 1f);
        g.rect(16f, h - 48f, 220f, 28f);
        // Mode chip (second bar) — length encodes mode index roughly; stays sharp.
        g.setColor(0.15f, 0.9f, 0.4f, 1f);
        g.rect(16f, h - 88f, 28f + modeLabel.length() * 12f, 28f);
        if (pickFlashSeconds > 0f) {
            if (lastPickHit) {
                g.setColor(0.1f, 1f, 0.2f, 1f);
            } else {
                g.setColor(1f, 0.15f, 0.1f, 1f);
            }
            g.rect(w - 64f, h - 64f, 48f, 48f);
        }
        g.end();
        drewOverlay = true;
    }

    @Override
    public void dispose() {
        if (worldSparks != null) {
            worldSparks.dispose();
            worldSparks = null;
        }
        if (overlaySparks != null) {
            overlaySparks.dispose();
            overlaySparks = null;
        }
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

    /** Package-visible for headless tests. */
    String modeLabel() {
        return modeLabel;
    }

    /** Package-visible for headless tests. */
    Emitter2D worldSparks() {
        return worldSparks;
    }

    /** Package-visible for headless tests. */
    Emitter2D overlaySparks() {
        return overlaySparks;
    }

    private void createParticleEmitters() {
        worldSparks =
                services
                        .particles()
                        .createEmitter2D(
                                new Emitter2DConfig()
                                        .texture(SPARK_TEXTURE)
                                        .pass(ParticlePass.WORLD)
                                        .maxParticles(64));
        worldSparks.setPosition(WORLD_SPARK_X, WORLD_SPARK_Y);
        worldSparks.emit();

        float displayH = services.graphics().getHeight();
        if (displayH <= 0f) {
            displayH = DESIGN_H;
        }
        overlaySparks =
                services
                        .particles()
                        .createEmitter2D(
                                new Emitter2DConfig()
                                        .texture(SPARK_TEXTURE)
                                        .pass(ParticlePass.OVERLAY)
                                        .maxParticles(64));
        overlaySparks.setPosition(OVERLAY_SPARK_X, displayH - OVERLAY_SPARK_FROM_TOP);
        overlaySparks.emit();
    }

    private void pollKeys() {
        Input in = services.input();
        boolean k1 = in.isKeyDown(Key.NUM_1);
        boolean k2 = in.isKeyDown(Key.NUM_2);
        boolean k3 = in.isKeyDown(Key.NUM_3);
        boolean k4 = in.isKeyDown(Key.NUM_4);
        boolean k5 = in.isKeyDown(Key.NUM_5);
        boolean kT = in.isKeyDown(Key.T);
        if (k1 && !prev1) {
            applyFit();
        }
        if (k2 && !prev2) {
            applyFill();
        }
        if (k3 && !prev3) {
            applyStretch();
        }
        if (k4 && !prev4) {
            applyExtend();
        }
        if (k5 && !prev5) {
            applyFixedFit();
        }
        if (kT && !prevT) {
            tintOn = !tintOn;
            if (tintOn) {
                services.pipeline().setStockTint(TINT_R, TINT_G, TINT_B, TINT_A);
            } else {
                services.pipeline().setStockTint(0f, 0f, 0f, 0f);
            }
            refreshTitle();
        }
        prev1 = k1;
        prev2 = k2;
        prev3 = k3;
        prev4 = k4;
        prev5 = k5;
        prevT = kT;
    }

    private void pollPick() {
        Input in = services.input();
        if (!in.justTouched()) {
            return;
        }
        float[] out = new float[2];
        lastPickHit = services.viewport().windowToContent(in.getX(), in.getY(), out);
        pickFlashSeconds = 0.6f;
    }

    private void applyFit() {
        Viewport vp = services.viewport();
        vp.clearRenderResolution();
        vp.setLogicalResolution(DESIGN_W, DESIGN_H);
        vp.setScaleMode(ScaleMode.FIT);
        modeLabel = "FIT";
        refreshTitle();
    }

    private void applyFill() {
        Viewport vp = services.viewport();
        vp.clearRenderResolution();
        vp.setLogicalResolution(DESIGN_W, DESIGN_H);
        vp.setScaleMode(ScaleMode.FILL);
        modeLabel = "FILL";
        refreshTitle();
    }

    private void applyStretch() {
        Viewport vp = services.viewport();
        vp.clearRenderResolution();
        vp.setLogicalResolution(DESIGN_W, DESIGN_H);
        vp.setScaleMode(ScaleMode.STRETCH);
        modeLabel = "STRETCH";
        refreshTitle();
    }

    private void applyExtend() {
        Viewport vp = services.viewport();
        vp.clearRenderResolution();
        vp.setLogicalResolution(DESIGN_W, DESIGN_H);
        vp.setScaleMode(ScaleMode.EXTEND);
        modeLabel = "EXTEND";
        refreshTitle();
    }

    private void applyFixedFit() {
        Viewport vp = services.viewport();
        vp.setLogicalResolution(DESIGN_W, DESIGN_H);
        vp.setRenderResolution(FIXED_RENDER_W, FIXED_RENDER_H);
        vp.setScaleMode(ScaleMode.FIT);
        modeLabel = "FIT+960x540";
        refreshTitle();
    }

    private void refreshTitle() {
        if (services == null) {
            return;
        }
        Viewport vp = services.viewport();
        String tint = tintOn ? "tintON" : "tintOFF";
        services
                .graphics()
                .setTitle(
                        "Viewport AT — "
                                + modeLabel
                                + " | "
                                + tint
                                + " | L"
                                + vp.logicalWidth()
                                + "x"
                                + vp.logicalHeight()
                                + " R"
                                + vp.renderWidth()
                                + "x"
                                + vp.renderHeight()
                                + " | keys 1-5 T, click pick");
    }

    /** Cyan colored-rect sprite — visible inside the letterboxed world under FIT (05g). */
    private static Sprite retainedMarkerSprite() {
        Sprite sprite = new Sprite();
        sprite.r = 0f;
        sprite.g = 1f;
        sprite.b = 1f;
        sprite.a = 1f;
        sprite.visible = true;
        return sprite;
    }
}
