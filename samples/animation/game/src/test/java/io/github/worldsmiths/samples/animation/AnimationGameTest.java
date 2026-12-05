package io.github.worldsmiths.samples.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.animation.FakeAnimation;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Headless animation sample: create starts engine tween + keyed + Transform3D plays; Fake {@code
 * runFrame} proves fields move without sample {@code update} owning the lerp.
 */
class AnimationGameTest {

    @Test
    void createAndRunFramesMove2dAnd3dWithoutUpdateLerp() {
        FakeEngineServices services = new FakeEngineServices();
        services.graphics().setSize(800, 600);

        AnimationGame game = new AnimationGame();
        game.create(services);

        assertNotNull(game.tweenPose(), "create should bind a Transform2D tween target");
        assertNotNull(game.tintSprite(), "create should bind a Sprite keyed target");
        assertNotNull(game.cubePose(), "create should bind a Transform3D target");

        float tweenX0 = game.tweenPose().x;
        float tweenY0 = game.tweenPose().y;
        float tintA0 = game.tintSprite().a;
        float cubeX0 = game.cubePose().x;

        // update alone must not lerp driven fields (engine animation owns writeback).
        game.update(1f);
        assertEquals(tweenX0, game.tweenPose().x, 1e-6f);
        assertEquals(tweenY0, game.tweenPose().y, 1e-6f);
        assertEquals(tintA0, game.tintSprite().a, 1e-6f);
        assertEquals(cubeX0, game.cubePose().x, 1e-6f);

        FakeAnimation animation = services.animation();
        assertTrue(containsKind(animation.commands(), FakeAnimation.Command.Kind.TWEEN));
        assertTrue(containsKind(animation.commands(), FakeAnimation.Command.Kind.PLAY));
        animation.clearCommands();

        int halfFrames =
                Math.round(AnimationGame.TWEEN_DURATION_SEC * 60f * 0.5f);
        int remainingFrames =
                Math.round(AnimationGame.TWEEN_DURATION_SEC * 60f) - halfFrames;
        for (int i = 0; i < halfFrames; i++) {
            services.pipeline().runFrame(game, 1f / 60f);
        }
        assertEquals(
                AnimationGame.TINT_KEY_MID_A,
                game.tintSprite().a,
                0.08f,
                "keyed sprite alpha should hit the mid key");
        assertTrue(
                game.tweenPose().x > tweenX0 + 0.5f,
                "2D tween should have advanced by mid duration");
        assertTrue(
                game.cubePose().x > cubeX0 + 0.3f,
                "Transform3D tween should have advanced by mid duration");

        for (int i = 0; i < remainingFrames; i++) {
            services.pipeline().runFrame(game, 1f / 60f);
        }

        assertEquals(AnimationGame.TWEEN_TO_X, game.tweenPose().x, 0.05f);
        assertEquals(AnimationGame.TWEEN_TO_Y, game.tweenPose().y, 0.05f);
        assertEquals(1f, game.tintSprite().a, 0.05f);
        assertEquals(AnimationGame.CUBE_TO_X, game.cubePose().x, 0.05f);
        assertTrue(
                containsKind(animation.commands(), FakeAnimation.Command.Kind.TICK),
                "pipeline runFrame must tick animation");
        assertTrue(
                countKind(animation.commands(), FakeAnimation.Command.Kind.TICK)
                        >= halfFrames + remainingFrames);

        game.dispose();
    }

    private static boolean containsKind(
            List<FakeAnimation.Command> commands, FakeAnimation.Command.Kind kind) {
        return countKind(commands, kind) > 0;
    }

    private static int countKind(
            List<FakeAnimation.Command> commands, FakeAnimation.Command.Kind kind) {
        int count = 0;
        for (int i = 0; i < commands.size(); i++) {
            if (commands.get(i).kind == kind) {
                count++;
            }
        }
        return count;
    }
}
