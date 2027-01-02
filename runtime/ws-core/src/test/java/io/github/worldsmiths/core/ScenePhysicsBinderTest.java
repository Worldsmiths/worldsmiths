package io.github.worldsmiths.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.physics.Body2D;
import io.github.worldsmiths.core.physics.FakePhysics;
import io.github.worldsmiths.core.physics.RayHit2D;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import org.junit.jupiter.api.Test;

class ScenePhysicsBinderTest {

    @Test
    void staticAndRigidBodiesBindOnEnterAndStayAtTwoOnTheNextFrame() {
        FakeEngineServices services = new FakeEngineServices();
        FakePhysics physics = services.physics();

        CollisionShape2D floorShape = new CollisionShape2D();
        floorShape.kind = CollisionShapeKind.BOX;
        floorShape.width = 20f;
        floorShape.height = 1f;
        CollisionShape2D crateShape = new CollisionShape2D();
        crateShape.kind = CollisionShapeKind.BOX;
        crateShape.width = 1f;
        crateShape.height = 1f;

        Scene scene =
                new Scene("bind")
                        .add(
                                new Node("floor")
                                        .add(new Transform2D(0f, 0f))
                                        .add(new StaticBody2D())
                                        .add(floorShape))
                        .add(
                                new Node("crate")
                                        .add(new Transform2D(0f, 5f))
                                        .add(new RigidBody2D())
                                        .add(crateShape));
        services.scenes().switchTo(scene);

        services.pipeline().runFrame(new IdleGame(), 1f / 60f);
        assertEquals(2, physics.liveBodyCount());

        services.pipeline().runFrame(new IdleGame(), 1f / 60f);
        assertEquals(2, physics.liveBodyCount());
    }

    @Test
    void binderCreatePrecedesStepAndCrateYMovesOnTheFirstFrame() {
        FakeEngineServices services = new FakeEngineServices();
        FakePhysics physics = services.physics();

        CollisionShape2D crateShape = new CollisionShape2D();
        crateShape.kind = CollisionShapeKind.BOX;
        crateShape.width = 1f;
        crateShape.height = 1f;
        Transform2D cratePose = new Transform2D(0f, 5f);
        Scene scene =
                new Scene("crate")
                        .add(new Node("crate").add(cratePose).add(new RigidBody2D()).add(crateShape));
        services.scenes().switchTo(scene);
        physics.clearCommands();

        services.pipeline().runFrame(new IdleGame(), 1f / 60f);

        int createIndex = indexOf(physics.commands(), FakePhysics.Command.Kind.CREATE);
        int stepIndex = indexOf(physics.commands(), FakePhysics.Command.Kind.STEP);
        assertTrue(createIndex >= 0, "expected CREATE from binder sync: " + physics.commands());
        assertTrue(stepIndex >= 0, "expected STEP from runFrame: " + physics.commands());
        assertTrue(
                createIndex < stepIndex,
                "CREATE index " + createIndex + " must precede STEP " + stepIndex);
        assertTrue(cratePose.y < 5f, "crate y must receive writeback on the first frame");
        assertNotNull(findKind(physics.commands(), FakePhysics.Command.Kind.CREATE));
    }

    @Test
    void spritesDemoSceneBindsZeroBodiesAndKeepsNamedNodes() throws Exception {
        FakeEngineServices services = new FakeEngineServices();
        FakePhysics physics = services.physics();
        services.textures().putTexture("hero.png");
        services.textures().putTexture("coin.png");
        services.files().putInternal("scenes/demo.json", spritesDemoJson());
        services.scenes().setRegistry(ComponentRegistries.builtins());
        services.scenes().load("scenes/demo.json");

        services.pipeline().runFrame(new IdleGame(), 1f / 60f);

        assertEquals(0, physics.liveBodyCount());
        Scene live = services.scenes().current();
        assertNotNull(live.find("hero"));
        assertNotNull(live.find("coin"));
        assertNotNull(live.find("cam"));
        assertNotNull(live.find("sparks"));
    }

