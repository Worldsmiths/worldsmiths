package io.github.worldsmiths.core;

import io.github.worldsmiths.core.d3.D3;
import io.github.worldsmiths.core.d3.Environment;
import io.github.worldsmiths.core.d3.PerspectiveCamera;

/**
 * Shared bag world-camera / environment defaults (ticket 05o). Pose and lights match the prior
 * mesh3d sample seat so empty-author retained 3D is not black-by-omission.
 *
 * <p>These runtime defaults are <strong>not</strong> the Godot editor preview camera. A current
 * scene {@link Camera3D} / {@link SceneEnvironment} feeds the bag seats; no scene camera keeps
 * these defaults.
 */
/** Package helper used by Fake and GDX bags; not an author-facing type. */
public final class WorldSeats {
    public static final float DEFAULT_FOV_Y = 55f;
    public static final float DEFAULT_NEAR = 0.1f;
    public static final float DEFAULT_FAR = 100f;
    public static final float DEFAULT_POS_X = 0f;
    public static final float DEFAULT_POS_Y = 0.8f;
    public static final float DEFAULT_POS_Z = 2.2f;
    private static final float FALLBACK_VIEWPORT_W = 800f;
    private static final float FALLBACK_VIEWPORT_H = 600f;

    private WorldSeats() {}

    public static PerspectiveCamera defaultPerspectiveCamera(D3 d3, Graphics graphics) {
        float w = graphics.getWidth();
        float h = graphics.getHeight();
        if (w <= 0f) {
            w = FALLBACK_VIEWPORT_W;
        }
        if (h <= 0f) {
            h = FALLBACK_VIEWPORT_H;
        }
        PerspectiveCamera camera = d3.createPerspectiveCamera(DEFAULT_FOV_Y, w, h);
        camera.setNear(DEFAULT_NEAR);
        camera.setFar(DEFAULT_FAR);
        camera.setPosition(DEFAULT_POS_X, DEFAULT_POS_Y, DEFAULT_POS_Z);
        camera.setUp(0f, 1f, 0f);
        camera.lookAt(0f, 0f, 0f);
        camera.update();
        return camera;
    }

    public static Environment defaultEnvironment(D3 d3) {
        Environment environment = d3.createEnvironment();
        environment.setAmbientLight(0.55f, 0.55f, 0.6f, 1f);
        environment.addDirectionalLight(0.9f, 0.9f, 0.85f, -0.4f, -1f, -0.2f);
        return environment;
    }
}
