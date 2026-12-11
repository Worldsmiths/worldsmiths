package io.github.worldsmiths.samples.particlesscene;

import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.WorldsmithsGame;

/**
 * Scene-authored particles sample (05l): loads {@value #SCENE_PATH} (Transform2D + Emitter2D and
 * Transform3D + Emitter3D). Bag binder creates WORLD 2D/3D emitters from the scene; author {@link
 * #render()} stays empty. Game sources stay free of LibGDX and raw per-node particle factory /
 * binder APIs.
 */
public final class ParticlesSceneGame implements WorldsmithsGame {

    static final String SCENE_PATH = "scenes/particles-scene.json";
    static final String SPARK_TEXTURE = "textures/spark.png";
    private static final String LOG_TAG = "particles-scene";

    private EngineServices services;

    @Override
    public void create(EngineServices services) {
        if (services == null) {
            throw new NullPointerException("services");
        }
        this.services = services;
        services.graphics().setTitle("Particles Scene");
        services.scenes().load(SCENE_PATH);
        services.log().info(LOG_TAG, "loaded " + SCENE_PATH);
    }

    @Override
    public void update(float delta) {
        // Scene binder owns pose/emit each frame; sample has no per-node glue.
    }

    @Override
    public void render() {
        // Scene particles are ticked/drawn by the host pipeline (WORLD 2D + WORLD 3D).
    }

    @Override
    public void dispose() {
        // Engine owns scene-bound emitters; sample has none to free.
    }
}