    @Test
    void hiddenParentBindsNoBodiesInThatSubtree() {
        FakeEngineServices services = new FakeEngineServices();
        FakePhysics physics = services.physics();

        Transform2D parentTx = new Transform2D(1f, 0f);
        parentTx.visible = false;
        CollisionShape2D shape = box(1f, 1f);
        Node parent =
                new Node("parent")
                        .add(parentTx)
                        .addChild(
                                new Node("crate")
                                        .add(new Transform2D(2f, 5f))
                                        .add(new RigidBody2D())
                                        .add(shape));
        services.scenes().switchTo(new Scene("hidden").add(parent));

        services.pipeline().runFrame(new IdleGame(), 1f / 60f);

        assertEquals(0, physics.liveBodyCount());
    }

    @Test
    void sceneReplaceDisposesBinderOwnedBodiesAndStopsWriteback() {
        FakeEngineServices services = new FakeEngineServices();
        FakePhysics physics = services.physics();

        Transform2D cratePose = new Transform2D(0f, 5f);
        Scene bodies =
                new Scene("bodies")
                        .add(
                                new Node("floor")
                                        .add(new Transform2D(0f, 0f))
                                        .add(new StaticBody2D())
                                        .add(box(20f, 1f)))
                        .add(
                                new Node("crate")
                                        .add(cratePose)
                                        .add(new RigidBody2D())
                                        .add(box(1f, 1f)));
        services.scenes().switchTo(bodies);
        services.pipeline().runFrame(new IdleGame(), 1f / 60f);
        assertEquals(2, physics.liveBodyCount());
        float yAfterFirst = cratePose.y;
        assertTrue(yAfterFirst < 5f, "precondition: crate received writeback");

        services.scenes().switchTo(new Scene("empty"));
        assertEquals(0, physics.liveBodyCount());

        float abandonedY = cratePose.y;
        services.pipeline().runFrame(new IdleGame(), 1f / 60f);
        assertEquals(abandonedY, cratePose.y, 1e-5f);
        assertEquals(0, physics.liveBodyCount());
    }

    @Test
    void additiveUnloadLeavesTheBaseBodies() {
        FakeEngineServices services = new FakeEngineServices();
        FakePhysics physics = services.physics();

        Transform2D basePose = new Transform2D(0f, 5f);
        Scene base =
                new Scene("base")
                        .add(
                                new Node("crate")
                                        .add(basePose)
                                        .add(new RigidBody2D())
                                        .add(box(1f, 1f)));
        services.scenes().switchTo(base);
        services.pipeline().runFrame(new IdleGame(), 1f / 60f);
        assertEquals(1, physics.liveBodyCount());

        Scene chunk =
                new Scene("chunk")
                        .add(
                                new Node("debris")
                                        .add(new Transform2D(2f, 5f))
                                        .add(new RigidBody2D())
                                        .add(box(1f, 1f)));
        SceneInstance added = services.scenes().add(chunk);
        services.pipeline().runFrame(new IdleGame(), 1f / 60f);
        assertEquals(2, physics.liveBodyCount());

        added.dispose();
        assertEquals(1, physics.liveBodyCount());

        float baseY = basePose.y;
        services.pipeline().runFrame(new IdleGame(), 1f / 60f);
        assertTrue(basePose.y < baseY, "base body must still receive writeback");
        assertEquals(1, physics.liveBodyCount());
    }

    @Test
    void bodyNodeWithNoTransform2DIsSkippedWhileSiblingBinds() {
        FakeEngineServices services = new FakeEngineServices();
        FakePhysics physics = services.physics();

        Scene scene =
                new Scene("skip")
                        .add(new Node("orphan").add(new StaticBody2D()).add(box(1f, 1f)))
                        .add(
                                new Node("floor")
                                        .add(new Transform2D(0f, 0f))
                                        .add(new StaticBody2D())
                                        .add(box(20f, 1f)));
        services.scenes().switchTo(scene);

        services.pipeline().runFrame(new IdleGame(), 1f / 60f);

        assertEquals(1, physics.liveBodyCount());
    }

