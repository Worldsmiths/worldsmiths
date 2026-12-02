package io.github.worldsmiths.samples.physics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.physics.FakePhysics;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Headless physics sample: create binds STATIC floor + two DYNAMIC crates; Fake {@code runFrame}
 * steps prove collide-then-rest on bound transforms (forces applied only in {@code update}).
 */
class PhysicsGameTest {

    @Test
    void createAndRunFramesCollideThenRestOnFloor() {
        FakeEngineServices services = new FakeEngineServices();
        services.graphics().setSize(800, 600);

        PhysicsGame game = new PhysicsGame();
        game.create(services);

        assertNotNull(game.floorPose(), "create should bind a STATIC floor transform");
        assertNotNull(game.leftPose(), "create should bind left DYNAMIC transform");
        assertNotNull(game.rightPose(), "create should bind right DYNAMIC transform");
        assertNotNull(game.leftBody());
        assertNotNull(game.rightBody());
        float floorX = game.floorPose().x;
        float floorY = game.floorPose().y;
        assertTrue(
                Math.abs(game.leftPose().x - game.rightPose().x) < 1f,
                "precondition: overlapping crates so they collide");

        FakePhysics physics = services.physics();
        assertTrue(physics.liveBodyCount() >= 3, "floor + two crates");
        assertTrue(containsKind(physics.commands(), FakePhysics.Command.Kind.CREATE));
        assertEquals(3, countKind(physics.commands(), FakePhysics.Command.Kind.CREATE));

        physics.clearCommands();
        for (int i = 0; i < 120; i++) {
            services.pipeline().runFrame(game, 1f / 60f);
        }

        float epsilon = 0.05f;
        float restY = floorY + 0.5f + 0.5f;
        assertEquals(restY, game.leftPose().y, epsilon);
        assertEquals(restY, game.rightPose().y, epsilon);
        assertTrue(
                Math.abs(game.leftPose().x - game.rightPose().x) + epsilon >= 1f,
                "crates should be separated after collide/rest");
        assertEquals(0f, game.leftBody().linearVelocityX(), epsilon);
        assertEquals(0f, game.leftBody().linearVelocityY(), epsilon);
        assertEquals(0f, game.rightBody().linearVelocityX(), epsilon);
        assertEquals(0f, game.rightBody().linearVelocityY(), epsilon);
        assertEquals(floorX, game.floorPose().x, 1e-5f);
        assertEquals(floorY, game.floorPose().y, 1e-5f);
        assertTrue(containsKind(physics.commands(), FakePhysics.Command.Kind.STEP));
        assertTrue(countKind(physics.commands(), FakePhysics.Command.Kind.STEP) >= 120);
        assertTrue(
                containsKind(physics.commands(), FakePhysics.Command.Kind.APPLY_IMPULSE)
                        || containsKind(physics.commands(), FakePhysics.Command.Kind.APPLY_FORCE),
                "sample must apply forces/impulses in update only");

        game.dispose();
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
