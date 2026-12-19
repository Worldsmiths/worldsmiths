package io.github.worldsmiths.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.particles.Emitter2DConfig;
import io.github.worldsmiths.core.particles.FakeParticles;
import io.github.worldsmiths.core.particles.ParticlePass;
import java.util.List;
import org.junit.jupiter.api.Test;

class SceneParticleBinderTest {

    private static final String TEXTURE = "textures/spark.png";
    private static final String IMPERATIVE_TEXTURE = "textures/imperative.png";

    @Test
    void syncMapsTransform2DCellToEmitterPixels() {
        FakeEngineServices services = new FakeEngineServices();
        FakeParticles particles = services.particles();
        particles.putTexture(TEXTURE);

        Scene scene = sceneWithEmitter2D(1f, 2f, TEXTURE, "WORLD", true, true);
        SceneParticleBinder binder = services.sceneParticleBinder();

        binder.sync(scene);

        FakeParticles.Command setPos =
                findKind(particles.commands(), FakeParticles.Command.Kind.SET_POSITION);
        assertEquals(1f * SceneWalk.CELL_SIZE, setPos.x, 1e-5f);
        assertEquals(2f * SceneWalk.CELL_SIZE, setPos.y, 1e-5f);
        assertEquals(32f, setPos.x, 1e-5f);
        assertEquals(64f, setPos.y, 1e-5f);
    }

    @Test
    void syncUsesComposedParentPoseForNestedEmitter2D() {
        FakeEngineServices services = new FakeEngineServices();
        FakeParticles particles = services.particles();
        particles.putTexture(TEXTURE);

        Transform2D parentTx = new Transform2D(1f, 0f);
        Transform2D childTx = new Transform2D(2f, 0f);
        Emitter2D emitter = new Emitter2D(TEXTURE);
        Node parent =
                new Node("parent")
                        .add(parentTx)
                        .addChild(new Node("sparks").add(childTx).add(emitter));
        Scene scene = new Scene("particles").add(parent);
        SceneParticleBinder binder = services.sceneParticleBinder();

        binder.sync(scene);

        FakeParticles.Command setPos =
                findKind(particles.commands(), FakeParticles.Command.Kind.SET_POSITION);
        assertEquals(96f, setPos.x, 1e-5f);
        assertEquals(0f, setPos.y, 1e-5f);
    }

    @Test
    void syncSkipsNestedEmitter2DWhenAncestorTransformHidden() {
        FakeEngineServices services = new FakeEngineServices();
        FakeParticles particles = services.particles();
        particles.putTexture(TEXTURE);

        Transform2D parentTx = new Transform2D(1f, 0f);
        parentTx.visible = false;
        Transform2D childTx = new Transform2D(2f, 0f);
        Emitter2D emitter = new Emitter2D(TEXTURE);
        Node parent =
                new Node("parent")
                        .add(parentTx)
                        .addChild(new Node("sparks").add(childTx).add(emitter));
        Scene scene = new Scene("particles").add(parent);
        SceneParticleBinder binder = services.sceneParticleBinder();

        binder.sync(scene);

        assertEquals(0, countKind(particles.commands(), FakeParticles.Command.Kind.CREATE_EMITTER_2D));
    }

    @Test
    void syncUsesComposedParentRotationForNestedEmitter2D() {
        FakeEngineServices services = new FakeEngineServices();
        FakeParticles particles = services.particles();
        particles.putTexture(TEXTURE);

        Transform2D parentTx = new Transform2D(0f, 0f);
        parentTx.rotation = 90f;
        Transform2D childTx = new Transform2D(2f, 0f);
        Emitter2D emitter = new Emitter2D(TEXTURE);
        Node parent =
                new Node("parent")
                        .add(parentTx)
                        .addChild(new Node("sparks").add(childTx).add(emitter));
        Scene scene = new Scene("particles").add(parent);
        SceneParticleBinder binder = services.sceneParticleBinder();

        binder.sync(scene);

        FakeParticles.Command setPos =
                findKind(particles.commands(), FakeParticles.Command.Kind.SET_POSITION);
        assertEquals(0f, setPos.x, 1e-4f);
        assertEquals(2f * SceneWalk.CELL_SIZE, setPos.y, 1e-4f);
    }

