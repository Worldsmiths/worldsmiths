package io.github.worldsmiths.core.animation;

import io.github.worldsmiths.core.Scene;
import io.github.worldsmiths.core.Sprite;
import io.github.worldsmiths.core.Transform2D;
import io.github.worldsmiths.core.Transform3D;

/**
 * Bag-owned tween / keyed-play facade over live {@link Transform2D}, {@link Sprite}, and {@link
 * Transform3D} fields. Engine advances live plays once per {@code pipeline().runFrame} after
 * physics and before particles. Create fails closed with {@link
 * io.github.worldsmiths.core.EngineException}; {@link AnimationHandle#stop()} is idempotent.
 */
public interface Animation {

    AnimationHandle tweenTransform2D(
            Transform2D target, float toX, float toY, float duration, Ease ease);

    AnimationHandle tweenSpriteAlpha(Sprite target, float toA, float duration, Ease ease);

    AnimationHandle tweenSpriteTint(
            Sprite target, float toR, float toG, float toB, float toA, float duration, Ease ease);

    AnimationHandle tweenTransform3D(
            Transform3D target, float toX, float toY, float toZ, float duration, Ease ease);

    AnimationHandle playTransform2D(Transform2D target, Channel2D channel, KeyframeTrack track);

    AnimationHandle playSprite(Sprite target, SpriteChannel channel, KeyframeTrack track);

    AnimationHandle playTransform3D(Transform3D target, Channel3D channel, KeyframeTrack track);

    /**
     * Engine-owned advance of live plays. Invoked once per frame after physics by the shared
     * pipeline schedule — authors do not call this.
     */
    void tickAll(float delta);

    /** Cancel all live plays (cascade teardown peer). Idempotent. */
    void clear();

    /**
     * Cancel live plays whose targets are {@link Transform2D} / {@link Sprite} / {@link
     * Transform3D} components under {@code leaving}. Idempotent for null / unknown leaving.
     */
    void clearOwnedBy(Scene leaving);
}
