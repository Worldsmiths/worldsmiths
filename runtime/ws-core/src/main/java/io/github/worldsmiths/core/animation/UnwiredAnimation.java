package io.github.worldsmiths.core.animation;

import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.Sprite;
import io.github.worldsmiths.core.Transform2D;
import io.github.worldsmiths.core.Transform3D;

/**
 * Temporary GDX-bag placeholder until DefaultAnimation (T3). Fail-closed: every author create
 * throws; tick/clear are no-ops.
 */
public final class UnwiredAnimation implements Animation {

    private static final String MSG = "Animation is not wired on this bag yet (pending T3)";

    @Override
    public AnimationHandle tweenTransform2D(
            Transform2D target, float toX, float toY, float duration, Ease ease) {
        throw new EngineException(MSG);
    }

    @Override
    public AnimationHandle tweenSpriteAlpha(Sprite target, float toA, float duration, Ease ease) {
        throw new EngineException(MSG);
    }

    @Override
    public AnimationHandle tweenSpriteTint(
            Sprite target, float toR, float toG, float toB, float toA, float duration, Ease ease) {
        throw new EngineException(MSG);
    }

    @Override
    public AnimationHandle tweenTransform3D(
            Transform3D target, float toX, float toY, float toZ, float duration, Ease ease) {
        throw new EngineException(MSG);
    }

    @Override
    public AnimationHandle playTransform2D(
            Transform2D target, Channel2D channel, KeyframeTrack track) {
        throw new EngineException(MSG);
    }

    @Override
    public AnimationHandle playSprite(Sprite target, SpriteChannel channel, KeyframeTrack track) {
        throw new EngineException(MSG);
    }

    @Override
    public AnimationHandle playTransform3D(
            Transform3D target, Channel3D channel, KeyframeTrack track) {
        throw new EngineException(MSG);
    }

    @Override
    public void tickAll(float delta) {}

    @Override
    public void clear() {}
}
