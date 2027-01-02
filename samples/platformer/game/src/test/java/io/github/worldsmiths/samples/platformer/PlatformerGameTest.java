package io.github.worldsmiths.samples.platformer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.CharacterBody2D;
import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.FakeUi;
import io.github.worldsmiths.core.Key;
import io.github.worldsmiths.core.Node;
import io.github.worldsmiths.core.RectDraw;
import io.github.worldsmiths.core.Scene;
import io.github.worldsmiths.core.SceneWalk;
import io.github.worldsmiths.core.Sprite;
import io.github.worldsmiths.core.Transform2D;
import io.github.worldsmiths.core.physics.FakePhysics;
import io.github.worldsmiths.core.physics.RayHit2D;
import java.util.List;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import org.junit.jupiter.api.Test;

class PlatformerGameTest {

    @Test
    void createFindsNamedNodesAndBindsFourLiveBodiesAfterFirstFrame() throws IOException {
        FakeEngineServices services = seededServices();
        PlatformerGame game = new PlatformerGame();
        game.create(services);

        Scene scene = services.scenes().current();
        assertNotNull(scene, "create must load the platformer scene");
        assertNotNull(scene.find("player"), "find player must return the player node");
        assertNotNull(scene.find("floor"), "floor node must be present");
        assertNotNull(scene.find("platform"), "platform node must be present");
        assertNotNull(scene.find("coin"), "coin node must be present");
        assertNotNull(scene.find("cam"), "camera node must be present");

        FakePhysics physics = services.physics();
        services.pipeline().runFrame(game, 1f / 60f);
        assertEquals(4, physics.liveBodyCount(), "floor, platform, player, and coin must bind");

        game.dispose();
    }

    @Test
    void playerRestsOnFloorAndIsGroundedAfterSixtyFramesWithNoInput() throws IOException {
        FakeEngineServices services = seededServices();
        PlatformerGame game = new PlatformerGame();
        game.create(services);

        Scene scene = services.scenes().current();
        Node player = requireNode(scene, "player");
        Transform2D pose = player.get(Transform2D.class);
        CharacterBody2D body = player.get(CharacterBody2D.class);
        assertNotNull(pose);
        assertNotNull(body);

        for (int i = 0; i < 60; i++) {
            services.pipeline().runFrame(game, 1f / 60f);
        }

        // Floor center y=1, height 1 → top 1.5; player 1x1 rest y = 2.0
        assertEquals(2.0f, pose.y, 0.05f, "player y must rest on the floor");
        assertTrue(body.grounded, "player must be grounded after resting on the floor");

        game.dispose();
    }

    @Test
    void jumpRaisesPlayerYAndClearsGroundedWhileAirborne() throws IOException {
        FakeEngineServices services = seededServices();
        PlatformerGame game = new PlatformerGame();
        game.create(services);

        Scene scene = services.scenes().current();
        Node player = requireNode(scene, "player");
        Transform2D pose = player.get(Transform2D.class);
        CharacterBody2D body = player.get(CharacterBody2D.class);

        for (int i = 0; i < 60; i++) {
            services.pipeline().runFrame(game, 1f / 60f);
        }
        assertTrue(body.grounded, "precondition: player is grounded");
        float restY = pose.y;

        services.actions().setKeyDown(Key.SPACE, true);
        services.actions().tick();
        services.pipeline().runFrame(game, 1f / 60f);
        services.actions().setKeyDown(Key.SPACE, false);
        services.actions().tick();

        boolean rose = pose.y > restY + 0.05f;
        boolean leftGround = !body.grounded;
        for (int i = 0; i < 20; i++) {
            services.pipeline().runFrame(game, 1f / 60f);
            if (pose.y > restY + 0.05f) {
                rose = true;
            }
            if (!body.grounded) {
                leftGround = true;
            }
            if (rose && leftGround) {
                break;
            }
        }

        assertTrue(rose, "player y must rise above rest height after jump");
        assertTrue(leftGround, "grounded must become false while the player is in the air");
        assertFalse(body.grounded && pose.y <= restY + 0.05f);

        game.dispose();
    }

    @Test
    void movingPlatformChangesXAfterSixtyFrames() throws IOException {
        FakeEngineServices services = seededServices();
        PlatformerGame game = new PlatformerGame();
        game.create(services);

        Scene scene = services.scenes().current();
        Transform2D platform = requireNode(scene, "platform").get(Transform2D.class);
        assertNotNull(platform);
        float startX = platform.x;

        for (int i = 0; i < 60; i++) {
            services.pipeline().runFrame(game, 1f / 60f);
        }

        assertTrue(platform.x != startX, "platform x must differ from its start x after 60 frames");

        game.dispose();
    }

    @Test
    void walkingIntoCoinIncreasesScoreOnceWhileStillOverlapping() throws IOException {
        FakeEngineServices services = seededServices();
        PlatformerGame game = new PlatformerGame();
        game.create(services);

        for (int i = 0; i < 60; i++) {
            services.pipeline().runFrame(game, 1f / 60f);
        }
        assertEquals(0, game.score(), "score starts at 0");

        services.actions().setKeyDown(Key.RIGHT, true);
        boolean overlapped = false;
        for (int i = 0; i < 120; i++) {
            services.actions().tick();
            services.pipeline().runFrame(game, 1f / 60f);
            if (game.score() == 1) {
                overlapped = true;
                break;
            }
        }
        assertTrue(overlapped, "walking right into the coin must raise score to 1");
        assertEquals(1, game.score());

        for (int i = 0; i < 10; i++) {
            services.actions().tick();
            services.pipeline().runFrame(game, 1f / 60f);
        }
        assertEquals(1, game.score(), "score must stay 1 while still overlapping the coin");

        game.dispose();
    }