    @Test
    void syncFailsClosedOnUnknownPassAndLeavesNoLiveEmitter() {
        FakeEngineServices services = new FakeEngineServices();
        FakeParticles particles = services.particles();
        particles.putTexture(TEXTURE);

        Scene scene = sceneWithEmitter2D(0f, 0f, TEXTURE, "HUD", true, true);
        SceneParticleBinder binder = services.sceneParticleBinder();

        assertThrows(EngineException.class, () -> binder.sync(scene));

        assertEquals(0, countKind(particles.commands(), FakeParticles.Command.Kind.CREATE_EMITTER_2D));
        assertEquals(0, countKind(particles.commands(), FakeParticles.Command.Kind.CREATE_EMITTER_3D));
        // Cap still free — binder left no live handle for the bad node.
        particles.createEmitter2D(new Emitter2DConfig().texture(TEXTURE).pass(ParticlePass.WORLD));
        assertEquals(1, countKind(particles.commands(), FakeParticles.Command.Kind.CREATE_EMITTER_2D));
    }

    @Test
    void syncSkipsInvisibleEmitter2DWithoutCreate() {
        FakeEngineServices services = new FakeEngineServices();
        FakeParticles particles = services.particles();
        particles.putTexture(TEXTURE);

        Scene scene = sceneWithEmitter2D(1f, 2f, TEXTURE, "WORLD", true, false);
        SceneParticleBinder binder = services.sceneParticleBinder();

        binder.sync(scene);

        assertEquals(0, countKind(particles.commands(), FakeParticles.Command.Kind.CREATE_EMITTER_2D));
    }

    @Test
    void syncDisposesEmitter2DWhenVisibleBecomesFalse() {
        FakeEngineServices services = new FakeEngineServices();
        FakeParticles particles = services.particles();
        particles.putTexture(TEXTURE);

        Transform2D transform = new Transform2D(1f, 2f);
        Emitter2D emitter = new Emitter2D(TEXTURE);
        emitter.emitting = true;
        emitter.visible = true;
        Scene scene = new Scene("particles").add(new Node("sparks").add(transform).add(emitter));
        SceneParticleBinder binder = services.sceneParticleBinder();

        binder.sync(scene);
        assertEquals(1, countKind(particles.commands(), FakeParticles.Command.Kind.CREATE_EMITTER_2D));
        particles.clear();

        emitter.visible = false;
        binder.sync(scene);

        assertTrue(containsKind(particles.commands(), FakeParticles.Command.Kind.DIE));
        assertTrue(containsKind(particles.commands(), FakeParticles.Command.Kind.DISPOSE));
        particles.clear();
        particles.drawWorld();
        assertEquals(0, countKind(particles.commands(), FakeParticles.Command.Kind.DRAW_WORLD));

        particles.clear();
        binder.sync(scene);
        assertEquals(0, countKind(particles.commands(), FakeParticles.Command.Kind.CREATE_EMITTER_2D));
    }

    @Test
    void syncUsesComposedParentPoseForNestedEmitter3D() {
        FakeEngineServices services = new FakeEngineServices();
        FakeParticles particles = services.particles();
        particles.putTexture(TEXTURE);

        Transform3D parentTx = new Transform3D(1f, 0f, 0f);
        Transform3D childTx = new Transform3D(2f, 0.5f, 0.25f);
        Emitter3D emitter = new Emitter3D(TEXTURE);
        Node parent = new Node("parent").add(parentTx);
        parent.children.add(new Node("smoke").add(childTx).add(emitter));
        Scene scene = new Scene("particles").add(parent);
        SceneParticleBinder binder = services.sceneParticleBinder();

        binder.sync(scene);

        FakeParticles.Command setPos =
                findKind(particles.commands(), FakeParticles.Command.Kind.SET_POSITION);
        assertEquals(3f, setPos.x, 1e-5f);
        assertEquals(0.5f, setPos.y, 1e-5f);
        assertEquals(0.25f, setPos.z, 1e-5f);
    }

