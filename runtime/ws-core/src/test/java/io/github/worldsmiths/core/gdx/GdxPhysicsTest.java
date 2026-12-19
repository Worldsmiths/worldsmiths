package io.github.worldsmiths.core.gdx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.Transform2D;
import io.github.worldsmiths.core.physics.Body2D;
import io.github.worldsmiths.core.physics.Body2DConfig;
import io.github.worldsmiths.core.physics.BodyMode;
import io.github.worldsmiths.core.physics.Physics;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/**
 * Headless {@link GdxPhysics} coverage via injectable Box2D stubs — default CI must not construct
 * or step a real {@code com.badlogic.gdx.physics.box2d.World}.
 */
class GdxPhysicsTest {

    @AfterEach
    void clearDisposeProbes() {
        GdxPhysics.disposeOrderProbe = null;
        GdxTextures.disposeOrderProbe = null;
        GdxParticles.disposeOrderProbe = null;
    }

    @Test
    void createBody2DNullTransformFailsClosedWithoutStickyBody() {
        RecordingBox2dSim sim = new RecordingBox2dSim();
        GdxPhysics physics = new GdxPhysics(sim);

        EngineException thrown =
                assertThrows(
                        EngineException.class,
                        () ->
                                physics.createBody2D(
                                        new Body2DConfig().mode(BodyMode.DYNAMIC).box(1f, 1f),
                                        null));
        assertTrue(thrown.getMessage().toLowerCase().contains("transform"));
        assertEquals(0, sim.liveBodyCount());
        assertEquals(0, physics.liveBodyCount());
    }

    @Test
    void createBody2DInvalidBoxFailsClosedWithoutStickyBody() {
        RecordingBox2dSim sim = new RecordingBox2dSim();
        GdxPhysics physics = new GdxPhysics(sim);
        Transform2D pose = new Transform2D(0f, 2f);

        EngineException thrown =
                assertThrows(
                        EngineException.class,
                        () ->
                                physics.createBody2D(
                                        new Body2DConfig().mode(BodyMode.DYNAMIC).box(0f, 1f),
                                        pose));
        assertTrue(thrown.getMessage().toLowerCase().contains("box"));
        assertEquals(0, sim.liveBodyCount());
        assertEquals(0, physics.liveBodyCount());
    }

    @Test
    void clearAndDisposeAreIdempotentWithoutWorldStep() {
        RecordingBox2dSim sim = new RecordingBox2dSim();
        GdxPhysics physics = new GdxPhysics(sim);
        Transform2D pose = new Transform2D(1f, 3f);
        Body2D body =
                physics.createBody2D(
                        new Body2DConfig().mode(BodyMode.DYNAMIC).box(1f, 1f).density(1f), pose);
        assertEquals(1, physics.liveBodyCount());

        physics.clear();
        physics.clear();
        assertEquals(0, physics.liveBodyCount());
        assertEquals(0, sim.liveBodyCount());
        assertEquals(0, sim.stepCount());

        body.dispose();
        body.dispose();

        physics.dispose();
        physics.dispose();
        assertEquals(1, sim.disposeCount());
        assertEquals(0, sim.stepCount());
    }

    @Test
    void dynamicStepWritesBoundTransformFromSim() {
        RecordingBox2dSim sim = new RecordingBox2dSim();
        GdxPhysics physics = new GdxPhysics(sim);
        Transform2D pose = new Transform2D(0f, 5f);
        physics.createBody2D(
                new Body2DConfig().mode(BodyMode.DYNAMIC).box(1f, 1f).density(1f), pose);

        physics.step(Physics.FIXED_DT);

        assertEquals(1, sim.stepCount());
        assertTrue(pose.y < 5f, "DYNAMIC writeback should move pose from sim after step");
    }

    @Test
    void dynamicWritebackPublishesQuarterTurnAsNinetyDegrees() {
        RecordingBox2dSim sim = new RecordingBox2dSim();
        GdxPhysics physics = new GdxPhysics(sim);
        Transform2D pose = new Transform2D(0f, 5f);
        physics.createBody2D(
                new Body2DConfig().mode(BodyMode.DYNAMIC).box(1f, 1f).density(1f), pose);
        GdxPhysics.SimBody nativeBody = sim.bodyAt(0);
        float quarterTurnRadians = (float) (Math.PI / 2.0);
        nativeBody.setTransform(nativeBody.xMeters(), nativeBody.yMeters(), quarterTurnRadians);

        physics.step(Physics.FIXED_DT);

        assertEquals(90f, pose.rotation, 1e-4f);
        assertEquals(quarterTurnRadians, nativeBody.angleRadians(), 1e-5f);
    }