    @Test
    void downwardRayHitsFloorAndOverlayShowsScoreOrRay() throws IOException {
        FakeEngineServices services = seededServices();
        PlatformerGame game = new PlatformerGame();
        game.create(services);

        Scene scene = services.scenes().current();
        Transform2D playerPose = requireNode(scene, "player").get(Transform2D.class);
        Transform2D floorPose = requireNode(scene, "floor").get(Transform2D.class);

        for (int i = 0; i < 60; i++) {
            services.pipeline().runFrame(game, 1f / 60f);
        }

        RayHit2D hit =
                services.physics()
                        .raycast(
                                playerPose.x,
                                playerPose.y,
                                playerPose.x,
                                playerPose.y - 2f,
                                PlatformerGame.GROUND_MASK);
        assertTrue(hit.hit, "downward ray of length 2 with the ground mask must hit");
        assertTrue(
                Math.abs(hit.pointY - (floorPose.y + 0.5f)) <= 0.05f
                        || Math.abs(hit.pointX - floorPose.x) <= 10f,
                "ray hit must land on the floor");
        assertEquals("floor", game.lastRayHitName(), "hit must name the floor");

        game.renderOverlay();
        FakeUi.Command draw = lastDrawString(services.ui().commands());
        assertNotNull(draw, "overlay must draw the score or ray result");
        assertTrue(
                draw.text != null
                        && (draw.text.contains("score")
                                || draw.text.contains("Score")
                                || draw.text.contains("ray")
                                || draw.text.contains("floor")),
                "overlay must show score or ray: " + (draw.text == null ? "null" : draw.text));

        game.dispose();
    }

    @Test
    void playerAndCoinSpritesSitOnBodyCenters() throws IOException {
        FakeEngineServices services = seededServices();
        PlatformerGame game = new PlatformerGame();
        game.create(services);
        services.pipeline().runFrame(game, 1f / 60f);

        Scene scene = services.scenes().current();
        Node player = requireNode(scene, "player");
        Node coin = requireNode(scene, "coin");
        Sprite playerSprite = player.get(Sprite.class);
        Sprite coinSprite = coin.get(Sprite.class);
        assertNotNull(playerSprite);
        assertNotNull(coinSprite);
        assertEquals(0.5f, playerSprite.originX, 1e-5f);
        assertEquals(0.5f, playerSprite.originY, 1e-5f);

        List<RectDraw> draws = SceneWalk.collectDrawCommands(scene);
        assertSpriteOnBody(draws, player, playerSprite);
        assertSpriteOnBody(draws, coin, coinSprite);

        game.dispose();
    }

    private static void assertSpriteOnBody(List<RectDraw> draws, Node node, Sprite sprite) {
        Transform2D pose = node.get(Transform2D.class);
        RectDraw match = null;
        for (RectDraw draw : draws) {
            if (Math.abs(draw.width - sprite.width * SceneWalk.CELL_SIZE) < 0.5f
                    && Math.abs(draw.height - sprite.height * SceneWalk.CELL_SIZE) < 0.5f
                    && Math.abs(draw.r - sprite.r) < 0.01f
                    && Math.abs(draw.g - sprite.g) < 0.01f) {
                match = draw;
                break;
            }
        }
        assertNotNull(match, "missing sprite draw for " + node.name);
        float destCenterX = match.x - match.originX + match.width * 0.5f;
        float destCenterY = match.y - match.originY + match.height * 0.5f;
        float bodyCenterX = pose.x * SceneWalk.CELL_SIZE;
        float bodyCenterY = pose.y * SceneWalk.CELL_SIZE;
        assertEquals(bodyCenterX, destCenterX, 0.5f, node.name + " dest center x");
        assertEquals(bodyCenterY, destCenterY, 0.5f, node.name + " dest center y");
    }

    static FakeEngineServices seededServices() throws IOException {
        FakeEngineServices services = new FakeEngineServices();
        services.graphics().setSize(640, 480);
        services.files().putInternal("scenes/platformer.json", readSceneJson());
        services.ui().putFont("fonts/hud.fnt");
        return services;
    }

    static String readSceneJson() throws IOException {
        Path cwd = Paths.get("").toAbsolutePath().normalize();
        Path[] candidates =
                new Path[] {
                    cwd.resolve("../assets/scenes/platformer.json").normalize(),
                    cwd.resolve("assets/scenes/platformer.json"),
                    cwd.resolve("samples/platformer/assets/scenes/platformer.json")
                };
        for (Path candidate : candidates) {
            if (Files.isRegularFile(candidate)) {
                return new String(Files.readAllBytes(candidate), StandardCharsets.UTF_8);
            }
        }
        throw new IOException("missing platformer.json from " + cwd);
    }

    static Node requireNode(Scene scene, String name) {
        Node node = scene.find(name);
        assertNotNull(node, "missing node " + name);
        return node;
    }

    private static FakeUi.Command lastDrawString(List<FakeUi.Command> commands) {
        FakeUi.Command found = null;
        for (FakeUi.Command command : commands) {
            if (command.kind == FakeUi.Command.Kind.DRAW_STRING) {
                found = command;
            }
        }
        return found;
    }
}