    @Test
    void invalidShapeWidthFailsClosedForThatNodeWithoutAStickyBody() {
        FakeEngineServices services = new FakeEngineServices();
        FakePhysics physics = services.physics();

        CollisionShape2D invalid = box(0f, 1f);
        Scene scene =
                new Scene("invalid")
                        .add(
                                new Node("bad")
                                        .add(new Transform2D(0f, 0f))
                                        .add(new StaticBody2D())
                                        .add(invalid))
                        .add(
                                new Node("crate")
                                        .add(new Transform2D(0f, 5f))
                                        .add(new RigidBody2D())
                                        .add(box(1f, 1f)));
        services.scenes().switchTo(scene);

        services.pipeline().runFrame(new IdleGame(), 1f / 60f);
        assertEquals(1, physics.liveBodyCount());

        services.pipeline().runFrame(new IdleGame(), 1f / 60f);
        assertEquals(1, physics.liveBodyCount());
    }

    @Test
    void boundBodyHonorsLayerOnALaterRayQuery() {
        FakeEngineServices services = new FakeEngineServices();
        FakePhysics physics = services.physics();
        physics.setGravity(0f, 0f);

        StaticBody2D floorBody = new StaticBody2D();
        floorBody.layer = 0;
        StaticBody2D coinBody = new StaticBody2D();
        coinBody.layer = 2;
        Scene scene =
                new Scene("layers")
                        .add(
                                new Node("floor")
                                        .add(new Transform2D(0f, 0f))
                                        .add(floorBody)
                                        .add(box(4f, 1f)))
                        .add(
                                new Node("coin")
                                        .add(new Transform2D(0f, 1.5f))
                                        .add(coinBody)
                                        .add(box(0.5f, 0.5f)));
        services.scenes().switchTo(scene);
        services.pipeline().runFrame(new IdleGame(), 1f / 60f);
        assertEquals(2, physics.liveBodyCount());

        List<Body2D> floorHits = physics.overlapCircle(0f, 0f, 0.1f, 1);
        assertEquals(1, floorHits.size());
        Body2D floor = floorHits.get(0);

        RayHit2D hit = physics.raycast(0f, 3f, 0f, -1f, 1);
        assertTrue(hit.hit);
        assertEquals(floor, hit.body);
    }

    @Test
    void spriteWithHalfOriginSitsOnTheBodyCenter() {
        FakeEngineServices services = new FakeEngineServices();
        FakePhysics physics = services.physics();
        physics.setGravity(0f, 0f);

        Transform2D pose = new Transform2D(4f, 3f);
        Sprite sprite = new Sprite();
        sprite.width = 1f;
        sprite.height = 1f;
        sprite.originX = 0.5f;
        sprite.originY = 0.5f;
        Scene scene =
                new Scene("align")
                        .add(
                                new Node("body")
                                        .add(pose)
                                        .add(sprite)
                                        .add(new StaticBody2D())
                                        .add(box(1f, 1f)));
        services.scenes().switchTo(scene);
        services.pipeline().runFrame(new IdleGame(), 1f / 60f);
        assertEquals(1, physics.liveBodyCount());

        List<RectDraw> draws = SceneWalk.collectDrawCommands(scene);
        assertEquals(1, draws.size());
        RectDraw draw = draws.get(0);
        float destCenterX = draw.x - draw.originX + draw.width * 0.5f;
        float destCenterY = draw.y - draw.originY + draw.height * 0.5f;
        float bodyCenterX = pose.x * SceneWalk.CELL_SIZE;
        float bodyCenterY = pose.y * SceneWalk.CELL_SIZE;
        assertEquals(bodyCenterX, destCenterX, 0.5f);
        assertEquals(bodyCenterY, destCenterY, 0.5f);
        assertEquals(0f, new Sprite().originX, 0f);
        assertEquals(0f, new Sprite().originY, 0f);
    }

    @Test
    void nestedBodyUnderParentAtTwoWithLocalOneBindsAtComposedXThree() {
        FakeEngineServices services = new FakeEngineServices();
        FakePhysics physics = services.physics();
        physics.setGravity(0f, 0f);

        Node child =
                new Node("crate")
                        .add(new Transform2D(1f, 0f))
                        .add(new StaticBody2D())
                        .add(box(1f, 1f));
        Node parent = new Node("parent").add(new Transform2D(2f, 0f)).addChild(child);
        services.scenes().switchTo(new Scene("nested").add(parent));

        services.pipeline().runFrame(new IdleGame(), 1f / 60f);
        assertEquals(1, physics.liveBodyCount());

        List<Body2D> atComposed = physics.overlapCircle(3f, 0f, 0.1f, -1);
        assertEquals(1, atComposed.size(), "nested body must bind at composed x=3");
        List<Body2D> atLocal = physics.overlapCircle(1f, 0f, 0.1f, -1);
        assertEquals(0, atLocal.size(), "local x=1 is not the body center under parent x=2");
    }

