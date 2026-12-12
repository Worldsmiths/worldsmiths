package io.github.worldsmiths.core.physics;

import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.FakeScheduleSeq;
import io.github.worldsmiths.core.Scene;
import io.github.worldsmiths.core.SceneOwnedResources;
import io.github.worldsmiths.core.Transform2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * Recording {@link Physics} for headless tests. Records CREATE / STEP / DISPOSE / CLEAR (and thin
 * contact probes) and mutates bound DYNAMIC {@link Transform2D} x/y only under fixed dt (no angular
 * DOF) so N×{@code 1/60} proves collide-then-rest on a STATIC floor without natives. Re-reads STATIC
 * transforms each substep; applies {@code metersPerCell} to force/impulse like GDX.
 */
public final class FakePhysics implements Physics {
    private final FakeScheduleSeq scheduleSeq;
    private final List<Command> commands = new ArrayList<Command>();
    private final List<FakeBody2D> live = new ArrayList<FakeBody2D>();
    private float gravityX;
    private float gravityY = -20f;
    private float metersPerCell = DEFAULT_METERS_PER_CELL;
    private float accumulator;

    public FakePhysics() {
        this(new FakeScheduleSeq());
    }

    /** Share {@code scheduleSeq} with {@link io.github.worldsmiths.core.particles.FakeParticles} for cross-facade order. */
    public FakePhysics(FakeScheduleSeq scheduleSeq) {
        if (scheduleSeq == null) {
            throw new IllegalArgumentException("scheduleSeq must be non-null");
        }
        this.scheduleSeq = scheduleSeq;
    }

    @Override
    public Body2D createBody2D(Body2DConfig config, Transform2D transform) {
        validateCreate(config, transform);
        FakeBody2D body = new FakeBody2D(config, transform);
        live.add(body);
        commands.add(Command.create(config.mode(), config.boxWidth(), config.boxHeight()));
        return body;
    }

    private void validateCreate(Body2DConfig config, Transform2D transform) {
        if (transform == null) {
            throw new EngineException("Body2D requires a non-null Transform2D");
        }
        if (config == null) {
            throw new EngineException("Body2D requires a non-null Body2DConfig");
        }
        if (config.mode() == null) {
            throw new EngineException("Body2D requires a BodyMode");
        }
        if (!(config.boxWidth() > 0f) || !(config.boxHeight() > 0f)) {
            throw new EngineException("Body2D box size must be positive");
        }
        if (!(config.density() > 0f)) {
            throw new EngineException("Body2D density must be positive");
        }
        if (!(metersPerCell > 0f)) {
            throw new EngineException("metersPerCell must be positive");
        }
    }

    @Override
    public void setGravity(float gravityX, float gravityY) {
        this.gravityX = gravityX;
        this.gravityY = gravityY;
    }

    @Override
    public float gravityX() {
        return gravityX;
    }

    @Override
    public float gravityY() {
        return gravityY;
    }

    @Override
    public void setMetersPerCell(float metersPerCell) {
        if (!(metersPerCell > 0f)) {
            throw new EngineException("metersPerCell must be positive");
        }
        this.metersPerCell = metersPerCell;
    }

    @Override
    public float metersPerCell() {
        return metersPerCell;
    }

    @Override
    public void step(float delta) {
        if (delta < 0f) {
            delta = 0f;
        }
        accumulator += delta;
        int guard = 0;
        while (accumulator + 1e-8f >= FIXED_DT && guard < 8) {
            fixedStep(FIXED_DT);
            accumulator -= FIXED_DT;
            guard++;
            commands.add(Command.step(FIXED_DT, scheduleSeq.next()));
        }
    }

    private void fixedStep(float dt) {
        syncStaticFromTransforms();
        for (int i = 0; i < live.size(); i++) {
            live.get(i).integrate(dt, gravityX, gravityY);
        }
        resolveCollisions();
        for (int i = 0; i < live.size(); i++) {
            live.get(i).writeback();
        }
    }

    /** Match Gdx: author owns STATIC pose — re-read bound transform before each fixed substep. */
    private void syncStaticFromTransforms() {
        for (int i = 0; i < live.size(); i++) {
            live.get(i).syncStaticFromTransform();
        }
    }

