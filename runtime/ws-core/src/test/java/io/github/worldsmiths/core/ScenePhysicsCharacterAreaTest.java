package io.github.worldsmiths.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.physics.Body2D;
import io.github.worldsmiths.core.physics.Body2DConfig;
import io.github.worldsmiths.core.physics.BodyMode;
import io.github.worldsmiths.core.physics.FakePhysics;
import org.junit.jupiter.api.Test;

class ScenePhysicsCharacterAreaTest {

    @Test
    void characterRestsOnStaticFloorAndIsGrounded() {
        FakeEngineServices services = new FakeEngineServices();
        FakePhysics physics = services.physics();

        Transform2D floorPose = new Transform2D(0f, 0f);
        Transform2D characterPose = new Transform2D(0f, 5f);
        CharacterBody2D character = new CharacterBody2D();
        Scene scene =
                new Scene("rest")
                        .add(
                                new Node("floor")
                                        .add(floorPose)
                                        .add(new StaticBody2D())
                                        .add(box(20f, 1f)))
                        .add(
                                new Node("player")
                                        .add(characterPose)
                                        .add(character)
                                        .add(box(1f, 1f)));
        services.scenes().switchTo(scene);

        for (int i = 0; i < 60; i++) {
            services.pipeline().runFrame(new IdleGame(), 1f / 60f);
        }

        assertEquals(1.0f, characterPose.y, 0.05f);
        assertTrue(character.grounded);
        assertEquals(0f, floorPose.x, 1e-5f);
        assertEquals(0f, floorPose.y, 1e-5f);
        assertTrue(physics.liveBodyCount() >= 2);
    }

    @Test
    void authorVelocitySlidesAGroundedCharacterAlongTheFloor() {
        FakeEngineServices services = new FakeEngineServices();

        Transform2D characterPose = new Transform2D(0f, 5f);
        CharacterBody2D character = new CharacterBody2D();
        Scene scene =
                new Scene("slide")
                        .add(
                                new Node("floor")
                                        .add(new Transform2D(0f, 0f))
                                        .add(new StaticBody2D())
                                        .add(box(20f, 1f)))
                        .add(
                                new Node("player")
                                        .add(characterPose)
                                        .add(character)
                                        .add(box(1f, 1f)));
        services.scenes().switchTo(scene);

        for (int i = 0; i < 60; i++) {
            services.pipeline().runFrame(new IdleGame(), 1f / 60f);
        }
        assertTrue(character.grounded, "precondition: character is grounded");
        float startX = characterPose.x;

        character.velocityX = 6f;
        character.velocityY = 0f;
        for (int i = 0; i < 30; i++) {
            services.pipeline().runFrame(new IdleGame(), 1f / 60f);
        }

        assertTrue(characterPose.x > startX, "character x must increase while sliding");
        assertEquals(1.0f, characterPose.y, 0.05f);
        assertTrue(character.grounded);
    }

    @Test
    void characterInTheAirIsNotGroundedAndFalls() {
        FakeEngineServices services = new FakeEngineServices();

        Transform2D characterPose = new Transform2D(0f, 5f);
        CharacterBody2D character = new CharacterBody2D();
        Scene scene =
                new Scene("air")
                        .add(
                                new Node("floor")
                                        .add(new Transform2D(0f, 0f))
                                        .add(new StaticBody2D())
                                        .add(box(20f, 1f)))
                        .add(
                                new Node("player")
                                        .add(characterPose)
                                        .add(character)
                                        .add(box(1f, 1f)));
        services.scenes().switchTo(scene);

        services.pipeline().runFrame(new IdleGame(), 1f / 60f);

        assertFalse(character.grounded);
        assertTrue(characterPose.y < 5f);
    }