    @Test
    void hiddenParentTransform3DSkipsChildEmitter() {
        FakeEngineServices services = new FakeEngineServices();
        FakeParticles particles = services.particles();
        particles.putTexture(TEXTURE);

        Transform3D parentTx = new Transform3D(1f, 0f, 0f);
        parentTx.visible = false;
        Node parent = new Node("parent").add(parentTx);
        parent.children.add(
                new Node("smoke").add(new Transform3D(2f, 0f, 0f)).add(new Emitter3D(TEXTURE)));
        Scene scene = new Scene("particles").add(parent);
        SceneParticleBinder binder = services.sceneParticleBinder();

        binder.sync(scene);

        assertEquals(0, countKind(particles.commands(), FakeParticles.Command.Kind.CREATE_EMITTER_3D));
    }

    @Test
    void syncSkipsInvisibleEmitter3DWithoutCreate() {
        FakeEngineServices services = new FakeEngineServices();
        FakeParticles particles = services.particles();
        particles.putTexture(TEXTURE);

        Scene scene = sceneWithEmitter3D(0.5f, 0.25f, 1f, TEXTURE, true, false, true);
        SceneParticleBinder binder = services.sceneParticleBinder();

        binder.sync(scene);

        assertEquals(0, countKind(particles.commands(), FakeParticles.Command.Kind.CREATE_EMITTER_3D));
    }

    @Test
    void syncDisposesEmitter3DWhenVisibleBecomesFalse() {
        FakeEngineServices services = new FakeEngineServices();
        FakeParticles particles = services.particles();
        particles.putTexture(TEXTURE);

        Transform3D transform = new Transform3D(0.5f, 0.25f, 1f);
        Emitter3D emitter = new Emitter3D(TEXTURE);
        emitter.emitting = true;
        emitter.visible = true;
        Scene scene = new Scene("particles").add(new Node("smoke").add(transform).add(emitter));
        SceneParticleBinder binder = services.sceneParticleBinder();

        binder.sync(scene);
        assertEquals(1, countKind(particles.commands(), FakeParticles.Command.Kind.CREATE_EMITTER_3D));
        particles.clear();

        emitter.visible = false;
        binder.sync(scene);

        assertTrue(containsKind(particles.commands(), FakeParticles.Command.Kind.DIE));
        assertTrue(containsKind(particles.commands(), FakeParticles.Command.Kind.DISPOSE));
        particles.clear();
        particles.drawWorld();
        assertEquals(0, countKind(particles.commands(), FakeParticles.Command.Kind.DRAW_3D));

        particles.clear();
        binder.sync(scene);
        assertEquals(0, countKind(particles.commands(), FakeParticles.Command.Kind.CREATE_EMITTER_3D));
    }

    @Test
    void syncSkipsInvisibleTransform3DWithoutCreate() {
        FakeEngineServices services = new FakeEngineServices();
        FakeParticles particles = services.particles();
        particles.putTexture(TEXTURE);

        Transform3D transform = new Transform3D(0.5f, 0.25f, 1f);
        transform.visible = false;
        Emitter3D emitter = new Emitter3D(TEXTURE);
        Scene scene = new Scene("particles").add(new Node("fx").add(transform).add(emitter));
        SceneParticleBinder binder = services.sceneParticleBinder();

        binder.sync(scene);

        assertEquals(0, countKind(particles.commands(), FakeParticles.Command.Kind.CREATE_EMITTER_3D));
    }