    @Test
    void collisionShapeOffsetHalfShiftsTheBoundBody() {
        FakeEngineServices services = new FakeEngineServices();
        FakePhysics physics = services.physics();
        physics.setGravity(0f, 0f);

        CollisionShape2D shape = box(0.2f, 0.2f);
        shape.offsetX = 0.5f;
        Transform2D pose = new Transform2D(0f, 0f);
        Scene scene =
                new Scene("offset")
                        .add(new Node("floor").add(pose).add(new StaticBody2D()).add(shape));
        services.scenes().switchTo(scene);

        services.pipeline().runFrame(new IdleGame(), 1f / 60f);
        assertEquals(1, physics.liveBodyCount());

        List<Body2D> atOffset = physics.overlapCircle(0.5f, 0f, 0.05f, -1);
        assertEquals(1, atOffset.size(), "offset 0.5 must shift the body center");
        List<Body2D> atSeat = physics.overlapCircle(0f, 0f, 0.05f, -1);
        assertEquals(0, atSeat.size(), "author seat stays at the node pose");
        assertEquals(0f, pose.x, 1e-5f);
        assertEquals(0f, pose.y, 1e-5f);
    }

    @Test
    void dynamicWritebackSubtractsShapeOffsetSoTheNodeStaysAtTheAuthorSeat() {
        FakeEngineServices services = new FakeEngineServices();
        FakePhysics physics = services.physics();
        physics.setGravity(0f, 0f);

        CollisionShape2D shape = box(0.2f, 0.2f);
        shape.offsetX = 0.5f;
        Transform2D pose = new Transform2D(0f, 5f);
        Scene scene =
                new Scene("offset-dynamic")
                        .add(new Node("crate").add(pose).add(new RigidBody2D()).add(shape));
        services.scenes().switchTo(scene);

        services.pipeline().runFrame(new IdleGame(), 1f / 60f);

        assertEquals(0f, pose.x, 1e-4f, "writeback must subtract offset so the node stays the author seat");
        assertEquals(5f, pose.y, 1e-4f);
        List<Body2D> atOffset = physics.overlapCircle(0.5f, 5f, 0.05f, -1);
        assertEquals(1, atOffset.size(), "body center stays at seat plus offset");
    }

    @Test
    void nestedDynamicWritebackKeepsLocalPoseUnderTheParent() {
        FakeEngineServices services = new FakeEngineServices();
        FakePhysics physics = services.physics();
        physics.setGravity(0f, 0f);

        Transform2D childPose = new Transform2D(1f, 0f);
        Node child =
                new Node("crate").add(childPose).add(new RigidBody2D()).add(box(1f, 1f));
        Node parent = new Node("parent").add(new Transform2D(2f, 0f)).addChild(child);
        services.scenes().switchTo(new Scene("nested-dynamic").add(parent));

        services.pipeline().runFrame(new IdleGame(), 1f / 60f);

        assertEquals(1f, childPose.x, 1e-4f, "DYNAMIC writeback must store local pose, not composed x=3");
        assertEquals(0f, childPose.y, 1e-4f);
        List<Body2D> atComposed = physics.overlapCircle(3f, 0f, 0.1f, -1);
        assertEquals(1, atComposed.size());
    }

    @Test
    void nestedStaticBodyFollowsAMovedParentToTheNewComposedCenter() {
        FakeEngineServices services = new FakeEngineServices();
        FakePhysics physics = services.physics();
        physics.setGravity(0f, 0f);

        Transform2D parentPose = new Transform2D(2f, 0f);
        Node child =
                new Node("floor")
                        .add(new Transform2D(1f, 0f))
                        .add(new StaticBody2D())
                        .add(box(1f, 1f));
        Node parent = new Node("parent").add(parentPose).addChild(child);
        services.scenes().switchTo(new Scene("moved-parent").add(parent));

        services.pipeline().runFrame(new IdleGame(), 1f / 60f);
        assertEquals(1, physics.overlapCircle(3f, 0f, 0.1f, -1).size());

        parentPose.x = 4f;
        services.pipeline().runFrame(new IdleGame(), 1f / 60f);

        assertEquals(
                1,
                physics.overlapCircle(5f, 0f, 0.1f, -1).size(),
                "nested body must sit at the composed center after the parent moves");
        assertEquals(0, physics.overlapCircle(3f, 0f, 0.1f, -1).size());
    }

