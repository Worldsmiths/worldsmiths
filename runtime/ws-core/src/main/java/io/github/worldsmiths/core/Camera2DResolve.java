package io.github.worldsmiths.core;

import java.util.List;

/**
 * Resolves the first current visible {@link Camera2D} across live roots in walk / insert order.
 * Hidden camera, missing sibling {@link Transform2D}, or hidden sibling / ancestor transform does
 * not win.
 */
public final class Camera2DResolve {

    private Camera2DResolve() {}

    public static Camera2DView resolve(List<Scene> roots) {
        if (roots == null) {
            return Camera2DView.IDENTITY;
        }
        for (int i = 0; i < roots.size(); i++) {
            Scene scene = roots.get(i);
            if (scene == null) {
                continue;
            }
            for (Node node : scene.nodes) {
                Camera2DView found = walk(node, SceneWalk.Pose2D.IDENTITY);
                if (found != null) {
                    return found;
                }
            }
        }
        return Camera2DView.IDENTITY;
    }

    private static Camera2DView walk(Node node, SceneWalk.Pose2D parent) {
        Transform2D transform = node.get(Transform2D.class);
        if (transform != null && !transform.visible) {
            return null;
        }
        SceneWalk.Pose2D world = SceneWalk.compose(parent, transform);
        Camera2D camera = node.get(Camera2D.class);
        if (camera != null
                && camera.current
                && camera.visible
                && transform != null
                && transform.visible) {
            float zoom = camera.zoom <= 0f ? 1f : camera.zoom;
            return new Camera2DView(world.x, world.y, zoom, true);
        }
        for (Node child : node.children) {
            Camera2DView found = walk(child, world);
            if (found != null) {
                return found;
            }
        }
        return null;
    }
}