    @Test
    void syncDisposesEmitter3DWhenTransformVisibleBecomesFalse() {
        FakeEngineServices services = new FakeEngineServices();
        FakeParticles particles = services.particles();
        particles.putTexture(TEXTURE);

        Transform3D transform = new Transform3D(0.5f, 0.25f, 1f);
        transform.visible = true;
        Emitter3D emitter = new Emitter3D(TEXTURE);
        emitter.emitting = true;
        emitter.visible = true;
        Scene scene = new Scene("particles").add(new Node("smoke").add(transform).add(emitter));
        SceneParticleBinder binder = services.sceneParticleBinder();

        binder.sync(scene);
        assertEquals(1, countKind(particles.commands(), FakeParticles.Command.Kind.CREATE_EMITTER_3D));
        particles.clear();

        transform.visible = false;
        binder.sync(scene);

        assertTrue(containsKind(particles.commands(), FakeParticles.Command.Kind.DIE));
        assertTrue(containsKind(particles.commands(), FakeParticles.Command.Kind.DISPOSE));
        particles.clear();
        particles.drawWorld();
        assertEquals(0, countKind(particles.commands(), FakeParticles.Command.Kind.DRAW_3D));

        particles.clear();
        binder.sync(scene);
        assertEquals(0, countKind(particles.commands(), FakeParticles.Command.Kind.CREATE_EMITTER_3D));
    }

    @Test
    void subsequentSyncDoesNotReCreate() {
        FakeEngineServices services = new FakeEngineServices();
        FakeParticles particles = services.particles();
        particles.putTexture(TEXTURE);

        Transform2D transform = new Transform2D(1f, 2f);
        Emitter2D emitter = new Emitter2D(TEXTURE);
        Scene scene = new Scene("particles").add(new Node("sparks").add(transform).add(emitter));
        SceneParticleBinder binder = services.sceneParticleBinder();
        binder.sync(scene);
        assertEquals(1, countKind(particles.commands(), FakeParticles.Command.Kind.CREATE_EMITTER_2D));
        particles.clear();

        transform.x = 3f;
        transform.y = 4f;
        binder.sync(scene);

        assertEquals(0, countKind(particles.commands(), FakeParticles.Command.Kind.CREATE_EMITTER_2D));
        FakeParticles.Command setPos =
                findKind(particles.commands(), FakeParticles.Command.Kind.SET_POSITION);
        assertEquals(3f * SceneWalk.CELL_SIZE, setPos.x, 1e-5f);
        assertEquals(4f * SceneWalk.CELL_SIZE, setPos.y, 1e-5f);
    }

    @Test
    void sceneReplaceDisposesBinderOwnedOnlyImperativeSurvives() {
        FakeEngineServices services = new FakeEngineServices();
        FakeParticles particles = services.particles();
        particles.putTexture(TEXTURE);
        particles.putTexture(IMPERATIVE_TEXTURE);

        io.github.worldsmiths.core.particles.Emitter2D imperative =
                particles.createEmitter2D(
                        new Emitter2DConfig()
                                .texture(IMPERATIVE_TEXTURE)
                                .pass(ParticlePass.WORLD)
                                .maxParticles(8));
        imperative.emit();

        Scene sceneA = sceneWithEmitter2D(1f, 2f, TEXTURE, "WORLD", true, true);
        services.scenes().switchTo(sceneA);
        SceneParticleBinder binder = services.sceneParticleBinder();
        binder.sync(services.scenes().current());
        assertEquals(2, countKind(particles.commands(), FakeParticles.Command.Kind.CREATE_EMITTER_2D));

        particles.clear();
        services.scenes().switchTo(sceneWithEmitter2D(0f, 0f, TEXTURE, "WORLD", true, true));

        assertTrue(containsKind(particles.commands(), FakeParticles.Command.Kind.DIE));
        assertTrue(containsKind(particles.commands(), FakeParticles.Command.Kind.DISPOSE));
        assertEquals(1, countKind(particles.commands(), FakeParticles.Command.Kind.DISPOSE));
        // Imperative still live: draw still records it after scene-owned dispose.
        particles.clear();
        particles.drawWorld();
        assertEquals(1, countKind(particles.commands(), FakeParticles.Command.Kind.DRAW_WORLD));
        assertEquals(IMPERATIVE_TEXTURE, particles.commands().get(0).path);
    }

