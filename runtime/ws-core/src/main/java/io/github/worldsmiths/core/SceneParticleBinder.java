package io.github.worldsmiths.core;

import io.github.worldsmiths.core.particles.Emitter2DConfig;
import io.github.worldsmiths.core.particles.Emitter3DConfig;
import io.github.worldsmiths.core.particles.ParticlePass;
import io.github.worldsmiths.core.particles.Particles;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Engine-owned binder: walks Transform2D+{@link Emitter2D} and Transform3D+{@link Emitter3D}
 * nodes, creates particle handles once via {@link Particles#createEmitter2D}/{@link
 * Particles#createEmitter3D}, and refreshes pose/emit each {@link #sync}. Installed via {@link
 * SceneParticleBagSupport}; release on {@link Scenes} teardown. Binder owns the emitters it
 * creates; release on scene identity change or {@link #release()}.
 *
 * <p>Not an author construction surface — package-private ctor / {@code forBag} / {@code sync} /
 * {@code release}. Authors must not construct or sync a binder; the host after-update path owns
 * sync (05l).
 */
public final class SceneParticleBinder {

    private final Particles particles;
    private Scene boundScene;
    private final Map<Node, io.github.worldsmiths.core.particles.Emitter2D> emitters2D =
            new IdentityHashMap<Node, io.github.worldsmiths.core.particles.Emitter2D>();
    private final Map<Node, io.github.worldsmiths.core.particles.Emitter3D> emitters3D =
            new IdentityHashMap<Node, io.github.worldsmiths.core.particles.Emitter3D>();

    SceneParticleBinder(Particles particles) {
        if (particles == null) {
            throw new NullPointerException("particles");
        }
        this.particles = particles;
    }

    /** Same-package bag wiring via {@link SceneParticleBagSupport}. Not an author API. */
    static SceneParticleBinder forBag(Particles particles) {
        return new SceneParticleBinder(particles);
    }

    /**
     * Walks {@code scene}, creates visible emitters once, refreshes pose/emitting. Null or
     * replaced scene identity disposes prior binder-owned emitters.
     */
    void sync(Scene scene) {
        if (scene != boundScene) {
            disposeOwnedEmitters();
            boundScene = scene;
        }
        if (scene == null) {
            return;
        }
        for (Node node : scene.nodes) {
            walk(node, SceneWalk.Pose2D.IDENTITY, ScenePose3D.IDENTITY);
        }
    }

    /**
     * Additive seam: bind {@code scene} without disposing prior binder-owned emitters. Keeps a base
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
            walk(node, SceneWalk.Pose2D.IDENTITY, ScenePose3D.IDENTITY);
        }
    }

    /**
     * Multi-root host sync: walks every live root without thrash-disposing binder-owned emitters
     * between roots. Empty or null roots release all owned emitters (same as {@link #sync(Scene)}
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
                walk(node, SceneWalk.Pose2D.IDENTITY, ScenePose3D.IDENTITY);
            }
        }
    }

    /** Disposes binder-owned emitters. */
    void release() {
        disposeOwnedEmitters();
        boundScene = null;
    }

    /**
     * Partial release: dispose emitters for nodes under {@code leaving}. Idempotent for null /
     * unknown leaving. Leaves unrelated binder-owned emitters live.
     */
    void releaseLeaving(Scene leaving) {
        if (leaving == null) {
            return;
        }
        Set<Node> leavingNodes =
                Collections.newSetFromMap(new IdentityHashMap<Node, Boolean>());
        collectNodes(leaving.nodes, leavingNodes);
        for (Node node : leavingNodes) {
            disposeEmitter2D(node, emitters2D.get(node));
            disposeEmitter3D(node, emitters3D.get(node));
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

    private void walk(Node node, SceneWalk.Pose2D parent2D, ScenePose3D parent3D) {
        Transform2D transform = node.get(Transform2D.class);
        Transform3D transform3D = node.get(Transform3D.class);
        if (transform != null && !transform.visible) {
            hideSubtree(node);
            return;
        }
        if (transform3D != null && !transform3D.visible) {
            hideSubtree(node);
            return;
        }
        SceneWalk.Pose2D world2D = SceneWalk.compose(parent2D, transform);
        ScenePose3D world3D = ScenePose3D.compose(parent3D, transform3D);
        bindOrRefresh2D(node, world2D.x, world2D.y);
        bindOrRefresh3D(node, world3D);
        for (Node child : node.children) {
            walk(child, world2D, world3D);
        }
    }

    private void hideSubtree(Node node) {
        disposeEmitter2D(node, emitters2D.get(node));
        disposeEmitter3D(node, emitters3D.get(node));
        for (Node child : node.children) {
            hideSubtree(child);
        }
    }

    private void bindOrRefresh2D(Node node, float worldX, float worldY) {
        Transform2D transform = node.get(Transform2D.class);
        Emitter2D component = node.get(Emitter2D.class);
        io.github.worldsmiths.core.particles.Emitter2D handle = emitters2D.get(node);
        String texture = component == null ? null : component.texture;
        boolean eligible =
                transform != null
                        && transform.visible
                        && component != null
                        && component.visible
                        && texture != null
                        && !texture.trim().isEmpty();
        if (!eligible) {
            disposeEmitter2D(node, handle);
            return;
        }
        ParticlePass pass = parsePass(component.pass);
        if (handle == null) {
            handle =
                    particles.createEmitter2D(
                            new Emitter2DConfig()
                                    .texture(texture)
                                    .pass(pass)
                                    .maxParticles(component.maxParticles));
            emitters2D.put(node, handle);
            if (component.emitting) {
                handle.emit();
            }
        } else if (component.emitting) {
            handle.emit();
        } else {
            handle.stop();
        }
        handle.setPosition(worldX * SceneWalk.CELL_SIZE, worldY * SceneWalk.CELL_SIZE);
    }

    private void bindOrRefresh3D(Node node, ScenePose3D world) {
        Transform3D transform = node.get(Transform3D.class);
        Emitter3D component = node.get(Emitter3D.class);
        io.github.worldsmiths.core.particles.Emitter3D handle = emitters3D.get(node);
        String texture = component == null ? null : component.texture;
        boolean eligible =
                transform != null
                        && component != null
                        && transform.visible
                        && component.visible
                        && texture != null
                        && !texture.trim().isEmpty();
        if (!eligible) {
            disposeEmitter3D(node, handle);
            return;
        }
        if (handle == null) {
            Emitter3DConfig config =
                    new Emitter3DConfig()
                            .texture(texture)
                            .pass(ParticlePass.WORLD)
                            .maxParticles(component.maxParticles);
            if (component.billboard) {
                config.billboard();
            }
            handle = particles.createEmitter3D(config);
            emitters3D.put(node, handle);
            if (component.emitting) {
                handle.emit();
            }
        } else if (component.emitting) {
            handle.emit();
        } else {
            handle.stop();
        }
        handle.setPosition(world.x, world.y, world.z);
    }

    private void disposeEmitter2D(
            Node node, io.github.worldsmiths.core.particles.Emitter2D handle) {
        if (handle == null) {
            return;
        }
        handle.dispose();
        emitters2D.remove(node);
    }

    private void disposeEmitter3D(
            Node node, io.github.worldsmiths.core.particles.Emitter3D handle) {
        if (handle == null) {
            return;
        }
        handle.dispose();
        emitters3D.remove(node);
    }

    private static ParticlePass parsePass(String pass) {
        if (pass == null || "WORLD".equals(pass)) {
            return ParticlePass.WORLD;
        }
        if ("OVERLAY".equals(pass)) {
            return ParticlePass.OVERLAY;
        }
        throw new EngineException("Unknown Emitter2D pass: " + pass);
    }

    private void disposeOwnedEmitters() {
        for (io.github.worldsmiths.core.particles.Emitter2D emitter : emitters2D.values()) {
            emitter.dispose();
        }
        emitters2D.clear();
        for (io.github.worldsmiths.core.particles.Emitter3D emitter : emitters3D.values()) {
            emitter.dispose();
        }
        emitters3D.clear();
    }
}
