package io.github.worldsmiths.samples.customshader;

import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.WorldsmithsGame;
import io.github.worldsmiths.core.d3.D3;
import io.github.worldsmiths.core.d3.Environment;
import io.github.worldsmiths.core.d3.Model;
import io.github.worldsmiths.core.d3.ModelBatch;
import io.github.worldsmiths.core.d3.ModelBuilder;
import io.github.worldsmiths.core.d3.ModelInstance;
import io.github.worldsmiths.core.d3.PerspectiveCamera;
import io.github.worldsmiths.core.d3.ShaderMaterial;

/**
 * 05e proof: side-by-side spheres — left uses stock DefaultShader albedo from {@link ModelBuilder};
 * right uses author {@link ShaderMaterial} with a time-driven {@value #UNIFORM_PULSE} uniform.
 */
public final class CustomShaderGame implements WorldsmithsGame {

    static final String SHADER_VERT_PATH = "shaders/custom.vert";
    static final String SHADER_FRAG_PATH = "shaders/custom.frag";
    static final String UNIFORM_PULSE = "u_pulse";
    private static final String UNIFORM_GLOW = "u_glowColor";

    private static final float SPHERE_DIAM = 1.4f;
    private static final float STOCK_X = -1.35f;
    private static final float SHADER_X = 1.35f;
    private static final float SPHERE_Y = SPHERE_DIAM * 0.5f;
    private static final float FLOOR_THICKNESS = 0.2f;
    private static final float FLOOR_HALF = 4f;

    private EngineServices services;
    private ModelBatch modelBatch;
    private Environment environment;
    private PerspectiveCamera camera;
    private Model stockSphereModel;
    private Model shaderSphereModel;
    private Model floorModel;
    private ModelInstance stockSphereInstance;
    private ModelInstance shaderSphereInstance;
    private ModelInstance floorInstance;
    private ShaderMaterial pulseMaterial;
    private float pulseTime;

    @Override
    public void create(EngineServices services) {
        if (services == null) {
            throw new NullPointerException("services");
        }
        this.services = services;
        services.graphics().setTitle("CustomShader — stock vs author GLSL");

        D3 d3 = services.d3();
        ModelBuilder builder = d3.createModelBuilder();
        stockSphereModel =
                builder.createSphere(
                        SPHERE_DIAM,
                        SPHERE_DIAM,
                        SPHERE_DIAM,
                        32,
                        32,
                        0.15f,
                        0.55f,
                        0.95f,
                        1f);
        shaderSphereModel =
                builder.createSphere(
                        SPHERE_DIAM, SPHERE_DIAM, SPHERE_DIAM, 32, 32, 0.85f, 0.85f, 0.85f, 1f);
        float floorSize = FLOOR_HALF * 2f;
        floorModel =
                builder.createBox(
                        floorSize, FLOOR_THICKNESS, floorSize, 0.28f, 0.3f, 0.32f, 1f);

        stockSphereInstance = d3.createInstance(stockSphereModel);
        shaderSphereInstance = d3.createInstance(shaderSphereModel);
        floorInstance = d3.createInstance(floorModel);

        pulseMaterial = d3.createShaderMaterial(SHADER_VERT_PATH, SHADER_FRAG_PATH);
        pulseMaterial.setVec3(UNIFORM_GLOW, 0.95f, 0.15f, 0.85f);
        shaderSphereInstance.setMaterial(pulseMaterial);

        modelBatch = d3.createModelBatch();
        environment = d3.createEnvironment();
        environment.setAmbientLight(0.4f, 0.4f, 0.42f, 1f);
        environment.addDirectionalLight(0.9f, 0.88f, 0.82f, -0.5f, -1f, -0.35f);

        float w = services.graphics().getWidth();
        float h = services.graphics().getHeight();
        if (w <= 0f) {
            w = 800f;
        }
        if (h <= 0f) {
            h = 600f;
        }
        camera = d3.createPerspectiveCamera(67f, w, h);
        camera.setNear(0.1f);
        camera.setFar(100f);
        layoutInstances();
        layoutCamera();
    }

    @Override
    public void update(float delta) {
        if (pulseMaterial == null) {
            return;
        }
        pulseTime += delta;
        float pulse = 0.5f + 0.5f * (float) Math.sin(pulseTime * 3.2f);
        pulseMaterial.setFloat(UNIFORM_PULSE, pulse);
    }

    @Override
    public void render() {
        if (modelBatch == null || camera == null) {
            return;
        }
        layoutCamera();
        modelBatch.begin(camera);
        modelBatch.render(floorInstance, environment);
        modelBatch.render(stockSphereInstance, environment);
        modelBatch.render(shaderSphereInstance, environment);
        modelBatch.end();
    }

    @Override
    public void dispose() {
        if (pulseMaterial != null) {
            pulseMaterial.dispose();
            pulseMaterial = null;
        }
        if (modelBatch != null) {
            modelBatch.dispose();
            modelBatch = null;
        }
        if (stockSphereModel != null) {
            stockSphereModel.dispose();
            stockSphereModel = null;
        }
        if (shaderSphereModel != null) {
            shaderSphereModel.dispose();
            shaderSphereModel = null;
        }
        if (floorModel != null) {
            floorModel.dispose();
            floorModel = null;
        }
    }

    private void layoutInstances() {
        stockSphereInstance.setTranslation(STOCK_X, SPHERE_Y, 0f);
        shaderSphereInstance.setTranslation(SHADER_X, SPHERE_Y, 0f);
        floorInstance.setTranslation(0f, -FLOOR_THICKNESS * 0.5f, 0f);
    }

    private void layoutCamera() {
        camera.setPosition(0f, 2.2f, 5.5f);
        camera.setUp(0f, 1f, 0f);
        camera.lookAt(0f, SPHERE_Y * 0.85f, 0f);
        camera.update();
    }
}