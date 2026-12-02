package io.github.worldsmiths.core.physics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.Transform2D;
import java.util.List;
import org.junit.jupiter.api.Test;

class FakePhysicsTest {

    @Test
    void nullTransformCreateThrowsAndLeavesNoStickyBody() {
        FakePhysics physics = new FakeEngineServices().physics();
        Body2DConfig config = new Body2DConfig().mode(BodyMode.DYNAMIC).box(1f, 1f).density(1f);

        EngineException thrown =
                assertThrows(EngineException.class, () -> physics.createBody2D(config, null));

        assertTrue(thrown.getMessage().toLowerCase().contains("transform"));
        assertEquals(0, physics.liveBodyCount());
        assertTrue(physics.commands().isEmpty());
    }

    @Test
    void invalidConfigCreateThrowsAndLeavesNoStickyBody() {
        FakePhysics physics = new FakeEngineServices().physics();
        Transform2D pose = new Transform2D(0f, 2f);

        EngineException noMode =
                assertThrows(
                        EngineException.class,
                        () -> physics.createBody2D(new Body2DConfig().box(1f, 1f), pose));
        assertTrue(noMode.getMessage().toLowerCase().contains("mode"));

        EngineException badBox =
                assertThrows(
                        EngineException.class,
                        () ->
                                physics.createBody2D(
                                        new Body2DConfig().mode(BodyMode.STATIC).box(0f, 1f), pose));
        assertTrue(badBox.getMessage().toLowerCase().contains("box"));

        assertEquals(0, physics.liveBodyCount());
        assertTrue(physics.commands().isEmpty());
        assertEquals(0f, pose.x, 1e-5f);
        assertEquals(2f, pose.y, 1e-5f);
    }

    @Test
    void dynamicBodiesSeparateThenRestOnStaticFloorAfterFixedSteps() {
        FakePhysics physics = new FakeEngineServices().physics();
        Transform2D floorPose = new Transform2D(0f, 0f);
        Transform2D leftPose = new Transform2D(-0.4f, 5f);
        Transform2D rightPose = new Transform2D(0.4f, 5f);

        Body2D floor =
                physics.createBody2D(
                        new Body2DConfig().mode(BodyMode.STATIC).box(20f, 1f).density(1f),
                        floorPose);
        Body2D left =
                physics.createBody2D(
                        new Body2DConfig().mode(BodyMode.DYNAMIC).box(1f, 1f).density(1f),
                        leftPose);
        Body2D right =
                physics.createBody2D(
                        new Body2DConfig().mode(BodyMode.DYNAMIC).box(1f, 1f).density(1f),
                        rightPose);

        assertTrue(Math.abs(leftPose.x - rightPose.x) < 1f, "precondition: overlapping crates");

        for (int i = 0; i < 120; i++) {
            physics.step(1f / 60f);
        }

        float restY = 1f;
        float epsilon = 0.05f;
        assertEquals(restY, leftPose.y, epsilon);
        assertEquals(restY, rightPose.y, epsilon);
        assertTrue(
                Math.abs(leftPose.x - rightPose.x) + epsilon >= 1f,
                "crates should be separated after collide/rest");
        assertEquals(0f, left.linearVelocityX(), epsilon);
        assertEquals(0f, left.linearVelocityY(), epsilon);
        assertEquals(0f, right.linearVelocityX(), epsilon);
        assertEquals(0f, right.linearVelocityY(), epsilon);
        assertEquals(0f, floorPose.x, 1e-5f);
        assertEquals(0f, floorPose.y, 1e-5f);

        List<FakePhysics.Command> commands = physics.commands();
        assertTrue(containsKind(commands, FakePhysics.Command.Kind.CREATE));
        assertTrue(containsKind(commands, FakePhysics.Command.Kind.STEP));
        assertEquals(3, countKind(commands, FakePhysics.Command.Kind.CREATE));
        assertTrue(countKind(commands, FakePhysics.Command.Kind.STEP) >= 120);

        floor.dispose();
        floor.dispose();
        left.dispose();
        left.dispose();
    }