    @Test
    void leavingJumpVelocityReappliesWhileClearingLetsTheCharacterFall() {
        FakeEngineServices holdServices = new FakeEngineServices();
        Transform2D holdPose = new Transform2D(0f, 5f);
        CharacterBody2D holdCharacter = new CharacterBody2D();
        holdServices
                .scenes()
                .switchTo(
                        new Scene("hold-jump")
                                .add(
                                        new Node("floor")
                                                .add(new Transform2D(0f, 0f))
                                                .add(new StaticBody2D())
                                                .add(box(20f, 1f)))
                                .add(
                                        new Node("player")
                                                .add(holdPose)
                                                .add(holdCharacter)
                                                .add(box(1f, 1f))));

        for (int i = 0; i < 60; i++) {
            holdServices.pipeline().runFrame(new IdleGame(), 1f / 60f);
        }
        assertTrue(holdCharacter.grounded, "precondition: character is grounded before jump");
        float restY = holdPose.y;

        holdCharacter.velocityY = 12f;
        for (int i = 0; i < 20; i++) {
            holdServices.pipeline().runFrame(new IdleGame(), 1f / 60f);
        }
        float afterHold = holdPose.y;
        assertTrue(afterHold > restY + 1f, "holding velocityY at 12 must keep climbing");

        for (int i = 0; i < 20; i++) {
            holdServices.pipeline().runFrame(new IdleGame(), 1f / 60f);
        }
        assertTrue(
                holdPose.y > afterHold,
                "leaving velocityY at 12 re-applies upward velocity each bind");

        FakeEngineServices clearServices = new FakeEngineServices();
        Transform2D clearPose = new Transform2D(0f, 5f);
        CharacterBody2D clearCharacter = new CharacterBody2D();
        clearServices
                .scenes()
                .switchTo(
                        new Scene("clear-jump")
                                .add(
                                        new Node("floor")
                                                .add(new Transform2D(0f, 0f))
                                                .add(new StaticBody2D())
                                                .add(box(20f, 1f)))
                                .add(
                                        new Node("player")
                                                .add(clearPose)
                                                .add(clearCharacter)
                                                .add(box(1f, 1f))));

        for (int i = 0; i < 60; i++) {
            clearServices.pipeline().runFrame(new IdleGame(), 1f / 60f);
        }
        assertTrue(clearCharacter.grounded, "precondition: character is grounded before jump");

        clearCharacter.velocityY = 12f;
        clearServices.pipeline().runFrame(new IdleGame(), 1f / 60f);
        float afterJump = clearPose.y;
        assertTrue(afterJump > 1.0f, "one-frame jump must leave the floor");

        clearCharacter.velocityY = 0f;
        clearServices.pipeline().runFrame(new IdleGame(), 1f / 60f);
        assertTrue(
                clearPose.y > afterJump,
                "velocityY == 0 must keep the upward velocity so the jump continues");

        for (int i = 0; i < 20; i++) {
            clearServices.pipeline().runFrame(new IdleGame(), 1f / 60f);
        }
        float midFlightY = clearPose.y;
        assertTrue(midFlightY > afterJump, "cleared jump must still rise under gravity");

        for (int i = 0; i < 50; i++) {
            clearServices.pipeline().runFrame(new IdleGame(), 1f / 60f);
        }
        assertTrue(clearPose.y < midFlightY, "clearing velocityY to 0 lets the character fall");
    }

    @Test
    void walkingIntoAnAreaReportsEnterThenStay() {
        FakeEngineServices services = new FakeEngineServices();
        services.physics().setGravity(0f, 0f);

        CharacterBody2D character = new CharacterBody2D();
        Area2D area = new Area2D();
        Scene scene =
                new Scene("enter")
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

        services.pipeline().runFrame(new IdleGame(), 1f / 60f);

        assertTrue(area.overlapping());
        assertTrue(area.justEntered());
        assertTrue(area.overlapping(character.body));
        assertTrue(area.justEntered(character.body));

        services.pipeline().runFrame(new IdleGame(), 1f / 60f);

        assertTrue(area.overlapping());
        assertFalse(area.justEntered());
        assertTrue(area.overlapping(character.body));
        assertFalse(area.justEntered(character.body));
    }

    @Test
    void leavingAnAreaReportsExitForOneFrame() {
        FakeEngineServices services = new FakeEngineServices();
        services.physics().setGravity(0f, 0f);

        Transform2D characterPose = new Transform2D(0f, 0f);
        CharacterBody2D character = new CharacterBody2D();
        Area2D area = new Area2D();
        Scene scene =
                new Scene("exit")
                        .add(
                                new Node("player")
                                        .add(characterPose)
                                        .add(character)
                                        .add(box(1f, 1f)))
                        .add(
                                new Node("coin")
                                        .add(new Transform2D(0f, 0f))
                                        .add(area)
                                        .add(box(1f, 1f)));
        services.scenes().switchTo(scene);

        services.pipeline().runFrame(new IdleGame(), 1f / 60f);
        assertTrue(area.overlapping(), "precondition: overlapping");

        characterPose.x = 5f;
        services.pipeline().runFrame(new IdleGame(), 1f / 60f);

        assertTrue(area.justExited());
        assertFalse(area.overlapping());

        services.pipeline().runFrame(new IdleGame(), 1f / 60f);

        assertFalse(area.justExited());
        assertFalse(area.overlapping());
    }

