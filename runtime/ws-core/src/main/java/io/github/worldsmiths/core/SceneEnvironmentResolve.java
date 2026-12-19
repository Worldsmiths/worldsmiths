package io.github.worldsmiths.core;

import java.util.List;

/**
 * Resolves the first visible {@link SceneEnvironment} across live roots in walk / insert order.
 * Hidden environment or hidden ancestor {@link Transform3D} does not win.
 */
final class SceneEnvironmentResolve {

    private SceneEnvironmentResolve() {}

    static SceneEnvironment resolve(List<Scene> roots) {
        if (roots == null) {
            return null;
        }
        for (int i = 0; i < roots.size(); i++) {
            Scene scene = roots.get(i);
            if (scene == null) {
                continue;
            }
            for (Node node : scene.nodes) {
                SceneEnvironment found = walk(node);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static SceneEnvironment walk(Node node) {
        Transform3D transform = node.get(Transform3D.class);
        if (transform != null && !transform.visible) {
            return null;
        }
        SceneEnvironment environment = node.get(SceneEnvironment.class);
        if (environment != null && environment.visible) {
            return environment;
        }
        for (Node child : node.children) {
            SceneEnvironment found = walk(child);
            if (found != null) {
                return found;
            }
        }
        return null;
    }
}
