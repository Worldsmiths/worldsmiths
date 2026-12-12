package io.github.worldsmiths.core.physics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.ComponentRegistries;
import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.Node;
import io.github.worldsmiths.core.Scene;
import io.github.worldsmiths.core.Transform2D;
import io.github.worldsmiths.core.WorldsmithsGame;
import io.github.worldsmiths.core.particles.Emitter2D;
import io.github.worldsmiths.core.particles.Emitter2DConfig;
import io.github.worldsmiths.core.particles.FakeParticles;
import io.github.worldsmiths.core.particles.ParticlePass;
import java.util.List;
import org.junit.jupiter.api.Test;

class PhysicsScheduleTest {

    private static final String SCENE_A_JSON =
            "{\"schemaVersion\":1,\"name\":\"A\",\"nodes\":[]}";
    private static final String SCENE_B_JSON =
            "{\"schemaVersion\":1,\"name\":\"B\",\"nodes\":[]}";

    @Test
    void runFrameRecordsPhysicsStepBeforeParticleUpdateByScheduleIndex() {
        FakeEngineServices services = new FakeEngineServices();
        FakePhysics physics = services.physics();
        FakeParticles particles = services.particles();
        particles.putTexture("textures/spark.png");

        physics.createBody2D(
                new Body2DConfig().mode(BodyMode.STATIC).box(10f, 1f).density(1f),
                new Transform2D(0f, 0f));
        Emitter2D sparks =
                particles.createEmitter2D(
                        new Emitter2DConfig()
                                .texture("textures/spark.png")
                                .pass(ParticlePass.WORLD));
        sparks.emit();

        physics.clearCommands();
        particles.clear();

        services.pipeline().runFrame(new IdleGame(), 1f / 60f);

        FakePhysics.Command step = findFirst(physics.commands(), FakePhysics.Command.Kind.STEP);
        FakeParticles.Command update =
                findFirst(particles.commands(), FakeParticles.Command.Kind.UPDATE);
        assertNotNull(step, "expected physics STEP from runFrame after-update");
        assertNotNull(update, "expected particle UPDATE from runFrame after-update");
        assertTrue(
                step.scheduleIndex < update.scheduleIndex,
                "physics STEP scheduleIndex "
                        + step.scheduleIndex
                        + " must precede particle UPDATE "
                        + update.scheduleIndex);
    }

    @Test
    void sceneSwitchClearsPhysicsAndStopsWritebackOnAbandonedTransforms() {
        FakeEngineServices services = new FakeEngineServices();
        FakePhysics physics = services.physics();
        services.files().putInternal("scenes/a.json", SCENE_A_JSON);
        services.files().putInternal("scenes/b.json", SCENE_B_JSON);
        services.scenes().setRegistry(ComponentRegistries.builtins());
        services.scenes().load("scenes/a.json");

        Transform2D cratePose = new Transform2D(0f, 5f);
        Body2D crate =
                physics.createBody2D(
                        new Body2DConfig().mode(BodyMode.DYNAMIC).box(1f, 1f).density(1f),
                        cratePose);
        physics.createBody2D(
                new Body2DConfig().mode(BodyMode.STATIC).box(20f, 1f).density(1f),
                new Transform2D(0f, 0f));
        assertEquals(2, physics.liveBodyCount());

        services.pipeline().runFrame(new IdleGame(), 1f / 60f);
        float yAfterFirstStep = cratePose.y;
        assertTrue(yAfterFirstStep < 5f, "precondition: live body received writeback");

        physics.clearCommands();
        services.scenes().load("scenes/b.json");

        assertEquals(0, physics.liveBodyCount());
        assertNotNull(findFirst(physics.commands(), FakePhysics.Command.Kind.CLEAR));

        float abandonedY = cratePose.y;
        services.pipeline().runFrame(new IdleGame(), 1f / 60f);
        assertEquals(abandonedY, cratePose.y, 1e-5f);

        physics.clear();
        physics.clear();
        crate.dispose();
        crate.dispose();
        assertEquals(0, physics.liveBodyCount());
    }