    @Test
    void bodyNodeWithNoTransform2DIsLoggedOnce() {
        FakeEngineServices services = new FakeEngineServices();
        FakePhysics physics = services.physics();
        FakeLog log = services.log();

        Scene scene =
                new Scene("skip-log")
                        .add(new Node("orphan").add(new StaticBody2D()).add(box(1f, 1f)))
                        .add(
                                new Node("floor")
                                        .add(new Transform2D(0f, 0f))
                                        .add(new StaticBody2D())
                                        .add(box(20f, 1f)));
        services.scenes().switchTo(scene);

        services.pipeline().runFrame(new IdleGame(), 1f / 60f);
        assertEquals(1, physics.liveBodyCount());
        assertEquals(1, skipLogs(log), "missing Transform2D must log once");

        services.pipeline().runFrame(new IdleGame(), 1f / 60f);
        assertEquals(1, physics.liveBodyCount());
        assertEquals(1, skipLogs(log), "missing Transform2D must not log again on the next frame");
    }

    @Test
    void rotatedParentAppliesShapeOffsetInComposedSpace() {
        FakeEngineServices services = new FakeEngineServices();
        FakePhysics physics = services.physics();
        physics.setGravity(0f, 0f);

        Transform2D parentPose = new Transform2D(0f, 0f);
        parentPose.rotation = 90f;
        CollisionShape2D shape = box(0.2f, 0.2f);
        shape.offsetX = 0.5f;
        Node child =
                new Node("pad")
                        .add(new Transform2D(0f, 0f))
                        .add(new StaticBody2D())
                        .add(shape);
        Node parent = new Node("parent").add(parentPose).addChild(child);
        services.scenes().switchTo(new Scene("rotated-offset").add(parent));

        services.pipeline().runFrame(new IdleGame(), 1f / 60f);

        assertEquals(
                1,
                physics.overlapCircle(0f, 0.5f, 0.05f, -1).size(),
                "local offsetX 0.5 under a 90 degree parent must land at composed y=0.5");
        assertEquals(0, physics.overlapCircle(0.5f, 0f, 0.05f, -1).size());
    }

    private static int skipLogs(FakeLog log) {
        int count = 0;
        for (int i = 0; i < log.commands().size(); i++) {
            String message = log.commands().get(i).message;
            if (message != null && message.contains("Transform2D")) {
                count++;
            }
        }
        return count;
    }

    private static String spritesDemoJson() throws Exception {
        Path[] candidates =
                new Path[] {
                    Paths.get("..", "..", "samples", "sprites", "assets", "scenes", "demo.json"),
                    Paths.get("samples", "sprites", "assets", "scenes", "demo.json")
                };
        for (int i = 0; i < candidates.length; i++) {
            if (Files.isRegularFile(candidates[i])) {
                return new String(Files.readAllBytes(candidates[i]), StandardCharsets.UTF_8);
            }
        }
        throw new AssertionError("missing samples/sprites/assets/scenes/demo.json");
    }

    private static CollisionShape2D box(float width, float height) {
        CollisionShape2D shape = new CollisionShape2D();
        shape.kind = CollisionShapeKind.BOX;
        shape.width = width;
        shape.height = height;
        return shape;
    }

    private static int indexOf(List<FakePhysics.Command> commands, FakePhysics.Command.Kind kind) {
        for (int i = 0; i < commands.size(); i++) {
            if (commands.get(i).kind == kind) {
                return i;
            }
        }
        return -1;
    }

    private static FakePhysics.Command findKind(
            List<FakePhysics.Command> commands, FakePhysics.Command.Kind kind) {
        int index = indexOf(commands, kind);
        return index < 0 ? null : commands.get(index);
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