    private void resolveCollisions() {
        for (int i = 0; i < live.size(); i++) {
            FakeBody2D a = live.get(i);
            for (int j = i + 1; j < live.size(); j++) {
                FakeBody2D b = live.get(j);
                separate(a, b);
            }
        }
    }

    private static void separate(FakeBody2D a, FakeBody2D b) {
        float dx = b.x - a.x;
        float dy = b.y - a.y;
        float overlapX = (a.halfW + b.halfW) - Math.abs(dx);
        float overlapY = (a.halfH + b.halfH) - Math.abs(dy);
        if (overlapX <= 0f || overlapY <= 0f) {
            return;
        }
        boolean aDynamic = a.mode == BodyMode.DYNAMIC;
        boolean bDynamic = b.mode == BodyMode.DYNAMIC;
        if (!aDynamic && !bDynamic) {
            return;
        }
        if (overlapX < overlapY) {
            float sign = dx < 0f ? -1f : 1f;
            float push = overlapX;
            if (aDynamic && bDynamic) {
                a.x -= sign * push * 0.5f;
                b.x += sign * push * 0.5f;
                float av = a.vx;
                float bv = b.vx;
                a.vx = bv;
                b.vx = av;
            } else if (aDynamic) {
                a.x -= sign * push;
                a.vx = 0f;
            } else {
                b.x += sign * push;
                b.vx = 0f;
            }
        } else {
            float sign = dy < 0f ? -1f : 1f;
            float push = overlapY;
            if (aDynamic && bDynamic) {
                a.y -= sign * push * 0.5f;
                b.y += sign * push * 0.5f;
                float relative = b.vy - a.vy;
                if (sign * relative < 0f) {
                    float av = a.vy;
                    float bv = b.vy;
                    a.vy = bv;
                    b.vy = av;
                }
            } else if (aDynamic) {
                a.y -= sign * push;
                if (sign * a.vy > 0f) {
                    a.vy = 0f;
                }
            } else {
                b.y += sign * push;
                if (sign * b.vy < 0f) {
                    b.vy = 0f;
                }
            }
        }
    }

    @Override
    public void clear() {
        for (int i = live.size() - 1; i >= 0; i--) {
            live.get(i).markDisposed();
        }
        live.clear();
        accumulator = 0f;
        commands.add(Command.clear());
    }

    @Override
    public void clearOwnedBy(Scene leaving) {
        Set<Object> owned = SceneOwnedResources.collect(leaving);
        if (owned.isEmpty()) {
            return;
        }
        for (int i = live.size() - 1; i >= 0; i--) {
            FakeBody2D body = live.get(i);
            if (owned.contains(body.transform)) {
                body.dispose();
            }
        }
    }

    public List<Command> commands() {
        return Collections.unmodifiableList(commands);
    }

    /** Drop recorded commands without clearing the world (test helper). */
    public void clearCommands() {
        commands.clear();
    }

    public int liveBodyCount() {
        return live.size();
    }

    private final class FakeBody2D implements Body2D {
        private final BodyMode mode;
        private final Transform2D transform;
        private final float halfW;
        private final float halfH;
        private final float invMass;
        private float x;
        private float y;
        private float vx;
        private float vy;
        private float forceX;
        private float forceY;
        private boolean disposed;

        FakeBody2D(Body2DConfig config, Transform2D transform) {
            this.mode = config.mode();
            this.transform = transform;
            this.halfW = config.boxWidth() * 0.5f;
            this.halfH = config.boxHeight() * 0.5f;
            float mass = config.density() * config.boxWidth() * config.boxHeight();
            this.invMass = mode == BodyMode.DYNAMIC && mass > 0f ? 1f / mass : 0f;
            this.x = transform.x;
            this.y = transform.y;
        }

        void syncStaticFromTransform() {
            if (disposed || mode != BodyMode.STATIC) {
                return;
            }
            x = transform.x;
            y = transform.y;
        }

