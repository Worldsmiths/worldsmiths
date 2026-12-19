package io.github.worldsmiths.core;

import io.github.worldsmiths.core.d3.Camera;
import io.github.worldsmiths.core.d3.D3;
import io.github.worldsmiths.core.d3.Environment;
import io.github.worldsmiths.core.d3.PerspectiveCamera;
import java.util.List;

/**
 * Writes the winning scene {@link Camera3D} / {@link SceneEnvironment} into bag {@link
 * EngineServices#worldCamera()} / {@link EngineServices#worldEnvironment()}. No scene camera keeps
 * the current bag seat (construct defaults or an author override). Host replaces the environment
 * instance each resolve so directional lights do not stack.
 */
public final class SceneSeatFeed {

    private SceneSeatFeed() {}

    public static void apply(List<Scene> roots, EngineServices services) {
        if (services == null) {
            throw new NullPointerException("services");
        }
        applyLogicalViewport(services);
        Camera3DResolve.Hit hit = Camera3DResolve.resolve(roots);
        if (hit != null) {
            feedCamera(hit, services);
        }
        SceneEnvironment sceneEnv = SceneEnvironmentResolve.resolve(roots);
        if (sceneEnv != null) {
            feedEnvironment(sceneEnv, services);
        }
    }

    public static void applyLogicalViewport(EngineServices services) {
        Camera camera = services.worldCamera();
        if (camera == null) {
            return;
        }
        float[] size = logicalSize(services);
        camera.setViewportSize(size[0], size[1]);
        camera.update();
    }

    static float[] logicalSize(EngineServices services) {
        float w = 0f;
        float h = 0f;
        if (services.viewport() != null) {
            w = services.viewport().logicalWidth();
            h = services.viewport().logicalHeight();
        }
        if (w <= 0f || h <= 0f) {
            Graphics graphics = services.graphics();
            if (graphics != null) {
                w = graphics.getWidth();
                h = graphics.getHeight();
            }
        }
        if (w <= 0f) {
            w = 800f;
        }
        if (h <= 0f) {
            h = 600f;
        }
        return new float[] {w, h};
    }

    private static void feedCamera(Camera3DResolve.Hit hit, EngineServices services) {
        Camera current = services.worldCamera();
        PerspectiveCamera camera;
        float[] size = logicalSize(services);
        if (current instanceof PerspectiveCamera) {
            camera = (PerspectiveCamera) current;
        } else {
            D3 d3 = services.d3();
            camera = d3.createPerspectiveCamera(hit.camera.fov, size[0], size[1]);
            services.setWorldCamera(camera);
        }
        camera.setFieldOfView(hit.camera.fov);
        camera.setNear(hit.camera.near);
        camera.setFar(hit.camera.far);
        camera.setPosition(hit.pose.x, hit.pose.y, hit.pose.z);
        float[] up = hit.pose.up();
        camera.setUp(up[0], up[1], up[2]);
        float[] forward = hit.pose.forward();
        camera.lookAt(hit.pose.x + forward[0], hit.pose.y + forward[1], hit.pose.z + forward[2]);
        camera.setViewportSize(size[0], size[1]);
        camera.update();
    }

    private static void feedEnvironment(SceneEnvironment sceneEnv, EngineServices services) {
        Environment environment = services.d3().createEnvironment();
        environment.setAmbientLight(
                sceneEnv.ambientR, sceneEnv.ambientG, sceneEnv.ambientB, sceneEnv.ambientA);
        environment.addDirectionalLight(
                sceneEnv.dirR,
                sceneEnv.dirG,
                sceneEnv.dirB,
                sceneEnv.dirX,
                sceneEnv.dirY,
                sceneEnv.dirZ);
        services.setWorldEnvironment(environment);
    }
}