    @Test
    void multiRootSyncDoesNotDisposeBaseWhenSecondRootBinds() {
        FakeEngineServices services = new FakeEngineServices();
        FakeParticles particles = services.particles();
        String baseTexture = "textures/base.png";
        String chunkTexture = "textures/chunk.png";
        particles.putTexture(baseTexture);
        particles.putTexture(chunkTexture);

        Scene base = sceneWithEmitter2D(0f, 0f, baseTexture, "WORLD", true, true);
        Scene chunk = sceneWithEmitter2D(1f, 0f, chunkTexture, "WORLD", true, true);
        FakeScenes scenes = services.scenes();
        scenes.switchTo(base);
        SceneParticleBinder binder = services.sceneParticleBinder();
        binder.syncAll(scenes.roots());
        assertEquals(1, countKind(particles.commands(), FakeParticles.Command.Kind.CREATE_EMITTER_2D));
        particles.clear();

        scenes.registerLiveRoot(chunk);
        binder.syncAll(scenes.roots());

        assertFalse(containsKind(particles.commands(), FakeParticles.Command.Kind.DISPOSE));
        assertFalse(containsKind(particles.commands(), FakeParticles.Command.Kind.DIE));
        assertEquals(1, countKind(particles.commands(), FakeParticles.Command.Kind.CREATE_EMITTER_2D));
    }

    @Test
    void additiveUnloadOfSecondRootLeavesBaseEmitters() {
        FakeEngineServices services = new FakeEngineServices();
        FakeParticles particles = services.particles();
        String baseTexture = "textures/base.png";
        String chunkTexture = "textures/chunk.png";
        particles.putTexture(baseTexture);
        particles.putTexture(chunkTexture);

        Scene base = sceneWithEmitter2D(0f, 0f, baseTexture, "WORLD", true, true);
        Scene chunk = sceneWithEmitter2D(1f, 0f, chunkTexture, "WORLD", true, true);
        SceneParticleBinder binder = services.sceneParticleBinder();
        binder.sync(base);
        binder.syncRetained(chunk);
        assertEquals(2, countKind(particles.commands(), FakeParticles.Command.Kind.CREATE_EMITTER_2D));
        particles.clear();

        services.scenes().teardownSelective(chunk);

        assertEquals(1, countKind(particles.commands(), FakeParticles.Command.Kind.DISPOSE));
        particles.clear();
        particles.drawWorld();
        assertEquals(1, countKind(particles.commands(), FakeParticles.Command.Kind.DRAW_WORLD));
        assertEquals(baseTexture, particles.commands().get(0).path);

        particles.clear();
        binder.sync(base);
        assertEquals(0, countKind(particles.commands(), FakeParticles.Command.Kind.CREATE_EMITTER_2D));
    }

    @Test
    void releaseDisposesBinderOwnedOnlyImperativeSurvives() {
        FakeEngineServices services = new FakeEngineServices();
        FakeParticles particles = services.particles();
        particles.putTexture(TEXTURE);
        particles.putTexture(IMPERATIVE_TEXTURE);

        io.github.worldsmiths.core.particles.Emitter2D imperative =
                particles.createEmitter2D(
                        new Emitter2DConfig()
                                .texture(IMPERATIVE_TEXTURE)
                                .pass(ParticlePass.WORLD)
                                .maxParticles(8));
        imperative.emit();

        SceneParticleBinder binder = services.sceneParticleBinder();
        binder.sync(sceneWithEmitter2D(1f, 2f, TEXTURE, "WORLD", true, true));
        particles.clear();

        binder.release();

        assertTrue(containsKind(particles.commands(), FakeParticles.Command.Kind.DISPOSE));
        assertEquals(1, countKind(particles.commands(), FakeParticles.Command.Kind.DISPOSE));
        particles.clear();
        particles.drawWorld();
        assertEquals(1, countKind(particles.commands(), FakeParticles.Command.Kind.DRAW_WORLD));
        assertEquals(IMPERATIVE_TEXTURE, particles.commands().get(0).path);
    }

