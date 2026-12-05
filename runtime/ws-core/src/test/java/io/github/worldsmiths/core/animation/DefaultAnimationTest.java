package io.github.worldsmiths.core.animation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.Transform2D;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import org.junit.jupiter.api.Test;

class DefaultAnimationTest {

    @Test
    void badBindFailsClosedWithNoLivePlay() {
        DefaultAnimation animation = new DefaultAnimation();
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
        assertEquals(1f, pose.x, 1e-5f);
        assertEquals(2f, pose.y, 1e-5f);
    }

    @Test
    void tweenTransform2DLinearReachesEndViaTickAll() {
        DefaultAnimation animation = new DefaultAnimation();
        Transform2D pose = new Transform2D(0f, 0f);

        animation.tweenTransform2D(pose, 5f, 2f, 1f, Ease.LINEAR);
        for (int i = 0; i < 60; i++) {
            animation.tickAll(1f / 60f);
        }

        assertEquals(5f, pose.x, 1e-3f);
        assertEquals(2f, pose.y, 1e-3f);
    }

    @Test
    void midTweenDoubleStopLeavesFieldsFrozenOnFurtherTicks() {
        DefaultAnimation animation = new DefaultAnimation();
        Transform2D pose = new Transform2D(0f, 0f);
        AnimationHandle handle = animation.tweenTransform2D(pose, 10f, 0f, 1f, Ease.LINEAR);

        for (int i = 0; i < 15; i++) {
            animation.tickAll(1f / 60f);
        }
        float midX = pose.x;
        assertTrue(midX > 0f && midX < 10f, "precondition: mid-tween value");

        handle.stop();
        handle.stop();

        float frozenX = pose.x;
        assertEquals(midX, frozenX, 1e-5f);
        assertEquals(0, animation.livePlayCount(), "stop must drop the play from the live set");

        for (int i = 0; i < 30; i++) {
            animation.tickAll(1f / 60f);
        }
        assertEquals(frozenX, pose.x, 1e-5f);
        assertEquals(0f, pose.y, 1e-5f);
        assertEquals(0, animation.livePlayCount());
    }

    @Test
    void smoothEaseReachesEndAndDiffersFromLinearEarlyOn() {
        DefaultAnimation linearAnim = new DefaultAnimation();
        DefaultAnimation smoothAnim = new DefaultAnimation();
        Transform2D linearPose = new Transform2D(0f, 0f);
        Transform2D smoothPose = new Transform2D(0f, 0f);

        linearAnim.tweenTransform2D(linearPose, 10f, 0f, 1f, Ease.LINEAR);
        smoothAnim.tweenTransform2D(smoothPose, 10f, 0f, 1f, Ease.SMOOTH);

        // ~0.25s: linear ≈ 2.5; Interpolation.smooth(0.25) ≈ 0.156 → ≈ 1.56
        for (int i = 0; i < 15; i++) {
            linearAnim.tickAll(1f / 60f);
            smoothAnim.tickAll(1f / 60f);
        }
        assertTrue(
                Math.abs(linearPose.x - smoothPose.x) > 0.5f,
                "SMOOTH mid-curve must differ from LINEAR");

        for (int i = 0; i < 45; i++) {
            smoothAnim.tickAll(1f / 60f);
        }
        assertEquals(10f, smoothPose.x, 1e-3f);
    }

    @Test
    void keyedPlayHitsValueAtKeyTimeViaTickAll() {
        DefaultAnimation animation = new DefaultAnimation();
        Transform2D pose = new Transform2D(0f, 0f);
        KeyframeTrack xTrack = KeyframeTrack.floats(0f, 0f, 0.5f, 3f, 1f, 5f);

        animation.playTransform2D(pose, Channel2D.X, xTrack);
        for (int i = 0; i < 30; i++) {
            animation.tickAll(1f / 60f);
        }

        assertEquals(3f, pose.x, 1e-3f);
    }

    @Test
    void publicAuthorAnimationTypesDoNotExposeGdxTypes() {
        Class<?>[] authorTypes =
                new Class<?>[] {
                    Animation.class,
                    AnimationHandle.class,
                    Ease.class,
                    KeyframeTrack.class,
                    Channel2D.class,
                    SpriteChannel.class,
                    Channel3D.class
                };
        for (Class<?> type : authorTypes) {
            assertFalse(
                    type.getName().startsWith("com.badlogic.gdx"),
                    type.getName() + " must stay off GDX package");
            for (Method method : type.getDeclaredMethods()) {
                if (!Modifier.isPublic(method.getModifiers())) {
                    continue;
                }
                assertFalse(
                        method.getReturnType().getName().startsWith("com.badlogic.gdx"),
                        type.getSimpleName() + "#" + method.getName() + " return leaks GDX");
                for (Class<?> param : method.getParameterTypes()) {
                    assertFalse(
                            param.getName().startsWith("com.badlogic.gdx"),
                            type.getSimpleName() + "#" + method.getName() + " param leaks GDX");
                }
            }
        }
    }
}
