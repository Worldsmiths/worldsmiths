package io.github.worldsmiths.core.gdx;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Feet-on-support contract for real GDX grounded without constructing a Box2D World. */
class CharacterGroundedTest {

    @Test
    void airborneWallContactIsNotGrounded() {
        assertFalse(
                CharacterGrounded.feetOnSupport(
                        0.6f, 2f, 0.5f, 0.5f, 0f, 0f, 1f, 0.5f, 1.5f, false),
                "airborne character touching a wall must not be grounded");
    }

    @Test
    void feetOnFloorTopIsGrounded() {
        assertTrue(
                CharacterGrounded.feetOnSupport(
                        0f, 1f, 0.5f, 0.5f, 0f, 0f, 0f, 10f, 0.5f, false));
    }

    @Test
    void characterAboveTheFloorIsNotGrounded() {
        assertFalse(
                CharacterGrounded.feetOnSupport(
                        0f, 5f, 0.5f, 0.5f, -1f, 0f, 0f, 10f, 0.5f, false));
    }
}
