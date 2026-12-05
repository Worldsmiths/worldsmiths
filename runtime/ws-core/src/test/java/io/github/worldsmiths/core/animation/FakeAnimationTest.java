package io.github.worldsmiths.core.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.Transform2D;
import io.github.worldsmiths.core.WorldsmithsGame;
import java.util.List;
import org.junit.jupiter.api.Test;

class FakeAnimationTest {

    @Test
    void tweenTransform2DReachesEndViaRunFrameAndRecordsTick() {
        FakeEngineServices services = new FakeEngineServices();
        FakeAnimation animation = services.animation();
        Transform2D pose = new Transform2D(0f, 0f);

        animation.tweenTransform2D(pose, 5f, 2f, 1f, Ease.LINEAR);
        animation.clearCommands();

        IdleGame idle = new IdleGame();
        for (int i = 0; i < 60; i++) {
            services.pipeline().runFrame(idle, 1f / 60f);
        }

        assertEquals(5f, pose.x, 1e-3f);
        assertEquals(2f, pose.y, 1e-3f);
        assertNotNull(findFirst(animation.commands(), FakeAnimation.Command.Kind.TICK));
        assertTrue(countKind(animation.commands(), FakeAnimation.Command.Kind.TICK) >= 1);
    }

    @Test
    void keyedPlayHitsValueAtKeyTimeViaRunFrameAndRecordsTick() {
        FakeEngineServices services = new FakeEngineServices();
        FakeAnimation animation = services.animation();
        Transform2D pose = new Transform2D(0f, 0f);
        KeyframeTrack xTrack = KeyframeTrack.floats(0f, 0f, 0.5f, 3f, 1f, 5f);

        animation.playTransform2D(pose, Channel2D.X, xTrack);
        animation.clearCommands();

        IdleGame idle = new IdleGame();
        // 30 frames × 1/60 ≈ 0.5s → key value 3f
        for (int i = 0; i < 30; i++) {
            services.pipeline().runFrame(idle, 1f / 60f);
        }

        assertEquals(3f, pose.x, 1e-3f);
        assertNotNull(findFirst(animation.commands(), FakeAnimation.Command.Kind.TICK));
    }

    @Test
    void badBindFailsClosedWithNoLivePlay() {
        FakeAnimation animation = new FakeEngineServices().animation();
        Transform2D pose = new Transform2D(1f, 2f);

        assertThrows(
                EngineException.class,
                () -> animation.tweenTransform2D(null, 5f, 2f, 1f, Ease.LINEAR));
        assertThrows(
                EngineException.class,
                () -> animation.tweenTransform2D(pose, 5f, 2f, 0f, Ease.LINEAR));
        assertThrows(
                EngineException.class,
                () -> animation.tweenTransform2D(pose, 5f, 2f, -1f, Ease.LINEAR));
        assertThrows(
                EngineException.class,
                () -> animation.playTransform2D(pose, Channel2D.X, null));
        assertThrows(
                EngineException.class,
                () -> animation.playTransform2D(pose, Channel2D.X, KeyframeTrack.empty()));
        assertThrows(
                EngineException.class,
                () -> animation.playTransform2D(null, Channel2D.X, KeyframeTrack.floats(0f, 1f)));

        assertEquals(0, animation.livePlayCount());
        assertTrue(animation.commands().isEmpty());
        assertEquals(1f, pose.x, 1e-5f);
        assertEquals(2f, pose.y, 1e-5f);
    }

    @Test
    void midTweenDoubleStopLeavesFieldsFrozenOnFurtherFrames() {
        FakeEngineServices services = new FakeEngineServices();
        FakeAnimation animation = services.animation();
        Transform2D pose = new Transform2D(0f, 0f);
        AnimationHandle handle = animation.tweenTransform2D(pose, 10f, 0f, 1f, Ease.LINEAR);

        IdleGame idle = new IdleGame();
        for (int i = 0; i < 15; i++) {
            services.pipeline().runFrame(idle, 1f / 60f);
        }
        float midX = pose.x;
        assertTrue(midX > 0f && midX < 10f, "precondition: mid-tween value");

        handle.stop();
        handle.stop();

        float frozenX = pose.x;
        assertEquals(midX, frozenX, 1e-5f);
        assertEquals(0, animation.livePlayCount(), "stop must drop the play from the live set");

        for (int i = 0; i < 30; i++) {
            services.pipeline().runFrame(idle, 1f / 60f);
        }
        assertEquals(frozenX, pose.x, 1e-5f);
        assertEquals(0f, pose.y, 1e-5f);
        assertEquals(0, animation.livePlayCount());
    }

    private static FakeAnimation.Command findFirst(
            List<FakeAnimation.Command> commands, FakeAnimation.Command.Kind kind) {
        for (int i = 0; i < commands.size(); i++) {
            if (commands.get(i).kind == kind) {
                return commands.get(i);
            }
        }
        return null;
    }

    private static int countKind(List<FakeAnimation.Command> commands, FakeAnimation.Command.Kind kind) {
        int n = 0;
        for (int i = 0; i < commands.size(); i++) {
            if (commands.get(i).kind == kind) {
                n++;
            }
        }
        return n;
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
