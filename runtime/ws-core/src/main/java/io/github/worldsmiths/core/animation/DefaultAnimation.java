package io.github.worldsmiths.core.animation;

import com.badlogic.gdx.math.Interpolation;
import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.Scene;
import io.github.worldsmiths.core.SceneOwnedResources;
import io.github.worldsmiths.core.Sprite;
import io.github.worldsmiths.core.Transform2D;
import io.github.worldsmiths.core.Transform3D;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Shared default {@link Animation} used by the GDX bag. Mutates bound {@link Transform2D} / {@link
 * Sprite} / {@link Transform3D} fields on {@link #tickAll}. Maps author {@link Ease} to LibGDX
 * {@link Interpolation} behind the firewall only — no Scene2D Actions and no GDX types on the
 * public author API.
 *
 * <p>Do not animate Dynamic physics bodies; drive kinematic (or non-physics) poses and hand off via
 * ticket {@code 06d}.
 */
public final class DefaultAnimation implements Animation {
    private final List<LivePlay> live = new ArrayList<LivePlay>();

    @Override
    public AnimationHandle tweenTransform2D(
            Transform2D target, float toX, float toY, float duration, Ease ease) {
        validateTween(target, duration);
        final Interpolation curve = interpolationFor(ease);
        final float fromX = target.x;
        final float fromY = target.y;
        LivePlay play =
                new LivePlay() {
                    @Override
                    void apply(float u) {
                        float t = curve.apply(u);
                        target.x = fromX + (toX - fromX) * t;
                        target.y = fromY + (toY - fromY) * t;
                    }

                    @Override
                    void applyEnd() {
                        target.x = toX;
                        target.y = toY;
                    }
                };
        return enqueue(play, target, duration);
    }

    @Override
    public AnimationHandle tweenSpriteAlpha(Sprite target, float toA, float duration, Ease ease) {
        validateTween(target, duration);
        final Interpolation curve = interpolationFor(ease);
        final float fromA = target.a;
        LivePlay play =
                new LivePlay() {
                    @Override
                    void apply(float u) {
                        target.a = fromA + (toA - fromA) * curve.apply(u);
                    }

                    @Override
                    void applyEnd() {
                        target.a = toA;
                    }
                };
        return enqueue(play, target, duration);
    }

    @Override
    public AnimationHandle tweenSpriteTint(
            Sprite target, float toR, float toG, float toB, float toA, float duration, Ease ease) {
        validateTween(target, duration);
        final Interpolation curve = interpolationFor(ease);
        final float fromR = target.r;
        final float fromG = target.g;
        final float fromB = target.b;
        final float fromA = target.a;
        LivePlay play =
                new LivePlay() {
                    @Override
                    void apply(float u) {
                        float t = curve.apply(u);
                        target.r = fromR + (toR - fromR) * t;
                        target.g = fromG + (toG - fromG) * t;
                        target.b = fromB + (toB - fromB) * t;
                        target.a = fromA + (toA - fromA) * t;
                    }

                    @Override
                    void applyEnd() {
                        target.r = toR;
                        target.g = toG;
                        target.b = toB;
                        target.a = toA;
                    }
                };
        return enqueue(play, target, duration);
    }

    @Override
    public AnimationHandle tweenTransform3D(
            Transform3D target, float toX, float toY, float toZ, float duration, Ease ease) {
        validateTween(target, duration);
        final Interpolation curve = interpolationFor(ease);
        final float fromX = target.x;
        final float fromY = target.y;
        final float fromZ = target.z;
        LivePlay play =
                new LivePlay() {
                    @Override
                    void apply(float u) {
                        float t = curve.apply(u);
                        target.x = fromX + (toX - fromX) * t;
                        target.y = fromY + (toY - fromY) * t;
                        target.z = fromZ + (toZ - fromZ) * t;
                    }

                    @Override
                    void applyEnd() {
                        target.x = toX;
                        target.y = toY;
                        target.z = toZ;
                    }
                };
        return enqueue(play, target, duration);
    }

    @Override
    public AnimationHandle playTransform2D(
            Transform2D target, Channel2D channel, KeyframeTrack track) {
        validateKeyed(target, channel, track);
        LivePlay play =
                new LivePlay() {
                    @Override
                    void apply(float u) {
                        writeChannel2D(target, channel, track.sample(elapsed));
                    }

                    @Override
                    void applyEnd() {
                        writeChannel2D(target, channel, track.sample(track.endTime()));
                    }
                };
        return enqueue(play, target, track.endTime());
    }

    @Override
    public AnimationHandle playSprite(Sprite target, SpriteChannel channel, KeyframeTrack track) {
        validateKeyed(target, channel, track);
        LivePlay play =
                new LivePlay() {
                    @Override
                    void apply(float u) {
                        writeSpriteChannel(target, channel, track.sample(elapsed));
                    }

                    @Override
                    void applyEnd() {
                        writeSpriteChannel(target, channel, track.sample(track.endTime()));
                    }
                };
        return enqueue(play, target, track.endTime());
    }

    @Override
    public AnimationHandle playTransform3D(
            Transform3D target, Channel3D channel, KeyframeTrack track) {
        validateKeyed(target, channel, track);
        LivePlay play =
                new LivePlay() {
                    @Override
                    void apply(float u) {
                        writeChannel3D(target, channel, track.sample(elapsed));
                    }

                    @Override
                    void applyEnd() {
                        writeChannel3D(target, channel, track.sample(track.endTime()));
                    }
                };
        return enqueue(play, target, track.endTime());
    }

    @Override
    public void tickAll(float delta) {
        if (delta < 0f) {
            delta = 0f;
        }
        for (int i = 0; i < live.size(); i++) {
            LivePlay play = live.get(i);
            if (!play.stopped) {
                play.advance(delta);
            }
        }
        for (int i = live.size() - 1; i >= 0; i--) {
            if (live.get(i).completed) {
                live.remove(i);
            }
        }
    }

    @Override
    public void clear() {
        for (int i = 0; i < live.size(); i++) {
            live.get(i).stopped = true;
        }
        live.clear();
    }

    @Override
    public void clearOwnedBy(Scene leaving) {
        Set<Object> owned = SceneOwnedResources.collect(leaving);
        if (owned.isEmpty()) {
            return;
        }
        for (int i = live.size() - 1; i >= 0; i--) {
            LivePlay play = live.get(i);
            if (owned.contains(play.ownedTarget)) {
                play.stopped = true;
                live.remove(i);
            }
        }
    }

    /** Retained live-set entries (test observation). Stopped/completed plays are not retained. */
    public int livePlayCount() {
        return live.size();
    }

    private AnimationHandle enqueue(LivePlay play, Object ownedTarget, float duration) {
        play.ownedTarget = ownedTarget;
        play.duration = duration;
        live.add(play);
        return play;
    }

    /** Firewall: author {@link Ease} → LibGDX {@link Interpolation}. */
    static Interpolation interpolationFor(Ease ease) {
        if (ease == Ease.SMOOTH) {
            return Interpolation.smooth;
        }
        // null and LINEAR both map to linear
        return Interpolation.linear;
    }

    private void validateTween(Object target, float duration) {
        if (target == null) {
            throw new EngineException("Animation tween requires a non-null target");
        }
        if (!(duration > 0f)) {
            throw new EngineException("Animation tween duration must be positive");
        }
    }

    private void validateKeyed(Object target, Object channel, KeyframeTrack track) {
        if (target == null) {
            throw new EngineException("Animation play requires a non-null target");
        }
        if (channel == null) {
            throw new EngineException("Animation play requires a non-null channel");
        }
        if (track == null || track.isEmpty()) {
            throw new EngineException("Animation play requires a non-empty KeyframeTrack");
        }
    }

    private static void writeChannel2D(Transform2D target, Channel2D channel, float value) {
        switch (channel) {
            case X:
                target.x = value;
                break;
            case Y:
                target.y = value;
                break;
            case ROTATION:
                target.rotation = value;
                break;
            case SCALE_X:
                target.scaleX = value;
                break;
            case SCALE_Y:
                target.scaleY = value;
                break;
            default:
                break;
        }
    }

    private static void writeSpriteChannel(Sprite target, SpriteChannel channel, float value) {
        switch (channel) {
            case R:
                target.r = value;
                break;
            case G:
                target.g = value;
                break;
            case B:
                target.b = value;
                break;
            case A:
                target.a = value;
                break;
            default:
                break;
        }
    }

    private static void writeChannel3D(Transform3D target, Channel3D channel, float value) {
        switch (channel) {
            case X:
                target.x = value;
                break;
            case Y:
                target.y = value;
                break;
            case Z:
                target.z = value;
                break;
            case ROTATION_X:
                target.rotationX = value;
                break;
            case ROTATION_Y:
                target.rotationY = value;
                break;
            case ROTATION_Z:
                target.rotationZ = value;
                break;
            case SCALE:
                target.scale = value;
                break;
            case R:
                target.r = value;
                break;
            case G:
                target.g = value;
                break;
            case B:
                target.b = value;
                break;
            case A:
                target.a = value;
                break;
            default:
                break;
        }
    }

    private abstract class LivePlay implements AnimationHandle {
        Object ownedTarget;
        float duration;
        float elapsed;
        boolean stopped;
        boolean completed;

        void advance(float delta) {
            if (stopped || completed) {
                return;
            }
            elapsed += delta;
            if (elapsed >= duration) {
                applyEnd();
                completed = true;
                return;
            }
            float u = duration <= 0f ? 1f : elapsed / duration;
            apply(u);
        }

        abstract void apply(float u);

        abstract void applyEnd();

        @Override
        public void stop() {
            if (stopped || completed) {
                return;
            }
            stopped = true;
            live.remove(this);
        }
    }
}
