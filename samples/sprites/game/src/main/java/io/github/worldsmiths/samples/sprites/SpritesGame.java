package io.github.worldsmiths.samples.sprites;

import io.github.worldsmiths.core.Camera2D;
import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.Font;
import io.github.worldsmiths.core.Key;
import io.github.worldsmiths.core.Node;
import io.github.worldsmiths.core.Scene;
import io.github.worldsmiths.core.Transform2D;
import io.github.worldsmiths.core.WorldsmithsGame;
import io.github.worldsmiths.core.ui.Insets;
import io.github.worldsmiths.core.viewport.ScaleMode;

/**
 * Packaged textured-sprite sample: loads {@code scenes/demo.json} via {@link
 * EngineServices#scenes()}, which sync-preloads distinct Sprite texture keys. Game sources stay free
 * of LibGDX types. Arrow keys pan the current {@link Camera2D}; {@code Q}/{@code E} zoom; {@code C}
 * toggles current; {@code F} enables FIT. Overlay HUD stays display-pinned. Default run is raw 1:1.
 */
public final class SpritesGame implements WorldsmithsGame {

    static final String SCENE_PATH = "scenes/demo.json";
    static final String HUD_FONT = "fonts/hud.fnt";
    static final float PAN_CELLS = 1f;
    static final float ZOOM_STEP = 0.25f;

    private EngineServices services;
    private Scene scene;
    private Transform2D cameraPose;
    private Camera2D camera;
    private Font hudFont;
    private boolean fitEnabled;
    private boolean dragging;
    private int lastPointerX;
    private int lastPointerY;

    @Override
    public void create(EngineServices services) {
        if (services == null) {
            throw new NullPointerException("services");
        }
        this.services = services;
        services.scenes().load(SCENE_PATH);
        scene = services.scenes().current();
        bindCamera(scene);
        hudFont = services.ui().createFont(HUD_FONT);
        services.graphics().setTitle("Sprites");
        services.log().info("Sprites scene loaded (" + scene.nodes.size() + " nodes)");
        services.log().warn("Sprites demo: arrows pan the 2D camera; Q/E zoom; C toggles camera; F enables FIT");
    }

    @Override
    public void update(float delta) {
        if (services == null || cameraPose == null || camera == null) {
            return;
        }
        if (services.input().isKeyJustPressed(Key.LEFT)) {
            cameraPose.x -= PAN_CELLS;
        }
        if (services.input().isKeyJustPressed(Key.RIGHT)) {
            cameraPose.x += PAN_CELLS;
        }
        if (services.input().isKeyJustPressed(Key.DOWN)) {
            cameraPose.y -= PAN_CELLS;
        }
        if (services.input().isKeyJustPressed(Key.UP)) {
            cameraPose.y += PAN_CELLS;
        }
        if (services.input().isKeyJustPressed(Key.E)) {
            camera.zoom += ZOOM_STEP;
        }
        if (services.input().isKeyJustPressed(Key.Q)) {
            camera.zoom = Math.max(0.25f, camera.zoom - ZOOM_STEP);
        }
        if (services.input().isKeyJustPressed(Key.C)) {
            camera.current = !camera.current;
        }
        if (services.input().isKeyJustPressed(Key.F) && !fitEnabled) {
            fitEnabled = true;
            services.viewport().setScaleMode(ScaleMode.FIT);
            services.viewport().setLogicalResolution(640, 480);
            int w = services.graphics().getWidth();
            int h = services.graphics().getHeight();
            if (w > 0 && h > 0) {
                services.viewport().onWindowResize(w, h);
            }
        }
        applyPointerPan();
    }

    private void applyPointerPan() {
        if (services.input().justTouched()) {
            dragging = true;
            lastPointerX = services.input().getX();
            lastPointerY = services.input().getY();
            return;
        }
        if (!dragging) {
            return;
        }
        if (!services.input().isTouched()) {
            dragging = false;
            return;
        }
        int x = services.input().getX();
        int y = services.input().getY();
        cameraPose.x -= (x - lastPointerX) / 32f;
        cameraPose.y += (y - lastPointerY) / 32f;
        lastPointerX = x;
        lastPointerY = y;
    }

    @Override
    public void render() {
        // Retained scene is drawn by the backend SceneShapeRenderer.
    }

    @Override
    public void renderOverlay() {
        if (services == null || hudFont == null) {
            return;
        }
        Insets insets = services.graphics().safeInsets();
        hudFont.setColor(1f, 1f, 1f, 1f);
        String cam =
                camera != null && camera.current
                        ? "Cam "
                                + cameraPose.x
                                + ","
                                + cameraPose.y
                                + " z"
                                + camera.zoom
                        : "Cam identity";
        String mode = fitEnabled ? "FIT" : "raw";
        hudFont.drawString(
                cam + "  " + mode + "  arrows pan  Q/E zoom  C camera  F FIT",
                insets.left + 8f,
                services.graphics().getHeight() - insets.top - 24f,
                18f);
    }

    @Override
    public void dispose() {
        if (hudFont != null) {
            hudFont.dispose();
            hudFont = null;
        }
    }

    /** Package-visible for headless tests that assert the current scene. */
    Scene retainedScene() {
        return scene;
    }

    private void bindCamera(Scene scene) {
        cameraPose = null;
        camera = null;
        if (scene == null) {
            return;
        }
        for (Node node : scene.nodes) {
            Camera2D found = node.get(Camera2D.class);
            Transform2D pose = node.get(Transform2D.class);
            if (found != null && pose != null) {
                camera = found;
                cameraPose = pose;
                return;
            }
        }
    }
}
