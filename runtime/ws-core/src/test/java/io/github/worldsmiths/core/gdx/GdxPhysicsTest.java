package io.github.worldsmiths.core.gdx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.Area2D;
import io.github.worldsmiths.core.CharacterBody2D;
import io.github.worldsmiths.core.CollisionShape2D;
import io.github.worldsmiths.core.CollisionShapeKind;
import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.Node;
import io.github.worldsmiths.core.Scene;
import io.github.worldsmiths.core.ScenePhysicsBagSupport;
import io.github.worldsmiths.core.Transform2D;
import io.github.worldsmiths.core.physics.Body2D;
import io.github.worldsmiths.core.physics.Body2DConfig;
import io.github.worldsmiths.core.physics.BodyMode;
import io.github.worldsmiths.core.physics.Physics;
import io.github.worldsmiths.core.physics.RayHit2D;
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

        EngineException noMode =
                assertThrows(
                        EngineException.class,
                        () -> physics.createBody2D(new Body2DConfig().box(1f, 1f), pose));
        assertTrue(noMode.getMessage().toLowerCase().contains("mode"));

        EngineException badCircle =
                assertThrows(
                        EngineException.class,
                        () ->
                                physics.createBody2D(
                                        new Body2DConfig().mode(BodyMode.DYNAMIC).circle(0f), pose));
        assertTrue(badCircle.getMessage().toLowerCase().contains("circle"));

        EngineException nullTransform =
                assertThrows(
                        EngineException.class,
                        () ->
                                physics.createBody2D(
                                        new Body2DConfig().mode(BodyMode.KINEMATIC).box(1f, 1f),
                                        null));
        assertTrue(nullTransform.getMessage().toLowerCase().contains("transform"));

        assertEquals(0, sim.liveBodyCount());
        assertEquals(0, physics.liveBodyCount());
        physics.dispose();
    }

    @Test
    void createBody2DWithLayerSixteenThrowsAndLeavesLiveCountUnchanged() {
        RecordingBox2dSim sim = new RecordingBox2dSim();
        GdxPhysics physics = new GdxPhysics(sim);
        physics.createBody2D(
                new Body2DConfig().mode(BodyMode.STATIC).box(1f, 1f).density(1f),
                new Transform2D(0f, 2f));
        int liveBefore = physics.liveBodyCount();
        int simLiveBefore = sim.liveBodyCount();

        EngineException thrown =
                assertThrows(
                        EngineException.class,
                        () ->
                                physics.createBody2D(
                                        new Body2DConfig()
                                                .mode(BodyMode.DYNAMIC)
                                                .box(1f, 1f)
                                                .density(1f)
                                                .layer(16),
                                        new Transform2D(1f, 2f)));

        assertTrue(thrown.getMessage().toLowerCase().contains("layer"));
        assertEquals(liveBefore, physics.liveBodyCount());
        assertEquals(simLiveBefore, sim.liveBodyCount());
        physics.dispose();
    }

    @Test
    void createBody2DWithLayerFifteenStillCreates() {
        RecordingBox2dSim sim = new RecordingBox2dSim();
        GdxPhysics physics = new GdxPhysics(sim);

        Body2D body =
                physics.createBody2D(
                        new Body2DConfig()
                                .mode(BodyMode.DYNAMIC)
                                .box(1f, 1f)
                                .density(1f)
                                .layer(15),
                        new Transform2D(0f, 2f));

        assertTrue(body != null);
        assertEquals(1, physics.liveBodyCount());
        assertEquals(1, sim.liveBodyCount());
        physics.dispose();
    }

    @Test
    void createBody2DWithNegativeLayerThrowsAndLeavesLiveCountUnchanged() {
        RecordingBox2dSim sim = new RecordingBox2dSim();
        GdxPhysics physics = new GdxPhysics(sim);
        physics.createBody2D(
                new Body2DConfig().mode(BodyMode.STATIC).box(1f, 1f).density(1f),
                new Transform2D(0f, 2f));
        int liveBefore = physics.liveBodyCount();
        int simLiveBefore = sim.liveBodyCount();

        EngineException thrown =
                assertThrows(
                        EngineException.class,
                        () ->
                                physics.createBody2D(
                                        new Body2DConfig()
                                                .mode(BodyMode.DYNAMIC)
                                                .box(1f, 1f)
                                                .density(1f)
                                                .layer(-1),
                                        new Transform2D(1f, 2f)));

        assertTrue(thrown.getMessage().toLowerCase().contains("layer"));
        assertEquals(liveBefore, physics.liveBodyCount());
        assertEquals(simLiveBefore, sim.liveBodyCount());
        physics.dispose();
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
    void kinematicPoseStaysAuthorOwnedAndPushesDynamicCrate() {
        RecordingBox2dSim sim = new RecordingBox2dSim();
        GdxPhysics physics = new GdxPhysics(sim);
        Transform2D platformPose = new Transform2D(0f, 0f);
        Transform2D cratePose = new Transform2D(0f, 1f);

        physics.createBody2D(
                new Body2DConfig().mode(BodyMode.KINEMATIC).box(4f, 1f).density(1f), platformPose);
        physics.createBody2D(
                new Body2DConfig().mode(BodyMode.DYNAMIC).box(1f, 1f).density(1f), cratePose);

        for (int i = 0; i < 30; i++) {
            physics.step(Physics.FIXED_DT);
        }
        float restX = cratePose.x;
        assertEquals(1f, cratePose.y, 0.05f, "precondition: crate rests on the kinematic platform");

        platformPose.x = 2f;
        for (int i = 0; i < 60; i++) {
            physics.step(Physics.FIXED_DT);
        }

        assertEquals(2f, platformPose.x, 1e-5f);
        assertTrue(cratePose.x > restX, "crate x should increase after the platform moves");
        physics.dispose();
    }

    @Test
    void raycastLayerZeroMaskHitsFloorAndSkipsLayerTwoCoin() {
        RecordingBox2dSim sim = new RecordingBox2dSim();
        GdxPhysics physics = new GdxPhysics(sim);
        physics.setGravity(0f, 0f);
        Body2D floor =
                physics.createBody2D(
                        new Body2DConfig().mode(BodyMode.STATIC).box(4f, 1f).layer(0),
                        new Transform2D(0f, 0f));
        physics.createBody2D(
                new Body2DConfig().mode(BodyMode.STATIC).box(0.5f, 0.5f).layer(2),
                new Transform2D(0f, 1.5f));

        RayHit2D hit = physics.raycast(0f, 3f, 0f, -1f, 1);

        assertTrue(hit.hit);
        assertEquals(floor, hit.body);
        physics.dispose();
    }

    @Test
    void raycastHitReportsPointAndNormalWhileMissAndLengthZeroStayEmpty() {
        RecordingBox2dSim sim = new RecordingBox2dSim();
        GdxPhysics physics = new GdxPhysics(sim);
        physics.setGravity(0f, 0f);
        Body2D floor =
                physics.createBody2D(
                        new Body2DConfig().mode(BodyMode.STATIC).box(4f, 1f),
                        new Transform2D(4f, 1f));

        RayHit2D hit = physics.raycast(4f, 3f, 4f, 1f, -1);

        assertTrue(hit.hit);
        assertEquals(floor, hit.body);
        assertEquals(4f, hit.pointX, 1e-4f);
        assertEquals(1.5f, hit.pointY, 1e-4f);
        assertEquals(0f, hit.normalX, 1e-4f);
        assertEquals(1f, hit.normalY, 1e-4f);

        RayHit2D miss = physics.raycast(0f, 10f, 0f, 8f, -1);
        assertFalse(miss.hit);

        RayHit2D zero = physics.raycast(4f, 3f, 4f, 3f, -1);
        assertFalse(zero.hit);
        physics.dispose();
    }

    @Test
    void overlapCircleReturnsFloorAndCrateWhileEmptyWorldIsEmpty() {
        RecordingBox2dSim emptySim = new RecordingBox2dSim();
        GdxPhysics empty = new GdxPhysics(emptySim);
        assertTrue(empty.overlapCircle(4f, 1f, 1f, -1).isEmpty());
        empty.dispose();

        RecordingBox2dSim sim = new RecordingBox2dSim();
        GdxPhysics physics = new GdxPhysics(sim);
        physics.setGravity(0f, 0f);
        Body2D floor =
                physics.createBody2D(
                        new Body2DConfig().mode(BodyMode.STATIC).box(4f, 1f),
                        new Transform2D(4f, 0f));
        Body2D crate =
                physics.createBody2D(
                        new Body2DConfig().mode(BodyMode.DYNAMIC).box(1f, 1f),
                        new Transform2D(4f, 1f));

        java.util.List<Body2D> hits = physics.overlapCircle(4f, 1f, 1f, -1);

        assertTrue(hits.contains(floor));
        assertTrue(hits.contains(crate));
        physics.dispose();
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
    void characterRestsOnStaticFloorAndIsGrounded() {
        RecordingBox2dSim sim = new RecordingBox2dSim();
        GdxPhysics physics = new GdxPhysics(sim);
        Transform2D floorPose = new Transform2D(0f, 0f);
        Transform2D characterPose = new Transform2D(0f, 5f);
        physics.createBody2D(
                new Body2DConfig().mode(BodyMode.STATIC).box(20f, 1f).density(1f), floorPose);
        Body2D character =
                physics.createBody2D(
                        new Body2DConfig()
                                .mode(BodyMode.DYNAMIC)
                                .box(1f, 1f)
                                .density(1f)
                                .character(true),
                        characterPose);

        for (int i = 0; i < 60; i++) {
            character.setLinearVelocity(0f, 0f);
            physics.step(Physics.FIXED_DT);
        }

        assertEquals(1.0f, characterPose.y, 0.05f);
        assertTrue(character.grounded());
        assertEquals(0f, floorPose.x, 1e-5f);
        assertEquals(0f, floorPose.y, 1e-5f);
        physics.dispose();
    }

    @Test
    void areaEnterThenStayOnStubWorld() {
        RecordingBox2dSim sim = new RecordingBox2dSim();
        GdxPhysics physics = new GdxPhysics(sim);
        physics.setGravity(0f, 0f);
        Body2D character =
                physics.createBody2D(
                        new Body2DConfig()
                                .mode(BodyMode.DYNAMIC)
                                .box(1f, 1f)
                                .character(true),
                        new Transform2D(0f, 0f));
        Body2D area =
                physics.createBody2D(
                        new Body2DConfig().mode(BodyMode.STATIC).box(1f, 1f).sensor(true),
                        new Transform2D(0f, 0f));

        physics.step(Physics.FIXED_DT);
        boolean first = physics.overlapping(area, character);
        assertTrue(first, "first overlapping frame");

        physics.step(Physics.FIXED_DT);
        boolean second = physics.overlapping(area, character);
        assertTrue(second, "stay overlapping on the next frame");
        physics.dispose();
    }

    @Test
    void area2DEnterThenStayOnStubWorld() {
        RecordingBox2dSim sim = new RecordingBox2dSim();
        GdxPhysics physics = new GdxPhysics(sim);
        physics.setGravity(0f, 0f);
        FakeEngineServices services = new FakeEngineServices();
        ScenePhysicsBagSupport.install(services, physics, services.scenes());

        CharacterBody2D character = new CharacterBody2D();
        Area2D area = new Area2D();
        Scene scene =
                new Scene("enter-stub")
                        .add(
                                new Node("player")
                                        .add(new Transform2D(0f, 0f))
                                        .add(character)
                                        .add(box(1f, 1f)))
                        .add(
                                new Node("coin")
                                        .add(new Transform2D(0f, 0f))
                                        .add(area)
                                        .add(box(1f, 1f)));
        services.scenes().switchTo(scene);

        ScenePhysicsBagSupport.sync(services, scene);
        physics.step(Physics.FIXED_DT);
        ScenePhysicsBagSupport.writeback(services);

        assertTrue(area.overlapping(), "first overlap");
        assertTrue(area.justEntered(), "first overlap justEntered");
        assertTrue(area.overlapping(character.body));
        assertTrue(area.justEntered(character.body));

        ScenePhysicsBagSupport.sync(services, scene);
        physics.step(Physics.FIXED_DT);
        ScenePhysicsBagSupport.writeback(services);

        assertTrue(area.overlapping(), "stay overlapping");
        assertFalse(area.justEntered(), "second overlap justEntered false");
        assertTrue(area.overlapping(character.body));
        assertFalse(area.justEntered(character.body));
        physics.dispose();
    }

    private static CollisionShape2D box(float width, float height) {
        CollisionShape2D shape = new CollisionShape2D();
        shape.kind = CollisionShapeKind.BOX;
        shape.width = width;
        shape.height = height;
        return shape;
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