        void integrate(float dt, float gx, float gy) {
            if (disposed || mode != BodyMode.DYNAMIC) {
                return;
            }
            // Match Gdx author-space: Box2D mass ∝ metersPerCell²; gravity stays cell/s².
            float invScale = 1f / (metersPerCell * metersPerCell);
            vx += (gx + forceX * invMass * invScale) * dt;
            vy += (gy + forceY * invMass * invScale) * dt;
            forceX = 0f;
            forceY = 0f;
            x += vx * dt;
            y += vy * dt;
        }

        void writeback() {
            if (disposed || mode != BodyMode.DYNAMIC) {
                return;
            }
            transform.x = x;
            transform.y = y;
        }

        void markDisposed() {
            disposed = true;
        }

        @Override
        public void applyForce(float fx, float fy) {
            if (disposed || mode != BodyMode.DYNAMIC) {
                return;
            }
            forceX += fx;
            forceY += fy;
            commands.add(Command.applyForce(fx, fy));
        }

        @Override
        public void applyImpulse(float impulseX, float impulseY) {
            if (disposed || mode != BodyMode.DYNAMIC) {
                return;
            }
            float invScale = 1f / (metersPerCell * metersPerCell);
            vx += impulseX * invMass * invScale;
            vy += impulseY * invMass * invScale;
            commands.add(Command.applyImpulse(impulseX, impulseY));
        }

        @Override
        public void setLinearVelocity(float velocityX, float velocityY) {
            if (disposed || mode != BodyMode.DYNAMIC) {
                return;
            }
            vx = velocityX;
            vy = velocityY;
            commands.add(Command.setLinearVelocity(velocityX, velocityY));
        }

        @Override
        public float linearVelocityX() {
            return vx;
        }

        @Override
        public float linearVelocityY() {
            return vy;
        }

        @Override
        public boolean inContactWith(Body2D other) {
            if (disposed || !(other instanceof FakeBody2D)) {
                return false;
            }
            FakeBody2D o = (FakeBody2D) other;
            if (o.disposed) {
                return false;
            }
            boolean touching =
                    Math.abs(o.x - x) < halfW + o.halfW && Math.abs(o.y - y) < halfH + o.halfH;
            if (touching) {
                commands.add(Command.contact());
            }
            return touching;
        }

        @Override
        public void dispose() {
            if (disposed) {
                return;
            }
            disposed = true;
            live.remove(this);
            commands.add(Command.dispose());
        }
    }

    /** One recorded Physics / Body2D call. */
    public static final class Command {
        public enum Kind {
            CREATE,
            STEP,
            APPLY_FORCE,
            APPLY_IMPULSE,
            SET_LINEAR_VELOCITY,
            CONTACT,
            DISPOSE,
            CLEAR
        }

        public final Kind kind;
        public final BodyMode mode;
        public final float a;
        public final float b;
        public final float delta;
        /** Cross-facade schedule order; meaningful for {@link Kind#STEP}. */
        public final int scheduleIndex;

        private Command(Kind kind, BodyMode mode, float a, float b, float delta, int scheduleIndex) {
            this.kind = kind;
            this.mode = mode;
            this.a = a;
            this.b = b;
            this.delta = delta;
            this.scheduleIndex = scheduleIndex;
        }

        static Command create(BodyMode mode, float boxW, float boxH) {
            return new Command(Kind.CREATE, mode, boxW, boxH, 0f, -1);
        }

        static Command step(float delta, int scheduleIndex) {
            return new Command(Kind.STEP, null, 0f, 0f, delta, scheduleIndex);
        }

        static Command applyForce(float fx, float fy) {
            return new Command(Kind.APPLY_FORCE, null, fx, fy, 0f, -1);
        }

        static Command applyImpulse(float ix, float iy) {
            return new Command(Kind.APPLY_IMPULSE, null, ix, iy, 0f, -1);
        }

        static Command setLinearVelocity(float vx, float vy) {
            return new Command(Kind.SET_LINEAR_VELOCITY, null, vx, vy, 0f, -1);
        }

        static Command contact() {
            return new Command(Kind.CONTACT, null, 0f, 0f, 0f, -1);
        }

        static Command dispose() {
            return new Command(Kind.DISPOSE, null, 0f, 0f, 0f, -1);
        }

        static Command clear() {
            return new Command(Kind.CLEAR, null, 0f, 0f, 0f, -1);
        }
    }
}