    @Test
    void staticFloorPoseChangeAfterCreateAffectsDynamicRestHeight() {
        FakePhysics physics = new FakeEngineServices().physics();
        Transform2D floorPose = new Transform2D(0f, 0f);
        Transform2D cratePose = new Transform2D(0f, 5f);

        physics.createBody2D(
                new Body2DConfig().mode(BodyMode.STATIC).box(20f, 1f).density(1f), floorPose);
        physics.createBody2D(
                new Body2DConfig().mode(BodyMode.DYNAMIC).box(1f, 1f).density(1f), cratePose);

        // Author moves the STATIC floor after create — Fake must re-read transform each step.
        floorPose.y = 2f;

        for (int i = 0; i < 120; i++) {
            physics.step(1f / 60f);
        }

        float expectedRestY = 3f; // floor center 2 + half floor 0.5 + half crate 0.5
        assertEquals(expectedRestY, cratePose.y, 0.05f);
        assertEquals(2f, floorPose.y, 1e-5f);
    }

    @Test
    void applyForceAndImpulseRecordAndChangeVelocity() {
        FakePhysics physics = new FakeEngineServices().physics();
        Transform2D pose = new Transform2D(0f, 10f);
        Body2D body =
                physics.createBody2D(
                        new Body2DConfig().mode(BodyMode.DYNAMIC).box(1f, 1f).density(1f), pose);
        physics.setGravity(0f, 0f);
        physics.clearCommands();

        body.applyImpulse(1f, 0f);
        body.applyForce(0f, 2f);
        physics.step(1f / 60f);

        assertTrue(containsKind(physics.commands(), FakePhysics.Command.Kind.APPLY_IMPULSE));
        assertTrue(containsKind(physics.commands(), FakePhysics.Command.Kind.APPLY_FORCE));
        assertTrue(body.linearVelocityX() > 0f);
        assertTrue(pose.x > 0f);
    }

    @Test
    void nonDefaultMetersPerCellScalesForceDrivenPoseDelta() {
        // Match Gdx author-space: mass ∝ metersPerCell², so the same cell-space force moves less.
        float defaultDelta = forcePoseDeltaAfterOneStep(Physics.DEFAULT_METERS_PER_CELL);
        float scaledDelta = forcePoseDeltaAfterOneStep(2f);

        assertTrue(defaultDelta > 1e-5f, "precondition: default scale moves under force");
        assertEquals(defaultDelta / 4f, scaledDelta, defaultDelta * 0.05f);
    }

    private static float forcePoseDeltaAfterOneStep(float metersPerCell) {
        FakePhysics physics = new FakeEngineServices().physics();
        physics.setGravity(0f, 0f);
        physics.setMetersPerCell(metersPerCell);
        Transform2D pose = new Transform2D(0f, 0f);
        Body2D body =
                physics.createBody2D(
                        new Body2DConfig().mode(BodyMode.DYNAMIC).box(1f, 1f).density(1f), pose);
        body.applyForce(12f, 0f);
        physics.step(1f / 60f);
        return pose.x;
    }

    @Test
    void inContactWithReportsOverlapBetweenLiveBodies() {
        FakePhysics physics = new FakeEngineServices().physics();
        physics.setGravity(0f, 0f);
        Body2D a =
                physics.createBody2D(
                        new Body2DConfig().mode(BodyMode.DYNAMIC).box(1f, 1f),
                        new Transform2D(0f, 0f));
        Body2D b =
                physics.createBody2D(
                        new Body2DConfig().mode(BodyMode.DYNAMIC).box(1f, 1f),
                        new Transform2D(0.25f, 0f));
        Body2D far =
                physics.createBody2D(
                        new Body2DConfig().mode(BodyMode.DYNAMIC).box(1f, 1f),
                        new Transform2D(5f, 0f));

        assertTrue(a.inContactWith(b));
        assertFalse(a.inContactWith(far));
    }

    private static boolean containsKind(List<FakePhysics.Command> commands, FakePhysics.Command.Kind kind) {
        return countKind(commands, kind) > 0;
    }

    private static int countKind(List<FakePhysics.Command> commands, FakePhysics.Command.Kind kind) {
        int count = 0;
        for (int i = 0; i < commands.size(); i++) {
            if (commands.get(i).kind == kind) {
                count++;
            }
        }
        return count;
    }
}
