package io.github.worldsmiths.core;

import io.github.worldsmiths.core.physics.Body2D;
import io.github.worldsmiths.core.physics.Body2DConfig;
import io.github.worldsmiths.core.physics.BodyMode;
import io.github.worldsmiths.core.physics.Physics;
import io.github.worldsmiths.core.physics.PhysicsLiveBodies;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Engine-owned binder: walks visible Transform2D + body + {@link CollisionShape2D} nodes, creates
 * {@link Body2D} once via {@link Physics#createBody2D} at the composed ancestor pose plus shape
 * offset, and reuses identity on later {@link #sync}. DYNAMIC and character writeback uncompose
 * onto the node's local {@link Transform2D}. After the step the binder copies character {@code
 * grounded} and polls {@link Area2D} enter/stay/exit. Installed via {@link ScenePhysicsBagSupport};
 * release on {@link Scenes} teardown. Binder owns the bodies it creates.
 *
 * <p>Not an author construction surface — package-private ctor / {@code forBag} / {@code sync} /
 * {@code release}. Authors must not construct or sync a binder; the host after-update path owns
 * sync before {@code physics.step} and writeback after the step.
 */
public final class ScenePhysicsBinder {

    private final Physics physics;
    private final Log log;
    private Scene boundScene;
    private final Map<Node, Bound> bodies = new IdentityHashMap<Node, Bound>();
    private final List<Scene> lastRoots = new ArrayList<Scene>();
    private final Set<Node> loggedMissingTransform =
            Collections.newSetFromMap(new IdentityHashMap<Node, Boolean>());

    ScenePhysicsBinder(Physics physics, Log log) {
        if (physics == null) {
            throw new NullPointerException("physics");
        }
        this.physics = physics;
        this.log = log;
    }

    /** Same-package bag wiring via {@link ScenePhysicsBagSupport}. Not an author API. */
    static ScenePhysicsBinder forBag(Physics physics, Log log) {
        return new ScenePhysicsBinder(physics, log);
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
        lastRoots.clear();
        if (scene == null) {
            return;
        }
        lastRoots.add(scene);
        for (Node node : scene.nodes) {
            walk(node, SceneWalk.Pose2D.IDENTITY, true);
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
        if (!lastRoots.contains(scene)) {
            lastRoots.add(scene);
        }
        for (Node node : scene.nodes) {
            walk(node, SceneWalk.Pose2D.IDENTITY, true);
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
        lastRoots.clear();
        lastRoots.addAll(roots);
        for (int i = 0; i < roots.size(); i++) {
            Scene scene = roots.get(i);
            for (Node node : scene.nodes) {
                walk(node, SceneWalk.Pose2D.IDENTITY, true);
            }
        }
    }

    /**
     * After {@code physics.step}: copy DYNAMIC sim pose back onto each node's local {@link
     * Transform2D}, subtracting shape offset and uncomposing the parent pose.
     */
    void writeback() {
        for (int i = 0; i < lastRoots.size(); i++) {
            Scene scene = lastRoots.get(i);
            for (Node node : scene.nodes) {
                writebackWalk(node, SceneWalk.Pose2D.IDENTITY, true);
            }
        }
    }

    /** Disposes binder-owned bodies. */
    void release() {
        disposeOwnedBodies();
        boundScene = null;
        lastRoots.clear();
        loggedMissingTransform.clear();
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
            disposeBody(node);
        }
        lastRoots.remove(leaving);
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

    private void walk(Node node, SceneWalk.Pose2D parent, boolean ancestorsVisible) {
        Transform2D transform = node.get(Transform2D.class);
        boolean visible = ancestorsVisible && (transform == null || transform.visible);
        if (!visible) {
            hideSubtree(node);
            return;
        }
        SceneWalk.Pose2D world = SceneWalk.compose(parent, transform);
        bindOrSkip(node, transform, world);
        for (Node child : node.children) {
            walk(child, world, visible);
        }
    }

    private void writebackWalk(Node node, SceneWalk.Pose2D parent, boolean ancestorsVisible) {
        Transform2D transform = node.get(Transform2D.class);
        boolean visible = ancestorsVisible && (transform == null || transform.visible);
        if (!visible) {
            return;
        }
        Bound bound = bodies.get(node);
        if (bound != null && transform != null && (bound.mode == BodyMode.DYNAMIC || bound.character != null)) {
            writeLocalFromSim(transform, parent, bound);
        }
        if (bound != null && bound.character != null) {
            bound.character.grounded = bound.body.grounded();
            bound.character.body = bound.body;
        }
        if (bound != null && bound.area != null) {
            pollArea(bound);
        }
        SceneWalk.Pose2D world = SceneWalk.compose(parent, transform);
        for (Node child : node.children) {
            writebackWalk(child, world, visible);
        }
    }

    private void hideSubtree(Node node) {
        disposeBody(node);
        for (Node child : node.children) {
            hideSubtree(child);
        }
    }

    private void bindOrSkip(Node node, Transform2D transform, SceneWalk.Pose2D world) {
        Bound bound = bodies.get(node);
        StaticBody2D staticBody = node.get(StaticBody2D.class);
        RigidBody2D rigidBody = node.get(RigidBody2D.class);
        CharacterBody2D characterBody = node.get(CharacterBody2D.class);
        Area2D areaBody = node.get(Area2D.class);
        CollisionShape2D shape = node.get(CollisionShape2D.class);
        boolean hasBody =
                staticBody != null || rigidBody != null || characterBody != null || areaBody != null;
        if (!hasBody) {
            disposeBody(node);
            return;
        }
        if (transform == null) {
            logMissingTransformOnce(node);
            disposeBody(node);
            return;
        }
        if (shape == null) {
            disposeBody(node);
            return;
        }
        Body2DConfig config = configFor(staticBody, rigidBody, characterBody, areaBody, shape);
        if (config == null) {
            disposeBody(node);
            return;
        }
        float offsetX = shape.offsetX;
        float offsetY = shape.offsetY;
        if (bound == null) {
            Transform2D simPose = new Transform2D();
            pushSimPose(simPose, world, offsetX, offsetY);
            try {
                Body2D handle = physics.createBody2D(config, simPose);
                bound =
                        new Bound(
                                handle,
                                simPose,
                                config.mode(),
                                offsetX,
                                offsetY,
                                characterBody,
                                areaBody);
                bodies.put(node, bound);
                if (characterBody != null) {
                    characterBody.body = handle;
                    handle.setLinearVelocity(characterBody.velocityX, characterBody.velocityY);
                }
                if (areaBody != null) {
                    areaBody.body = handle;
                }
            } catch (EngineException ignored) {
                // Fail closed for this node: no sticky body.
            }
            return;
        }
        bound.offsetX = offsetX;
        bound.offsetY = offsetY;
        bound.character = characterBody;
        bound.area = areaBody;
        if (characterBody != null) {
            characterBody.body = bound.body;
            bound.body.setLinearVelocity(characterBody.velocityX, characterBody.velocityY);
            pushSimPose(bound.simPose, world, offsetX, offsetY);
        } else if (bound.mode == BodyMode.STATIC || bound.mode == BodyMode.KINEMATIC) {
            pushSimPose(bound.simPose, world, offsetX, offsetY);
        }
        if (areaBody != null) {
            areaBody.body = bound.body;
        }
    }

    private static Body2DConfig configFor(
            StaticBody2D staticBody,
            RigidBody2D rigidBody,
            CharacterBody2D characterBody,
            Area2D areaBody,
            CollisionShape2D shape) {
        BodyMode mode;
        int layer;
        int mask;
        boolean character = false;
        boolean sensor = false;
        if (characterBody != null) {
            mode = BodyMode.DYNAMIC;
            layer = characterBody.layer;
            mask = characterBody.mask;
            character = true;
        } else if (areaBody != null) {
            mode = BodyMode.STATIC;
            layer = areaBody.layer;
            mask = areaBody.mask;
            sensor = true;
        } else if (staticBody != null) {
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
        Body2DConfig config =
                new Body2DConfig()
                        .mode(mode)
                        .density(1f)
                        .layer(layer)
                        .mask(mask)
                        .character(character)
                        .sensor(sensor);
        if (shape.kind == CollisionShapeKind.CIRCLE) {
            config.circle(shape.radius);
        } else if (shape.kind == null || shape.kind == CollisionShapeKind.BOX) {
            config.box(shape.width, shape.height);
        } else {
            return null;
        }
        return config;
    }

    /** Local offset, rotate/scale with the composed pose as {@link SceneWalk} would. */
    private static void pushSimPose(
            Transform2D simPose, SceneWalk.Pose2D world, float offsetX, float offsetY) {
        float radians = (float) Math.toRadians(world.rotation);
        float cos = (float) Math.cos(radians);
        float sin = (float) Math.sin(radians);
        float scaledX = offsetX * world.scaleX;
        float scaledY = offsetY * world.scaleY;
        simPose.x = world.x + scaledX * cos - scaledY * sin;
        simPose.y = world.y + scaledX * sin + scaledY * cos;
        simPose.rotation = world.rotation;
        simPose.scaleX = world.scaleX;
        simPose.scaleY = world.scaleY;
    }

    private static void writeLocalFromSim(
            Transform2D local, SceneWalk.Pose2D parent, Bound bound) {
        float rotation = bound.simPose.rotation;
        float radians = (float) Math.toRadians(rotation);
        float cos = (float) Math.cos(radians);
        float sin = (float) Math.sin(radians);
        float scaleX = parent.scaleX * local.scaleX;
        float scaleY = parent.scaleY * local.scaleY;
        float scaledX = bound.offsetX * scaleX;
        float scaledY = bound.offsetY * scaleY;
        float seatX = bound.simPose.x - (scaledX * cos - scaledY * sin);
        float seatY = bound.simPose.y - (scaledX * sin + scaledY * cos);
        float dx = seatX - parent.x;
        float dy = seatY - parent.y;
        float parentRadians = (float) Math.toRadians(parent.rotation);
        float parentCos = (float) Math.cos(parentRadians);
        float parentSin = (float) Math.sin(parentRadians);
        float unrotatedX = dx * parentCos + dy * parentSin;
        float unrotatedY = -dx * parentSin + dy * parentCos;
        local.x = parent.scaleX == 0f ? unrotatedX : unrotatedX / parent.scaleX;
        local.y = parent.scaleY == 0f ? unrotatedY : unrotatedY / parent.scaleY;
        local.rotation = rotation - parent.rotation;
    }

    private void pollArea(Bound areaBound) {
        Set<Body2D> current =
                Collections.newSetFromMap(new IdentityHashMap<Body2D, Boolean>());
        for (Body2D other : liveBodiesForPoll()) {
            if (other == areaBound.body) {
                continue;
            }
            if (physics.overlapping(areaBound.body, other)) {
                current.add(other);
            }
        }
        areaBound.area.applyOverlap(current, areaBound.previousOverlap);
        areaBound.previousOverlap.clear();
        areaBound.previousOverlap.addAll(current);
        areaBound.area.body = areaBound.body;
    }

    /** Live set for Area2D poll: every physics body, including imperative {@code createBody2D}. */
    private List<Body2D> liveBodiesForPoll() {
        if (physics instanceof PhysicsLiveBodies) {
            return ((PhysicsLiveBodies) physics).liveBodies();
        }
        List<Body2D> owned = new ArrayList<Body2D>();
        for (Bound bound : bodies.values()) {
            owned.add(bound.body);
        }
        return owned;
    }

    private void logMissingTransformOnce(Node node) {
        if (log == null || !loggedMissingTransform.add(node)) {
            return;
        }
        String name = node.name == null ? "" : node.name;
        log.warn("Skipping physics body node with no Transform2D: " + name);
    }

    private void disposeBody(Node node) {
        Bound bound = bodies.remove(node);
        if (bound == null) {
            return;
        }
        if (bound.character != null) {
            bound.character.body = null;
            bound.character.grounded = false;
        }
        if (bound.area != null) {
            bound.area.body = null;
            bound.area.clearOverlap();
        }
        bound.body.dispose();
    }

    private void disposeOwnedBodies() {
        for (Bound bound : bodies.values()) {
            if (bound.character != null) {
                bound.character.body = null;
                bound.character.grounded = false;
            }
            if (bound.area != null) {
                bound.area.body = null;
                bound.area.clearOverlap();
            }
            bound.body.dispose();
        }
        bodies.clear();
    }

    private static final class Bound {
        final Body2D body;
        final Transform2D simPose;
        final BodyMode mode;
        float offsetX;
        float offsetY;
        CharacterBody2D character;
        Area2D area;
        final Set<Body2D> previousOverlap =
                Collections.newSetFromMap(new IdentityHashMap<Body2D, Boolean>());

        Bound(
                Body2D body,
                Transform2D simPose,
                BodyMode mode,
                float offsetX,
                float offsetY,
                CharacterBody2D character,
                Area2D area) {
            this.body = body;
            this.simPose = simPose;
            this.mode = mode;
            this.offsetX = offsetX;
            this.offsetY = offsetY;
            this.character = character;
            this.area = area;
        }
    }
}
