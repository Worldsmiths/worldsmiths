package io.github.worldsmiths.core.animation;

import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.FakeScheduleSeq;
import io.github.worldsmiths.core.Scene;
import io.github.worldsmiths.core.SceneOwnedResources;
import io.github.worldsmiths.core.Sprite;
import io.github.worldsmiths.core.Transform2D;
import io.github.worldsmiths.core.Transform3D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * Recording {@link Animation} for headless tests. Mutates bound component fields on {@link
 * #tickAll} (not record-only). Records TWEEN / PLAY / TICK / STOP / CLEAR with {@link
 * FakeScheduleSeq} scheduleIndex on TICK.
 */
public final class FakeAnimation implements Animation {
    private final FakeScheduleSeq scheduleSeq;
    private final List<Command> commands = new ArrayList<Command>();
    private final List<LivePlay> live = new ArrayList<LivePlay>();

    public FakeAnimation() {
        this(new FakeScheduleSeq());
    }

    /** Share {@code scheduleSeq} with FakePhysics / FakeParticles for cross-facade order. */
    public FakeAnimation(FakeScheduleSeq scheduleSeq) {
        if (scheduleSeq == null) {
            throw new IllegalArgumentException("scheduleSeq must be non-null");
        }
        this.scheduleSeq = scheduleSeq;
    }

    @Override
    public AnimationHandle tweenTransform2D(
            Transform2D target, float toX, float toY, float duration, Ease ease) {
        validateTween(target, duration);
        Ease curve = ease == null ? Ease.LINEAR : ease;
        float fromX = target.x;
        float fromY = target.y;
        LivePlay play =
                new LivePlay() {
                    @Override
                    void apply(float u) {
                        float t = applyEase(curve, u);
                        target.x = fromX + (toX - fromX) * t;
                        target.y = fromY + (toY - fromY) * t;
                    }

                    @Override
                    void applyEnd() {
                        target.x = toX;
                        target.y = toY;
                    }
                };
        play.ownedTarget = target;
        play.duration = duration;
        live.add(play);
        commands.add(Command.tween());
        return play;
    }

    @Override
    public AnimationHandle tweenSpriteAlpha(Sprite target, float toA, float duration, Ease ease) {
        validateTween(target, duration);
        Ease curve = ease == null ? Ease.LINEAR : ease;
        float fromA = target.a;
        LivePlay play =
                new LivePlay() {
                    @Override
                    void apply(float u) {
                        target.a = fromA + (toA - fromA) * applyEase(curve, u);
                    }

                    @Override
                    void applyEnd() {
                        target.a = toA;
                    }
                };
        play.ownedTarget = target;
        play.duration = duration;
        live.add(play);
        commands.add(Command.tween());
        return play;
    }

    @Override
    public AnimationHandle tweenSpriteTint(
            Sprite target, float toR, float toG, float toB, float toA, float duration, Ease ease) {
        validateTween(target, duration);
        Ease curve = ease == null ? Ease.LINEAR : ease;
        float fromR = target.r;
        float fromG = target.g;
        float fromB = target.b;
        float fromA = target.a;
        LivePlay play =
                new LivePlay() {
                    @Override
                    void apply(float u) {
                        float t = applyEase(curve, u);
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
        play.ownedTarget = target;
        play.duration = duration;
        live.add(play);
        commands.add(Command.tween());
        return play;
    }

    @Override
    public AnimationHandle tweenTransform3D(
            Transform3D target, float toX, float toY, float toZ, float duration, Ease ease) {
        validateTween(target, duration);
        Ease curve = ease == null ? Ease.LINEAR : ease;
        float fromX = target.x;
        float fromY = target.y;
        float fromZ = target.z;
        LivePlay play =
                new LivePlay() {
                    @Override
                    void apply(float u) {
                        float t = applyEase(curve, u);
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
        play.ownedTarget = target;
        play.duration = duration;
        live.add(play);
        commands.add(Command.tween());
        return play;
    }

    @Override
    public AnimationHandle playTransform2D(
            Transform2D target, Channel2D channel, KeyframeTrack track) {
        validateKeyed(target, channel, track);
        LivePlay play =
                new LivePlay() {
                    @Override
                    void apply(float u) {
                        float t = elapsed;
                        writeChannel2D(target, channel, track.sample(t));
                    }

                    @Override
                    void applyEnd() {
                        writeChannel2D(target, channel, track.sample(track.endTime()));
                    }
                };
        play.ownedTarget = target;
        play.duration = track.endTime();
        live.add(play);
        commands.add(Command.play());
        return play;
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
        play.ownedTarget = target;
        play.duration = track.endTime();
        live.add(play);
        commands.add(Command.play());
        return play;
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
        play.ownedTarget = target;
        play.duration = track.endTime();
        live.add(play);
        commands.add(Command.play());
        return play;
    }

    @Override
    public void tickAll(float delta) {
        if (delta < 0f) {
            delta = 0f;
        }
        boolean anyLive = false;
        for (int i = 0; i < live.size(); i++) {
            LivePlay play = live.get(i);
            if (!play.stopped) {
                anyLive = true;
                play.advance(delta);
            }
        }
        if (anyLive) {
            commands.add(Command.tick(delta, scheduleSeq.next()));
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
        commands.add(Command.clear());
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
                commands.add(Command.stop());
            }
        }
    }

    public List<Command> commands() {
        return Collections.unmodifiableList(commands);
    }

    /** Drop recorded commands without clearing live plays (test helper). */
    public void clearCommands() {
        commands.clear();
    }

    /** Retained live-set entries (test observation). Stopped/completed plays are not retained. */
    public int livePlayCount() {
        return live.size();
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

    private static float applyEase(Ease ease, float u) {
        if (u <= 0f) {
            return 0f;
        }
        if (u >= 1f) {
            return 1f;
        }
        if (ease == Ease.SMOOTH) {
            return u * u * (3f - 2f * u);
        }
        return u;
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
            commands.add(Command.stop());
        }
    }

    /** One recorded Animation call. */
    public static final class Command {
        public enum Kind {
            TWEEN,
            PLAY,
            TICK,
            STOP,
            CLEAR
        }

        public final Kind kind;
        public final float delta;
        /** Cross-facade schedule order; meaningful for {@link Kind#TICK}. */
        public final int scheduleIndex;

        private Command(Kind kind, float delta, int scheduleIndex) {
            this.kind = kind;
            this.delta = delta;
            this.scheduleIndex = scheduleIndex;
        }

        static Command tween() {
            return new Command(Kind.TWEEN, 0f, -1);
        }

        static Command play() {
            return new Command(Kind.PLAY, 0f, -1);
        }

        static Command tick(float delta, int scheduleIndex) {
            return new Command(Kind.TICK, delta, scheduleIndex);
        }

        static Command stop() {
            return new Command(Kind.STOP, 0f, -1);
        }

        static Command clear() {
            return new Command(Kind.CLEAR, 0f, -1);
        }
    }
}