    @Test
    void syncEmitsWhenEmittingTrue() {
        FakeEngineServices services = new FakeEngineServices();
        FakeParticles particles = services.particles();
        particles.putTexture(TEXTURE);

        SceneParticleBinder binder = services.sceneParticleBinder();
        binder.sync(sceneWithEmitter2D(0f, 0f, TEXTURE, "WORLD", true, true));

        assertTrue(containsKind(particles.commands(), FakeParticles.Command.Kind.EMIT));
    }

    @Test
    void authorReachableBinderSurfaceIsSealed() throws Exception {
        java.lang.reflect.Constructor<?>[] ctors = SceneParticleBinder.class.getDeclaredConstructors();
        assertEquals(1, ctors.length);
        assertFalse(
                java.lang.reflect.Modifier.isPublic(ctors[0].getModifiers()),
                "SceneParticleBinder ctor must not be public author surface");
        for (java.lang.reflect.Method method : SceneParticleBinder.class.getDeclaredMethods()) {
            String name = method.getName();
            if ("forBag".equals(name)
                    || "sync".equals(name)
                    || "syncRetained".equals(name)
                    || "syncAll".equals(name)
                    || "release".equals(name)
                    || "releaseLeaving".equals(name)) {
                assertFalse(
                        java.lang.reflect.Modifier.isPublic(method.getModifiers()),
                        name + " must not be public author surface");
            }
        }
        java.lang.reflect.Method fakeBinder =
                FakeEngineServices.class.getDeclaredMethod("sceneParticleBinder");
        assertFalse(
                java.lang.reflect.Modifier.isPublic(fakeBinder.getModifiers()),
                "FakeEngineServices.sceneParticleBinder must not be public author surface");
    }

    private static Scene sceneWithEmitter2D(
            float cellX,
            float cellY,
            String texture,
            String pass,
            boolean emitting,
            boolean visible) {
        Transform2D transform = new Transform2D(cellX, cellY);
        Emitter2D emitter = new Emitter2D(texture);
        emitter.pass = pass;
        emitter.emitting = emitting;
        emitter.visible = visible;
        return new Scene("particles").add(new Node("sparks").add(transform).add(emitter));
    }

    private static Scene sceneWithEmitter3D(
            float x,
            float y,
            float z,
            String texture,
            boolean emitting,
            boolean visible,
            boolean transformVisible) {
        Transform3D transform = new Transform3D(x, y, z);
        transform.visible = transformVisible;
        Emitter3D emitter = new Emitter3D(texture);
        emitter.emitting = emitting;
        emitter.visible = visible;
        return new Scene("particles").add(new Node("smoke").add(transform).add(emitter));
    }

    private static boolean containsKind(
            List<FakeParticles.Command> commands, FakeParticles.Command.Kind kind) {
        return countKind(commands, kind) > 0;
    }

    private static int countKind(
            List<FakeParticles.Command> commands, FakeParticles.Command.Kind kind) {
        int count = 0;
        for (FakeParticles.Command command : commands) {
            if (command.kind == kind) {
                count++;
            }
        }
        return count;
    }

    private static FakeParticles.Command findKind(
            List<FakeParticles.Command> commands, FakeParticles.Command.Kind kind) {
        for (FakeParticles.Command command : commands) {
            if (command.kind == kind) {
                return command;
            }
        }
        throw new AssertionError("missing command kind " + kind);
    }
}
