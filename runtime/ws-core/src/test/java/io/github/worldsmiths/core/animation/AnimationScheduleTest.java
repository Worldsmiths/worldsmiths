package io.github.worldsmiths.core.animation;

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
import io.github.worldsmiths.core.physics.Body2DConfig;
import io.github.worldsmiths.core.physics.BodyMode;
import io.github.worldsmiths.core.physics.FakePhysics;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Frame-order and scene-teardown peers of {@code PhysicsScheduleTest} for animation between physics
 * and particles.
 */
class AnimationScheduleTest {

    private static final String SCENE_A_JSON =
            "{\"schemaVersion\":1,\"name\":\"A\",\"nodes\":[]}";
    private static final String SCENE_B_JSON =
            "{\"schemaVersion\":1,\"name\":\"B\",\"nodes\":[]}";

    @Test
    void runFrameRecordsPhysicsStepBeforeAnimationTickBeforeParticleUpdate() {
        FakeEngineServices services = new FakeEngineServices();
        FakePhysics physics = services.physics();
        FakeAnimation animation = services.animation();
        FakeParticles particles = services.particles();
        particles.putTexture("textures/spark.png");

        physics.createBody2D(
                new Body2DConfig().mode(BodyMode.STATIC).box(10f, 1f).density(1f),
                new Transform2D(0f, 0f));
        animation.tweenTransform2D(new Transform2D(0f, 0f), 1f, 0f, 1f, Ease.LINEAR);
        Emitter2D sparks =
                particles.createEmitter2D(
                        new Emitter2DConfig()
                                .texture("textures/spark.png")
                                .pass(ParticlePass.WORLD));
        sparks.emit();

        physics.clearCommands();
        animation.clearCommands();
        particles.clear();

        services.pipeline().runFrame(new IdleGame(), 1f / 60f);

        FakePhysics.Command step = findFirst(physics.commands(), FakePhysics.Command.Kind.STEP);
        FakeAnimation.Command tick =
                findFirst(animation.commands(), FakeAnimation.Command.Kind.TICK);
        FakeParticles.Command update =
                findFirst(particles.commands(), FakeParticles.Command.Kind.UPDATE);
        assertNotNull(step, "expected physics STEP from runFrame after-update");
        assertNotNull(tick, "expected animation TICK from runFrame after-update");
        assertNotNull(update, "expected particle UPDATE from runFrame after-update");
        assertTrue(
                step.scheduleIndex < tick.scheduleIndex,
                "physics STEP scheduleIndex "
                        + step.scheduleIndex
                        + " must precede animation TICK "
                        + tick.scheduleIndex);
        assertTrue(
                tick.scheduleIndex < update.scheduleIndex,
                "animation TICK scheduleIndex "
                        + tick.scheduleIndex
                        + " must precede particle UPDATE "
                        + update.scheduleIndex);
    }

    @Test
    void sceneSwitchClearsAnimationAndStopsWritebackOnAbandonedTransforms() {
        FakeEngineServices services = new FakeEngineServices();
        FakeAnimation animation = services.animation();
        services.files().putInternal("scenes/a.json", SCENE_A_JSON);
        services.files().putInternal("scenes/b.json", SCENE_B_JSON);
        services.scenes().setRegistry(ComponentRegistries.builtins());
        services.scenes().load("scenes/a.json");

        Transform2D pose = new Transform2D(0f, 0f);
        animation.tweenTransform2D(pose, 10f, 0f, 1f, Ease.LINEAR);

        IdleGame idle = new IdleGame();
        for (int i = 0; i < 15; i++) {
            services.pipeline().runFrame(idle, 1f / 60f);
        }
        float midX = pose.x;
        assertTrue(midX > 0f && midX < 10f, "precondition: mid-tween value");

        animation.clearCommands();
        services.scenes().load("scenes/b.json");

        assertEquals(0, animation.livePlayCount());
        assertNotNull(findFirst(animation.commands(), FakeAnimation.Command.Kind.CLEAR));

        float abandonedX = pose.x;
        assertEquals(midX, abandonedX, 1e-5f);
        for (int i = 0; i < 30; i++) {
            services.pipeline().runFrame(idle, 1f / 60f);
        }
        assertEquals(abandonedX, pose.x, 1e-5f);
    }

    @Test
    void sceneUnloadClearsAnimationLivePlays() {
        FakeEngineServices services = new FakeEngineServices();
        FakeAnimation animation = services.animation();
        services.files().putInternal("scenes/a.json", SCENE_A_JSON);
        services.scenes().setRegistry(ComponentRegistries.builtins());
        services.scenes().load("scenes/a.json");

        animation.tweenTransform2D(new Transform2D(0f, 0f), 5f, 0f, 1f, Ease.LINEAR);
        assertTrue(animation.livePlayCount() > 0);

        animation.clearCommands();
        services.scenes().unload();

        assertEquals(0, animation.livePlayCount());
        assertNotNull(findFirst(animation.commands(), FakeAnimation.Command.Kind.CLEAR));
    }

    @Test
    void additiveUnloadOfSecondRootLeavesBaseAnimationPlays() {
        FakeEngineServices services = new FakeEngineServices();
        FakeAnimation animation = services.animation();

        Transform2D basePose = new Transform2D(0f, 0f);
        Transform2D chunkPose = new Transform2D(0f, 0f);
        Scene chunk = new Scene("chunk").add(new Node("fx").add(chunkPose));

        animation.tweenTransform2D(basePose, 10f, 0f, 1f, Ease.LINEAR);
        animation.tweenTransform2D(chunkPose, 10f, 0f, 1f, Ease.LINEAR);
        assertEquals(2, animation.livePlayCount());

        animation.clearCommands();
        services.scenes().teardownSelective(chunk);

        assertEquals(1, animation.livePlayCount());
        assertEquals(null, findFirst(animation.commands(), FakeAnimation.Command.Kind.CLEAR));

        animation.clearCommands();
        services.scenes().switchTo(new Scene("base"));
        services.scenes().unload();
        assertEquals(0, animation.livePlayCount());
        assertNotNull(findFirst(animation.commands(), FakeAnimation.Command.Kind.CLEAR));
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

    private static FakeAnimation.Command findFirst(
            List<FakeAnimation.Command> commands, FakeAnimation.Command.Kind kind) {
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
