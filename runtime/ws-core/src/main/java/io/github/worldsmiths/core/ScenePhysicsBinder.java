package io.github.worldsmiths.core;

import io.github.worldsmiths.core.physics.Body2D;
import io.github.worldsmiths.core.physics.Body2DConfig;
import io.github.worldsmiths.core.physics.BodyMode;
import io.github.worldsmiths.core.physics.Physics;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Engine-owned binder: walks visible Transform2D + body + {@link CollisionShape2D} nodes, creates
 * {@link Body2D} once via {@link Physics#createBody2D}, and reuses identity on later {@link #sync}.
 * Installed via {@link ScenePhysicsBagSupport}; release on {@link Scenes} teardown. Binder owns the
 * bodies it creates.
 *
 * <p>Not an author construction surface — package-private ctor / {@code forBag} / {@code sync} /
 * {@code release}. Authors must not construct or sync a binder; the host after-update path owns
 * sync before {@code physics.step}.
 */
public final class ScenePhysicsBinder {

    private final Physics physics;
    private Scene boundScene;
    private final Map<Node, Body2D> bodies = new IdentityHashMap<Node, Body2D>();

    ScenePhysicsBinder(Physics physics) {
        if (physics == null) {
            throw new NullPointerException("physics");
        }
        this.physics = physics;
    }

    /** Same-package bag wiring via {@link ScenePhysicsBagSupport}. Not an author API. */
    static ScenePhysicsBinder forBag(Physics physics) {
        return new ScenePhysicsBinder(physics);
    }

    /**
     * Walks {@code scene}, creates visible bodies once. Null or replaced scene identity disposes
     * prior binder-owned bodies.
     */
    void sync(Scene scene) {
        if (scene != boundScene) {
            disposeOwnedBodies();
            boundScene = scene;
        }
        if (scene == null) {
            return;
        }
        for (Node node : scene.nodes) {
            walk(node, true);
        }
    }

    /**
     * Additive seam: bind {@code scene} without disposing prior binder-owned bodies. Keeps a base
     * live while a second root is also bound.
     */
    void syncRetained(Scene scene) {
        if (scene == null) {
            return;
        }
        if (boundScene == null) {
            boundScene = scene;
        }
        for (Node node : scene.nodes) {
            walk(node, true);
        }
    }

    /**
     * Multi-root host sync: walks every live root without thrash-disposing binder-owned bodies
     * between roots. Empty or null roots release all owned bodies (same as {@link #sync(Scene)}
     * with a null scene).
     */
    void syncAll(Iterable<Scene> liveRoots) {
        if (liveRoots == null) {
            sync(null);
            return;
        }
        List<Scene> roots = new ArrayList<Scene>();
        for (Scene root : liveRoots) {
            if (root != null) {
                roots.add(root);
            }
        }
        if (roots.isEmpty()) {
            sync(null);
            return;
        }
        if (boundScene == null) {
            boundScene = roots.get(0);
        }
        for (int i = 0; i < roots.size(); i++) {
            Scene scene = roots.get(i);
            for (Node node : scene.nodes) {
                walk(node, true);
            }
        }
    }

    /** Disposes binder-owned bodies. */
    void release() {
        disposeOwnedBodies();
        boundScene = null;
    }

    /**
     * Partial release: dispose bodies for nodes under {@code leaving}. Idempotent for null /
     * unknown leaving. Leaves unrelated binder-owned bodies live.
     */
    void releaseLeaving(Scene leaving) {
        if (leaving == null) {
            return;
        }
        Set<Node> leavingNodes =
                Collections.newSetFromMap(new IdentityHashMap<Node, Boolean>());
        collectNodes(leaving.nodes, leavingNodes);
        for (Node node : leavingNodes) {
            disposeBody(node, bodies.get(node));
        }
        if (boundScene == leaving) {
            boundScene = null;
        }
    }

    private static void collectNodes(Iterable<Node> nodes, Set<Node> out) {
        for (Node node : nodes) {
            out.add(node);
            collectNodes(node.children, out);
        }
    }

    private void walk(Node node, boolean ancestorsVisible) {
        Transform2D transform = node.get(Transform2D.class);
        boolean visible = ancestorsVisible && (transform == null || transform.visible);
        if (!visible) {
            hideSubtree(node);
            return;
        }
        bindOrSkip(node, transform);
        for (Node child : node.children) {
            walk(child, visible);
        }
    }

    private void hideSubtree(Node node) {
        disposeBody(node, bodies.get(node));
        for (Node child : node.children) {
            hideSubtree(child);
        }
    }

    private void bindOrSkip(Node node, Transform2D transform) {
        Body2D handle = bodies.get(node);
        StaticBody2D staticBody = node.get(StaticBody2D.class);
        RigidBody2D rigidBody = node.get(RigidBody2D.class);
        CollisionShape2D shape = node.get(CollisionShape2D.class);
        boolean hasBody = staticBody != null || rigidBody != null;
        if (!hasBody) {
            disposeBody(node, handle);
            return;
        }
        if (transform == null || shape == null) {
            disposeBody(node, handle);
            return;
        }
        Body2DConfig config = configFor(staticBody, rigidBody, shape);
        if (config == null) {
            disposeBody(node, handle);
            return;
        }
        if (handle == null) {
            try {
                handle = physics.createBody2D(config, transform);
                bodies.put(node, handle);
            } catch (EngineException ignored) {
                // Fail closed for this node: no sticky body.
            }
        }
    }

    private static Body2DConfig configFor(
            StaticBody2D staticBody, RigidBody2D rigidBody, CollisionShape2D shape) {
        BodyMode mode;
        int layer;
        int mask;
        if (staticBody != null) {
            mode = BodyMode.STATIC;
            layer = staticBody.layer;
            mask = staticBody.mask;
        } else {
            if (rigidBody.mode != BodyMode.DYNAMIC && rigidBody.mode != BodyMode.KINEMATIC) {
                return null;
            }
            mode = rigidBody.mode;
            layer = rigidBody.layer;
            mask = rigidBody.mask;
        }
        Body2DConfig config = new Body2DConfig().mode(mode).density(1f).layer(layer).mask(mask);
        if (shape.kind == CollisionShapeKind.CIRCLE) {
            config.circle(shape.radius);
        } else if (shape.kind == null || shape.kind == CollisionShapeKind.BOX) {
            config.box(shape.width, shape.height);
        } else {
            return null;
        }
        return config;
    }

    private void disposeBody(Node node, Body2D handle) {
        if (handle == null) {
            return;
        }
        handle.dispose();
        bodies.remove(node);
    }

    private void disposeOwnedBodies() {
        for (Body2D body : bodies.values()) {
            body.dispose();
        }
        bodies.clear();
    }
}