    @Test
    void sceneUnloadClearsPhysicsWorld() {
        FakeEngineServices services = new FakeEngineServices();
        FakePhysics physics = services.physics();
        services.files().putInternal("scenes/a.json", SCENE_A_JSON);
        services.scenes().setRegistry(ComponentRegistries.builtins());
        services.scenes().load("scenes/a.json");

        physics.createBody2D(
                new Body2DConfig().mode(BodyMode.DYNAMIC).box(1f, 1f).density(1f),
                new Transform2D(0f, 3f));
        assertEquals(1, physics.liveBodyCount());

        physics.clearCommands();
        services.scenes().unload();

        assertEquals(0, physics.liveBodyCount());
        assertNotNull(findFirst(physics.commands(), FakePhysics.Command.Kind.CLEAR));
    }

    @Test
    void switchToAlsoClearsPhysicsWorld() {
        FakeEngineServices services = new FakeEngineServices();
        FakePhysics physics = services.physics();
        services.scenes().switchTo(new Scene("A"));

        physics.createBody2D(
                new Body2DConfig().mode(BodyMode.DYNAMIC).box(1f, 1f).density(1f),
                new Transform2D(0f, 3f));
        assertEquals(1, physics.liveBodyCount());

        physics.clearCommands();
        services.scenes().switchTo(new Scene("B"));

        assertEquals(0, physics.liveBodyCount());
        assertNotNull(findFirst(physics.commands(), FakePhysics.Command.Kind.CLEAR));
    }

    @Test
    void additiveUnloadOfSecondRootLeavesBasePhysicsBodies() {
        FakeEngineServices services = new FakeEngineServices();
        FakePhysics physics = services.physics();

        Transform2D basePose = new Transform2D(0f, 5f);
        Transform2D chunkPose = new Transform2D(2f, 5f);
        Scene base = new Scene("base").add(new Node("crate").add(basePose));
        Scene chunk = new Scene("chunk").add(new Node("debris").add(chunkPose));

        physics.createBody2D(
                new Body2DConfig().mode(BodyMode.DYNAMIC).box(1f, 1f).density(1f), basePose);
        physics.createBody2D(
                new Body2DConfig().mode(BodyMode.DYNAMIC).box(1f, 1f).density(1f), chunkPose);
        assertEquals(2, physics.liveBodyCount());

        physics.clearCommands();
        services.scenes().teardownSelective(chunk);

        assertEquals(1, physics.liveBodyCount());
        assertEquals(null, findFirst(physics.commands(), FakePhysics.Command.Kind.CLEAR));
        assertNotNull(findFirst(physics.commands(), FakePhysics.Command.Kind.DISPOSE));

        physics.clearCommands();
        services.scenes().switchTo(base);
        services.scenes().unload();
        assertEquals(0, physics.liveBodyCount());
        assertNotNull(findFirst(physics.commands(), FakePhysics.Command.Kind.CLEAR));
    }

    private static FakePhysics.Command findFirst(
            List<FakePhysics.Command> commands, FakePhysics.Command.Kind kind) {
        for (int i = 0; i < commands.size(); i++) {
            if (commands.get(i).kind == kind) {
                return commands.get(i);
            }
        }
        return null;
    }

    private static FakeParticles.Command findFirst(
            List<FakeParticles.Command> commands, FakeParticles.Command.Kind kind) {
        for (int i = 0; i < commands.size(); i++) {
            if (commands.get(i).kind == kind) {
                return commands.get(i);
            }
        }
        return null;
    }

    private static final class IdleGame implements WorldsmithsGame {
        @Override
        public void create(EngineServices services) {}

        @Override
        public void update(float delta) {}

        @Override
        public void render() {}
    }
}