    @Test
    void areaDoesNotPushADynamicCrateWhileAStaticFloorStillSeparates() {
        FakeEngineServices services = new FakeEngineServices();
        FakePhysics physics = services.physics();
        physics.setGravity(0f, 0f);

        Transform2D cratePose = new Transform2D(0f, 0f);
        Scene overlapArea =
                new Scene("sensor")
                        .add(
                                new Node("crate")
                                        .add(cratePose)
                                        .add(new RigidBody2D())
                                        .add(box(1f, 1f)))
                        .add(
                                new Node("coin")
                                        .add(new Transform2D(0f, 0f))
                                        .add(new Area2D())
                                        .add(box(1f, 1f)));
        services.scenes().switchTo(overlapArea);

        for (int i = 0; i < 60; i++) {
            services.pipeline().runFrame(new IdleGame(), 1f / 60f);
        }

        assertEquals(0f, cratePose.x, 0.05f);
        assertEquals(0f, cratePose.y, 0.05f);

        Transform2D separatedCrate = new Transform2D(0f, 0f);
        Scene overlapFloor =
                new Scene("solid")
                        .add(
                                new Node("crate")
                                        .add(separatedCrate)
                                        .add(new RigidBody2D())
                                        .add(box(1f, 1f)))
                        .add(
                                new Node("floor")
                                        .add(new Transform2D(0f, 0f))
                                        .add(new StaticBody2D())
                                        .add(box(4f, 1f)));
        services.scenes().switchTo(overlapFloor);

        for (int i = 0; i < 60; i++) {
            services.pipeline().runFrame(new IdleGame(), 1f / 60f);
        }

        assertTrue(
                Math.abs(separatedCrate.y) > 0.4f,
                "STATIC floor must separate an overlapping crate");
    }

    @Test
    void areaMaskIgnoresANonMatchingBody() {
        FakeEngineServices services = new FakeEngineServices();
        services.physics().setGravity(0f, 0f);

        Area2D area = new Area2D();
        area.mask = 1 << 1;
        CharacterBody2D ignored = new CharacterBody2D();
        ignored.layer = 0;
        Scene first =
                new Scene("mask-miss")
                        .add(
                                new Node("player")
                                        .add(new Transform2D(0f, 0f))
                                        .add(ignored)
                                        .add(box(1f, 1f)))
                        .add(
                                new Node("coin")
                                        .add(new Transform2D(0f, 0f))
                                        .add(area)
                                        .add(box(1f, 1f)));
        services.scenes().switchTo(first);
        services.pipeline().runFrame(new IdleGame(), 1f / 60f);
        assertFalse(area.overlapping());

        Area2D matchingArea = new Area2D();
        matchingArea.mask = 1 << 1;
        CharacterBody2D matching = new CharacterBody2D();
        matching.layer = 1;
        Scene second =
                new Scene("mask-hit")
                        .add(
                                new Node("player")
                                        .add(new Transform2D(0f, 0f))
                                        .add(matching)
                                        .add(box(1f, 1f)))
                        .add(
                                new Node("coin")
                                        .add(new Transform2D(0f, 0f))
                                        .add(matchingArea)
                                        .add(box(1f, 1f)));
        services.scenes().switchTo(second);
        services.pipeline().runFrame(new IdleGame(), 1f / 60f);
        assertTrue(matchingArea.overlapping());
    }

    @Test
    void sceneAreaOverlapsAnImperativeCrate() {
        FakeEngineServices services = new FakeEngineServices();
        FakePhysics physics = services.physics();
        physics.setGravity(0f, 0f);

        Area2D area = new Area2D();
        Scene scene =
                new Scene("imperative-crate")
                        .add(
                                new Node("coin")
                                        .add(new Transform2D(0f, 0f))
                                        .add(area)
                                        .add(box(1f, 1f)));
        services.scenes().switchTo(scene);

        Body2D crate =
                physics.createBody2D(
                        new Body2DConfig().mode(BodyMode.DYNAMIC).box(1f, 1f).density(1f),
                        new Transform2D(0f, 0f));
        services.pipeline().runFrame(new IdleGame(), 1f / 60f);

        assertTrue(area.overlapping(), "area must see the imperative crate");
        assertTrue(area.justEntered(), "first overlap with the crate is enter");
        assertTrue(area.overlapping(crate));
        assertTrue(area.justEntered(crate));
    }

    @Test
    void distantCharacterReportsNoAreaOverlap() {
        FakeEngineServices services = new FakeEngineServices();
        services.physics().setGravity(0f, 0f);

        Area2D area = new Area2D();
        Scene scene =
                new Scene("far")
                        .add(
                                new Node("player")
                                        .add(new Transform2D(5f, 0f))
                                        .add(new CharacterBody2D())
                                        .add(box(1f, 1f)))
                        .add(
                                new Node("coin")
                                        .add(new Transform2D(0f, 0f))
                                        .add(area)
                                        .add(box(1f, 1f)));
        services.scenes().switchTo(scene);

        services.pipeline().runFrame(new IdleGame(), 1f / 60f);

        assertFalse(area.overlapping());
        assertFalse(area.justEntered());
        assertFalse(area.justExited());
    }

    private static CollisionShape2D box(float width, float height) {
        CollisionShape2D shape = new CollisionShape2D();
        shape.kind = CollisionShapeKind.BOX;
        shape.width = width;
        shape.height = height;
        return shape;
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
