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
 * contact probes) and mutates bound DYNAMIC {@link Transform2D} x/y and rotation in degrees under
 * fixed dt so N×{@code 1/60} proves collide-then-rest on a STATIC floor without natives. Re-reads
 * STATIC and KINEMATIC transforms each substep; applies {@code metersPerCell} to force/impulse like
 * GDX.
 */
public final class FakePhysics implements Physics, PhysicsLiveBodies {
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
        float recW = config.isCircle() ? config.circleRadius() * 2f : config.boxWidth();
        float recH = config.isCircle() ? config.circleRadius() * 2f : config.boxHeight();
        commands.add(Command.create(config.mode(), recW, recH));
        return body;
    }

    static int layerBit(int layer) {
        if (layer < 0 || layer > 15) {
            throw new EngineException("Body2D layer is out of range");
        }
        return 1 << layer;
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
        if (config.isCircle()) {
            if (!(config.circleRadius() > 0f)) {
                throw new EngineException("Body2D circle radius must be positive");
            }
        } else if (!(config.boxWidth() > 0f) || !(config.boxHeight() > 0f)) {
            throw new EngineException("Body2D box size must be positive");
        }
        if (!(config.density() > 0f)) {
            throw new EngineException("Body2D density must be positive");
        }
        layerBit(config.layer());
        if (!(metersPerCell > 0f)) {
            throw new EngineException("metersPerCell must be positive");
        }
    }

    @Override
    public RayHit2D raycast(float fromX, float fromY, float toX, float toY, int mask) {
        float dx = toX - fromX;
        float dy = toY - fromY;
        if (dx == 0f && dy == 0f) {
            return RayHit2D.MISS;
        }
        readAuthorOwnedPoses();
        FakeBody2D best = null;
        float bestT = Float.POSITIVE_INFINITY;
        float bestPx = 0f;
        float bestPy = 0f;
        float bestNx = 0f;
        float bestNy = 0f;
        for (int i = 0; i < live.size(); i++) {
            FakeBody2D body = live.get(i);
            if (body.disposed || body.sensor) {
                continue;
            }
            if ((layerBit(body.layer) & mask) == 0) {
                continue;
            }
            float[] hit = body.rayAabb(fromX, fromY, dx, dy);
            if (hit == null) {
                continue;
            }
            if (hit[0] < bestT) {
                bestT = hit[0];
                best = body;
                bestPx = hit[1];
                bestPy = hit[2];
                bestNx = hit[3];
                bestNy = hit[4];
            }
        }
        if (best == null) {
            return RayHit2D.MISS;
        }
        return new RayHit2D(true, best, bestPx, bestPy, bestNx, bestNy);
    }

    @Override
    public List<Body2D> overlapCircle(float centerX, float centerY, float radiusCells, int mask) {
        if (!(radiusCells > 0f)) {
            return Collections.emptyList();
        }
        readAuthorOwnedPoses();
        List<Body2D> hits = new ArrayList<Body2D>();
        for (int i = 0; i < live.size(); i++) {
            FakeBody2D body = live.get(i);
            if (body.disposed || body.sensor) {
                continue;
            }
            if ((layerBit(body.layer) & mask) == 0) {
                continue;
            }
            if (body.overlapsCircle(centerX, centerY, radiusCells)) {
                hits.add(body);
            }
        }
        return hits;
    }

    @Override
    public boolean overlapping(Body2D first, Body2D second) {
        if (!(first instanceof FakeBody2D) || !(second instanceof FakeBody2D)) {
            return false;
        }
        FakeBody2D a = (FakeBody2D) first;
        FakeBody2D b = (FakeBody2D) second;
        if (a.disposed || b.disposed) {
            return false;
        }
        return a.collidesWith(b)
                && Math.abs(b.x - a.x) < a.halfW + b.halfW
                && Math.abs(b.y - a.y) < a.halfH + b.halfH;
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
        syncAuthorOwnedFromTransforms();
        for (int i = 0; i < live.size(); i++) {
            live.get(i).integrate(dt, gravityX, gravityY);
        }
        resolveCollisions();
        for (int i = 0; i < live.size(); i++) {
            live.get(i).updateGrounded();
        }
        for (int i = 0; i < live.size(); i++) {
            live.get(i).writeback();
        }
    }

    private void readAuthorOwnedPoses() {
        for (int i = 0; i < live.size(); i++) {
            live.get(i).syncAuthorOwnedFromTransform();
        }
    }

    /**
     * Match Gdx: author owns STATIC and KINEMATIC pose — re-read bound transform before each
     * fixed substep. KINEMATIC displacement carries overlapping DYNAMIC bodies.
     */
    private void syncAuthorOwnedFromTransforms() {
        for (int i = 0; i < live.size(); i++) {
            FakeBody2D mover = live.get(i);
            float oldX = mover.x;
            float oldY = mover.y;
            mover.syncAuthorOwnedFromTransform();
            if (mover.mode != BodyMode.KINEMATIC || mover.disposed) {
                continue;
            }
            float dx = mover.x - oldX;
            float dy = mover.y - oldY;
            if (dx == 0f && dy == 0f) {
                continue;
            }
            for (int j = 0; j < live.size(); j++) {
                FakeBody2D other = live.get(j);
                if (other.disposed || !other.movable() || other.sensor) {
                    continue;
                }
                if (other.collidesWith(mover) && other.touches(mover)) {
                    other.x += dx;
                    other.y += dy;
                }
            }
        }
    }

    private void resolveCollisions() {
        for (int i = 0; i < live.size(); i++) {
            FakeBody2D a = live.get(i);
            for (int j = i + 1; j < live.size(); j++) {
                FakeBody2D b = live.get(j);
                if (a.sensor || b.sensor || !a.collidesWith(b)) {
                    continue;
                }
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
        boolean aDynamic = a.movable();
        boolean bDynamic = b.movable();
        if (!aDynamic && !bDynamic) {
            return;
        }
        if (overlapX < overlapY) {
            float sign = dx < 0f ? -1f : 1f;
            float push = overlapX;
            if (aDynamic && bDynamic) {
                a.x -= sign * push * 0.5f;
                b.x += sign * push * 0.5f;
                if (!a.character && !b.character) {
                    float av = a.vx;
                    float bv = b.vx;
                    a.vx = bv;
                    b.vx = av;
                }
            } else if (aDynamic) {
                a.x -= sign * push;
                if (!a.character) {
                    a.vx = 0f;
                }
            } else {
                b.x += sign * push;
                if (!b.character) {
                    b.vx = 0f;
                }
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

    @Override
    public List<Body2D> liveBodies() {
        return Collections.unmodifiableList(new ArrayList<Body2D>(live));
    }

    /** Test helper: set the simulated DYNAMIC angle in degrees before the next writeback. */
    public void setSimulatedRotationDegrees(Body2D body, float degrees) {
        if (!(body instanceof FakeBody2D)) {
            return;
        }
        ((FakeBody2D) body).rotationDegrees = degrees;
    }

    private final class FakeBody2D implements Body2D {
        private final BodyMode mode;
        private final Transform2D transform;
        private final float halfW;
        private final float halfH;
        private final int layer;
        private final int mask;
        private final float invMass;
        private final boolean character;
        private final boolean sensor;
        private float x;
        private float y;
        private float rotationDegrees;
        private float vx;
        private float vy;
        private float authorVx;
        private float authorVy;
        private float forceX;
        private float forceY;
        private boolean grounded;
        private boolean disposed;

        FakeBody2D(Body2DConfig config, Transform2D transform) {
            this.mode = config.mode();
            this.transform = transform;
            this.layer = config.layer();
            this.mask = config.mask();
            this.character = config.character();
            this.sensor = config.sensor();
            if (config.isCircle()) {
                this.halfW = config.circleRadius();
                this.halfH = config.circleRadius();
            } else {
                this.halfW = config.boxWidth() * 0.5f;
                this.halfH = config.boxHeight() * 0.5f;
            }
            float mass =
                    config.isCircle()
                            ? config.density()
                                    * (float) Math.PI
                                    * config.circleRadius()
                                    * config.circleRadius()
                            : config.density() * config.boxWidth() * config.boxHeight();
            this.invMass =
                    (mode == BodyMode.DYNAMIC || character) && mass > 0f ? 1f / mass : 0f;
            this.x = transform.x;
            this.y = transform.y;
            this.rotationDegrees = transform.rotation;
        }

        boolean movable() {
            return character || mode == BodyMode.DYNAMIC;
        }

        void applyCharacterVelocity(float velocityX, float velocityY) {
            if (disposed || !character) {
                return;
            }
            authorVx = velocityX;
            authorVy = velocityY;
        }

        void syncAuthorOwnedFromTransform() {
            if (disposed) {
                return;
            }
            if (character) {
                x = transform.x;
                y = transform.y;
                rotationDegrees = transform.rotation;
                return;
            }
            if (mode != BodyMode.STATIC && mode != BodyMode.KINEMATIC) {
                return;
            }
            x = transform.x;
            y = transform.y;
            rotationDegrees = transform.rotation;
        }

        boolean collidesWith(FakeBody2D other) {
            int aBit = layerBit(layer);
            int bBit = layerBit(other.layer);
            return (aBit & other.mask) != 0 && (bBit & mask) != 0;
        }

        boolean touches(FakeBody2D other) {
            float slop = 1e-4f;
            return Math.abs(other.x - x) <= halfW + other.halfW + slop
                    && Math.abs(other.y - y) <= halfH + other.halfH + slop;
        }

        boolean overlapsCircle(float cx, float cy, float radius) {
            float closestX = cx;
            if (closestX < x - halfW) {
                closestX = x - halfW;
            } else if (closestX > x + halfW) {
                closestX = x + halfW;
            }
            float closestY = cy;
            if (closestY < y - halfH) {
                closestY = y - halfH;
            } else if (closestY > y + halfH) {
                closestY = y + halfH;
            }
            float dx = cx - closestX;
            float dy = cy - closestY;
            return dx * dx + dy * dy <= radius * radius;
        }

        /**
         * @return {t, px, py, nx, ny} or null
         */
        float[] rayAabb(float fromX, float fromY, float dx, float dy) {
            float minX = x - halfW;
            float maxX = x + halfW;
            float minY = y - halfH;
            float maxY = y + halfH;
            float tMin = 0f;
            float tMax = 1f;
            float nx = 0f;
            float ny = 0f;

            if (Math.abs(dx) < 1e-12f) {
                if (fromX < minX || fromX > maxX) {
                    return null;
                }
            } else {
                float inv = 1f / dx;
                float t1 = (minX - fromX) * inv;
                float t2 = (maxX - fromX) * inv;
                float nEnter = dx > 0f ? -1f : 1f;
                if (t1 > t2) {
                    float tmp = t1;
                    t1 = t2;
                    t2 = tmp;
                }
                if (t1 > tMin) {
                    tMin = t1;
                    nx = nEnter;
                    ny = 0f;
                }
                if (t2 < tMax) {
                    tMax = t2;
                }
                if (tMin > tMax) {
                    return null;
                }
            }

            if (Math.abs(dy) < 1e-12f) {
                if (fromY < minY || fromY > maxY) {
                    return null;
                }
            } else {
                float inv = 1f / dy;
                float t1 = (minY - fromY) * inv;
                float t2 = (maxY - fromY) * inv;
                float nEnter = dy > 0f ? -1f : 1f;
                if (t1 > t2) {
                    float tmp = t1;
                    t1 = t2;
                    t2 = tmp;
                }
                if (t1 > tMin) {
                    tMin = t1;
                    nx = 0f;
                    ny = nEnter;
                }
                if (t2 < tMax) {
                    tMax = t2;
                }
                if (tMin > tMax) {
                    return null;
                }
            }

            if (tMin < 0f || tMin > 1f) {
                return null;
            }
            return new float[] {tMin, fromX + dx * tMin, fromY + dy * tMin, nx, ny};
        }

        void integrate(float dt, float gx, float gy) {
            if (disposed || sensor) {
                return;
            }
            if (character) {
                vx = authorVx;
                if (authorVy != 0f) {
                    vy = authorVy;
                }
                vy += gy * dt;
                x += vx * dt;
                y += vy * dt;
                return;
            }
            if (mode != BodyMode.DYNAMIC) {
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

        void updateGrounded() {
            grounded = false;
            if (disposed || !character) {
                return;
            }
            float slop = 0.05f;
            for (int i = 0; i < live.size(); i++) {
                FakeBody2D other = live.get(i);
                if (other == this || other.disposed || other.sensor || !collidesWith(other)) {
                    continue;
                }
                boolean horizontal = Math.abs(other.x - x) < halfW + other.halfW;
                float characterBottom = y - halfH;
                float otherTop = other.y + other.halfH;
                if (horizontal
                        && other.y < y
                        && Math.abs(characterBottom - otherTop) <= slop
                        && vy <= 0.05f) {
                    grounded = true;
                    return;
                }
            }
        }

        void writeback() {
            if (disposed || (!character && mode != BodyMode.DYNAMIC)) {
                return;
            }
            transform.x = x;
            transform.y = y;
            transform.rotation = rotationDegrees;
        }

        void markDisposed() {
            disposed = true;
        }

        @Override
        public void applyForce(float fx, float fy) {
            if (disposed || character || mode != BodyMode.DYNAMIC) {
                return;
            }
            forceX += fx;
            forceY += fy;
            commands.add(Command.applyForce(fx, fy));
        }

        @Override
        public void applyImpulse(float impulseX, float impulseY) {
            if (disposed || character || mode != BodyMode.DYNAMIC) {
                return;
            }
            float invScale = 1f / (metersPerCell * metersPerCell);
            vx += impulseX * invMass * invScale;
            vy += impulseY * invMass * invScale;
            commands.add(Command.applyImpulse(impulseX, impulseY));
        }

        @Override
        public void setLinearVelocity(float velocityX, float velocityY) {
            if (disposed) {
                return;
            }
            if (character) {
                applyCharacterVelocity(velocityX, velocityY);
                commands.add(Command.setLinearVelocity(velocityX, velocityY));
                return;
            }
            if (mode != BodyMode.DYNAMIC) {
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
                    !sensor
                            && !o.sensor
                            && collidesWith(o)
                            && Math.abs(o.x - x) < halfW + o.halfW
                            && Math.abs(o.y - y) < halfH + o.halfH;
            if (touching) {
                commands.add(Command.contact());
            }
            return touching;
        }

        @Override
        public boolean grounded() {
            return !disposed && character && grounded;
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