    @Test
    void createConvertsTransformDegreesToBox2dRadians() {
        RecordingBox2dSim sim = new RecordingBox2dSim();
        GdxPhysics physics = new GdxPhysics(sim);
        Transform2D pose = new Transform2D(0f, 0f);
        pose.rotation = 90f;
        physics.createBody2D(
                new Body2DConfig().mode(BodyMode.DYNAMIC).box(1f, 1f).density(1f), pose);

        assertEquals((float) (Math.PI / 2.0), sim.bodyAt(0).angleRadians(), 1e-5f);
        assertEquals(90f, pose.rotation, 1e-4f);
    }

    @Test
    void staticStepSendsTransformDegreesAsBox2dRadians() {
        RecordingBox2dSim sim = new RecordingBox2dSim();
        GdxPhysics physics = new GdxPhysics(sim);
        Transform2D pose = new Transform2D(2f, 0f);
        physics.createBody2D(
                new Body2DConfig().mode(BodyMode.STATIC).box(4f, 1f).density(1f), pose);
        GdxPhysics.SimBody nativeBody = sim.bodyAt(0);

        pose.rotation = 90f;
        physics.step(Physics.FIXED_DT);

        assertEquals((float) (Math.PI / 2.0), nativeBody.angleRadians(), 1e-5f);
        assertEquals(90f, pose.rotation, 1e-4f);
        assertEquals(2f, pose.x, 1e-5f);
        assertEquals(0f, pose.y, 1e-5f);
    }

    @Test
    void staticStepSyncsSimPoseFromTransform() {
        RecordingBox2dSim sim = new RecordingBox2dSim();
        GdxPhysics physics = new GdxPhysics(sim);
        Transform2D pose = new Transform2D(2f, 0f);
        physics.createBody2D(
                new Body2DConfig().mode(BodyMode.STATIC).box(4f, 1f).density(1f), pose);
        GdxPhysics.SimBody nativeBody = sim.bodyAt(0);

        pose.x = 8f;
        physics.step(Physics.FIXED_DT);

        assertEquals(8f, nativeBody.xMeters(), 1e-5f);
        assertEquals(0f, nativeBody.yMeters(), 1e-5f);
        assertEquals(8f, pose.x, 1e-5f);
        assertEquals(0f, pose.y, 1e-5f);
    }

    @Test
    void inContactWithUsesPortableSimContacts() {
        RecordingBox2dSim sim = new RecordingBox2dSim();
        GdxPhysics physics = new GdxPhysics(sim);
        Body2D a =
                physics.createBody2D(
                        new Body2DConfig().mode(BodyMode.DYNAMIC).box(1f, 1f),
                        new Transform2D(0f, 0f));
        Body2D b =
                physics.createBody2D(
                        new Body2DConfig().mode(BodyMode.DYNAMIC).box(1f, 1f),
                        new Transform2D(0.5f, 0f));

        assertFalse(a.inContactWith(b));
        sim.setTouching(sim.bodyAt(0), sim.bodyAt(1), true);
        assertTrue(a.inContactWith(b));
        assertTrue(b.inContactWith(a));
    }

    @Test
    void disposeTexturesReleasesPhysicsWorld() {
        List<String> order = new ArrayList<String>();
        GdxPhysics.disposeOrderProbe = order;
        GdxTextures.disposeOrderProbe = order;

        RecordingBox2dSim sim = new RecordingBox2dSim();
        GdxPhysics physics = new GdxPhysics(sim);
        GdxTextures textures =
                new GdxTextures(
                        new GdxTextures.TextureOpener() {
                            @Override
                            public GdxTextures.LoadedTexture open(String path) {
                                return null;
                            }
                        });
        GdxAssets assets = new GdxAssets(textures);
        EngineServices bag = GdxEngineServices.bagForAssetsTest(textures, assets, null, physics);

        GdxEngineServices.disposeTextures(bag);

        assertEquals(Arrays.asList("physics", "textures"), order);
        assertEquals(1, sim.disposeCount());
        assertSame(physics, bag.physics());
    }
}
