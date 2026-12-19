package io.github.worldsmiths.core;

import java.util.List;

/**
 * Resolves the first current visible {@link Camera3D} across live roots in walk / insert order.
 * Hidden camera, missing sibling {@link Transform3D}, or hidden sibling / ancestor transform does
 * not win.
 */
final class Camera3DResolve {

    private Camera3DResolve() {}

    static Hit resolve(List<Scene> roots) {
        if (roots == null) {
            return null;
        }
        for (int i = 0; i < roots.size(); i++) {
            Scene scene = roots.get(i);
            if (scene == null) {
                continue;
            }
            for (Node node : scene.nodes) {
                Hit found = walk(node, ScenePose3D.IDENTITY);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static Hit walk(Node node, ScenePose3D parent) {
        Transform3D transform = node.get(Transform3D.class);
        if (transform != null && !transform.visible) {
            return null;
        }
        ScenePose3D world = ScenePose3D.compose(parent, transform);
        Camera3D camera = node.get(Camera3D.class);
        if (camera != null
                && camera.current
                && camera.visible
                && transform != null
                && transform.visible) {
            return new Hit(camera, world);
        }
        for (Node child : node.children) {
            Hit found = walk(child, world);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    static final class Hit {
        final Camera3D camera;
        final ScenePose3D pose;

        Hit(Camera3D camera, ScenePose3D pose) {
            this.camera = camera;
            this.pose = pose;
        }
    }
}
