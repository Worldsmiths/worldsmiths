package io.github.worldsmiths.samples.platformer;

import io.github.worldsmiths.core.Actions;
import io.github.worldsmiths.core.Area2D;
import io.github.worldsmiths.core.CharacterBody2D;
import io.github.worldsmiths.core.Controls;
import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.Font;
import io.github.worldsmiths.core.Input;
import io.github.worldsmiths.core.Key;
import io.github.worldsmiths.core.Node;
import io.github.worldsmiths.core.PadButton;
import io.github.worldsmiths.core.Scene;
import io.github.worldsmiths.core.Transform2D;
import io.github.worldsmiths.core.WorldsmithsGame;
import io.github.worldsmiths.core.physics.RayHit2D;
import io.github.worldsmiths.core.ui.Insets;

/**
 * Scene-authored 2D platformer: loads {@code scenes/platformer.json}, finds named bodies, and
 * keeps game sources GDX-free.
 */
public final class PlatformerGame implements WorldsmithsGame {

    static final String SCENE_PATH = "scenes/platformer.json";
    static final String HUD_FONT = "fonts/hud.fnt";
    static final float JUMP_VELOCITY = 12f;
    static final float MOVE_SPEED = 6f;
    static final float PLATFORM_SPEED = 2f;
    static final float PLATFORM_MIN_X = 11f;
    static final float PLATFORM_MAX_X = 15f;
    /** Layer 0 bit: floor and platform. Coin is a sensor on layer 2. */
    static final int GROUND_MASK = 1;
    static final float RAY_LENGTH = 2f;
    static final float HUD_SIZE_PX = 18f;
    static final float HUD_PAD = 8f;
    static final float HUD_BASELINE = 24f;

    private EngineServices services;
    private Scene scene;
    private CharacterBody2D playerBody;
    private Transform2D playerPose;
    private Transform2D floorPose;
    private Area2D coinArea;
    private Transform2D platformPose;
    private float platformDir = 1f;
    private int score;
    private Font hudFont;
    private RayHit2D lastRay = RayHit2D.MISS;
    private String lastRayHitName = "";

    @Override
    public void create(EngineServices services) {
        if (services == null) {
            throw new NullPointerException("services");
        }
        this.services = services;
        bindDefaultActions(services.actions());
        services.scenes().load(SCENE_PATH);
        scene = services.scenes().current();
        Node player = scene.find("player");
        playerBody = player == null ? null : player.get(CharacterBody2D.class);
        playerPose = player == null ? null : player.get(Transform2D.class);
        Node floor = scene.find("floor");
        floorPose = floor == null ? null : floor.get(Transform2D.class);
        Node coin = scene.find("coin");
        coinArea = coin == null ? null : coin.get(Area2D.class);
        Node platform = scene.find("platform");
        platformPose = platform == null ? null : platform.get(Transform2D.class);
        hudFont = services.ui().createFont(HUD_FONT);
        services.graphics().setTitle("Platformer");
    }

    @Override
    public void update(float delta) {
        if (services == null) {
            return;
        }
        movePlatform(delta);
        if (playerBody != null) {
            float vx = 0f;
            if (services.actions().isDown("move_right") || touchMoveRight()) {
                vx += MOVE_SPEED;
            }
            if (services.actions().isDown("move_left") || touchMoveLeft()) {
                vx -= MOVE_SPEED;
            }
            playerBody.velocityX = vx;
            if ((services.actions().justPressed("jump") || touchJump()) && playerBody.grounded) {
                playerBody.velocityY = JUMP_VELOCITY;
            } else {
                // Zero author Y so Fake/GDX keep the current vertical velocity and apply gravity.
                playerBody.velocityY = 0f;
            }
        }
        castGroundRay();
    }

    @Override
    public void render() {
        collectCoin();
        castGroundRay();
    }

    @Override
    public void renderOverlay() {
        if (services == null || hudFont == null) {
            return;
        }
        Insets insets = services.graphics().safeInsets();
        hudFont.setColor(1f, 1f, 1f, 1f);
        String ray = lastRay.hit ? "ray: " + lastRayHitName : "ray: miss";
        hudFont.drawString(
                "score: " + score + "  " + ray,
                insets.left + HUD_PAD,
                services.graphics().getHeight() - insets.top - HUD_BASELINE,
                HUD_SIZE_PX);
    }

    @Override
    public void dispose() {
        if (hudFont != null) {
            hudFont.dispose();
            hudFont = null;
        }
    }

    private void collectCoin() {
        if (coinArea == null) {
            return;
        }
        boolean entered =
                playerBody != null && playerBody.body != null
                        ? coinArea.justEntered(playerBody.body)
                        : coinArea.justEntered();
        if (entered && score == 0) {
            score = 1;
        }
    }

    private void castGroundRay() {
        lastRay = RayHit2D.MISS;
        lastRayHitName = "";
        if (services == null || playerPose == null) {
            return;
        }
        lastRay =
                services.physics()
                        .raycast(
                                playerPose.x,
                                playerPose.y,
                                playerPose.x,
                                playerPose.y - RAY_LENGTH,
                                GROUND_MASK);
        if (lastRay.hit && hitsFloor(lastRay)) {
            lastRayHitName = "floor";
        } else if (lastRay.hit) {
            lastRayHitName = "solid";
        }
    }

    private boolean hitsFloor(RayHit2D hit) {
        if (floorPose == null) {
            return false;
        }
        float halfW = 10f;
        float top = floorPose.y + 0.5f;
        return hit.pointX >= floorPose.x - halfW
                && hit.pointX <= floorPose.x + halfW
                && Math.abs(hit.pointY - top) <= 0.15f;
    }

    private boolean touchMoveLeft() {
        Input in = services.input();
        int width = services.graphics().getWidth();
        return in.isTouched() && width > 0 && in.getX() < width / 3;
    }

    private boolean touchMoveRight() {
        Input in = services.input();
        int width = services.graphics().getWidth();
        return in.isTouched() && width > 0 && in.getX() > (width * 2) / 3;
    }

    private boolean touchJump() {
        Input in = services.input();
        int width = services.graphics().getWidth();
        int x = in.getX();
        return in.justTouched() && width > 0 && x >= width / 3 && x <= (width * 2) / 3;
    }

    private void movePlatform(float delta) {
        if (platformPose == null) {
            return;
        }
        platformPose.x += platformDir * PLATFORM_SPEED * delta;
        if (platformPose.x >= PLATFORM_MAX_X) {
            platformPose.x = PLATFORM_MAX_X;
            platformDir = -1f;
        } else if (platformPose.x <= PLATFORM_MIN_X) {
            platformPose.x = PLATFORM_MIN_X;
            platformDir = 1f;
        }
    }

    /** Package-visible for headless tests. */
    Scene retainedScene() {
        return scene;
    }

    /** Package-visible for headless tests. */
    int score() {
        return score;
    }

    /** Package-visible for headless tests. */
    String lastRayHitName() {
        return lastRayHitName;
    }

    private static void bindDefaultActions(Actions actions) {
        actions.bind(
                "move_left",
                Controls.key(Key.LEFT),
                Controls.key(Key.A),
                Controls.gamepadButton(PadButton.DPAD_LEFT));
        actions.bind(
                "move_right",
                Controls.key(Key.RIGHT),
                Controls.key(Key.D),
                Controls.gamepadButton(PadButton.DPAD_RIGHT));
        actions.bind(
                "jump",
                Controls.key(Key.SPACE),
                Controls.key(Key.UP),
                Controls.key(Key.W),
                Controls.gamepadButton(PadButton.A));
    }
}
