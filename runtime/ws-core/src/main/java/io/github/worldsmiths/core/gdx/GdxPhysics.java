package io.github.worldsmiths.core.gdx;

import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.Scene;
import io.github.worldsmiths.core.SceneOwnedResources;
import io.github.worldsmiths.core.Transform2D;
import io.github.worldsmiths.core.physics.Body2D;
import io.github.worldsmiths.core.physics.Body2DConfig;
import io.github.worldsmiths.core.physics.BodyMode;
import io.github.worldsmiths.core.physics.Physics;
import io.github.worldsmiths.core.physics.PhysicsLiveBodies;
import io.github.worldsmiths.core.physics.RayHit2D;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * GDX-backed {@link Physics} wrapping classic Box2D ({@code gdx-box2d:1.14.2}). Fixed-step
 * accumulator (~1/60), DYNAMIC writeback into bound {@link Transform2D}, STATIC pose from
 * transform. Author {@link Transform2D#rotation} is degrees; Box2D angles stay radians at
 * create, STATIC sync, and DYNAMIC writeback. Unit tests inject {@link Box2dSim} so default CI
 * never constructs or steps a real {@link com.badlogic.gdx.physics.box2d.World}.
 */
final class GdxPhysics implements Physics, PhysicsLiveBodies {
    private static final int VELOCITY_ITERATIONS = 6;
    private static final int POSITION_ITERATIONS = 2;
    private static final int MAX_SUBSTEPS = 8;

    private final Box2dSim sim;
    private final List<GdxBody2D> live = new ArrayList<GdxBody2D>();
    private float gravityX;
    private float gravityY = -20f;
    private float metersPerCell = DEFAULT_METERS_PER_CELL;
    private float accumulator;
    private boolean disposed;

    /** Package-visible dispose-order probe for tests; null outside tests. */
    static List<String> disposeOrderProbe;

    GdxPhysics() {
        this(new LibGdxBox2dSim());
    }

    /** Package-visible headless seam: injectable Box2D stub (no real World). */
    GdxPhysics(Box2dSim sim) {
        if (sim == null) {
            throw new IllegalArgumentException("Box2dSim must be non-null");
        }
        this.sim = sim;
        applyGravityToSim();
    }

    @Override
    public Body2D createBody2D(Body2DConfig config, Transform2D transform) {
        if (disposed) {
            throw new EngineException("Physics world is disposed");
        }
        validateCreate(config, transform);
        float xM = transform.x * metersPerCell;
        float yM = transform.y * metersPerCell;
        float angle = degreesToRadians(transform.rotation);
        SimBody simBody;
        try {
            if (config.isCircle()) {
                simBody =
                        sim.createCircle(
                                config.mode(),
                                xM,
                                yM,
                                config.circleRadius() * metersPerCell,
                                config.density(),
                                angle);
            } else {
                float halfW = config.boxWidth() * 0.5f * metersPerCell;
                float halfH = config.boxHeight() * 0.5f * metersPerCell;
                simBody =
                        sim.createBox(
                                config.mode(),
                                xM,
                                yM,
                                halfW,
                                halfH,
                                config.density(),
                                angle);
            }
        } catch (RuntimeException ex) {
            throw new EngineException("Body2D create failed", ex);
        }
        sim.setFilter(simBody, config.layer(), config.mask());
        sim.setCharacter(simBody, config.character());
        sim.setSensor(simBody, config.sensor());
        GdxBody2D body =
                new GdxBody2D(
                        config.mode(),
                        transform,
                        simBody,
                        config.character(),
                        config.sensor(),
                        config.layer(),
                        config.mask());
        live.add(body);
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
        if (config.layer() < 0 || config.layer() > 15) {
            throw new EngineException("Body2D layer is out of range");
        }
        if (!(metersPerCell > 0f)) {
            throw new EngineException("metersPerCell must be positive");
        }
    }

    @Override
    public RayHit2D raycast(float fromX, float fromY, float toX, float toY, int mask) {
        if (disposed) {
            return RayHit2D.MISS;
        }
        float dx = toX - fromX;
        float dy = toY - fromY;
        if (dx == 0f && dy == 0f) {
            return RayHit2D.MISS;
        }
        readAuthorOwnedPoses();
        SimRayHit simHit =
                sim.raycast(
                        fromX * metersPerCell,
                        fromY * metersPerCell,
                        toX * metersPerCell,
                        toY * metersPerCell,
                        mask);
        if (simHit == null || simHit.body == null) {
            return RayHit2D.MISS;
        }
        GdxBody2D hitBody = findLive(simHit.body);
        if (hitBody == null) {
            return RayHit2D.MISS;
        }
        return new RayHit2D(
                true,
                hitBody,
                simHit.pointXMeters / metersPerCell,
                simHit.pointYMeters / metersPerCell,
                simHit.normalX,
                simHit.normalY);
    }

    @Override
    public java.util.List<Body2D> overlapCircle(
            float centerX, float centerY, float radiusCells, int mask) {
        if (disposed || !(radiusCells > 0f)) {
            return java.util.Collections.emptyList();
        }
        readAuthorOwnedPoses();
        java.util.List<SimBody> simHits =
                sim.overlapCircle(
                        centerX * metersPerCell,
                        centerY * metersPerCell,
                        radiusCells * metersPerCell,
                        mask);
        java.util.List<Body2D> hits = new ArrayList<Body2D>();
        for (int i = 0; i < simHits.size(); i++) {
            GdxBody2D body = findLive(simHits.get(i));
            if (body != null) {
                hits.add(body);
            }
        }
        return hits;
    }

    @Override
    public boolean overlapping(Body2D first, Body2D second) {
        if (disposed || !(first instanceof GdxBody2D) || !(second instanceof GdxBody2D)) {
            return false;
        }
        GdxBody2D a = (GdxBody2D) first;
        GdxBody2D b = (GdxBody2D) second;
        if (a.disposed || b.disposed) {
            return false;
        }
        int aBit = 1 << a.layer;
        int bBit = 1 << b.layer;
        if ((aBit & b.mask) == 0 || (bBit & a.mask) == 0) {
            return false;
        }
        return sim.overlaps(a.simBody, b.simBody);
    }

    private GdxBody2D findLive(SimBody simBody) {
        for (int i = 0; i < live.size(); i++) {
            GdxBody2D body = live.get(i);
            if (!body.disposed && body.simBody == simBody) {
                return body;
            }
        }
        return null;
    }

    @Override
    public void setGravity(float gravityX, float gravityY) {
        this.gravityX = gravityX;
        this.gravityY = gravityY;
        applyGravityToSim();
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
        applyGravityToSim();
    }

    @Override
    public float metersPerCell() {
        return metersPerCell;
    }

    @Override
    public void step(float delta) {
        if (disposed) {
            return;
        }
        if (delta < 0f) {
            delta = 0f;
        }
        syncAuthorOwnedFromTransforms();
        accumulator += delta;
        int guard = 0;
        while (accumulator + 1e-8f >= FIXED_DT && guard < MAX_SUBSTEPS) {
            sim.step(FIXED_DT, VELOCITY_ITERATIONS, POSITION_ITERATIONS);
            accumulator -= FIXED_DT;
            guard++;
        }
        writebackDynamic();
    }

    @Override
    public void clear() {
        if (disposed) {
            return;
        }
        for (int i = live.size() - 1; i >= 0; i--) {
            live.get(i).markDisposed();
        }
        live.clear();
        sim.destroyAll();
        accumulator = 0f;
    }

    @Override
    public void clearOwnedBy(Scene leaving) {
        if (disposed) {
            return;
        }
        Set<Object> owned = SceneOwnedResources.collect(leaving);
        if (owned.isEmpty()) {
            return;
        }
        for (int i = live.size() - 1; i >= 0; i--) {
            GdxBody2D body = live.get(i);
            if (owned.contains(body.transform)) {
                body.dispose();
            }
        }
    }

    /** Release the Box2D world. Idempotent. Called from bag dispose. */
    void dispose() {
        if (disposed) {
            return;
        }
        disposed = true;
        if (disposeOrderProbe != null) {
            disposeOrderProbe.add("physics");
        }
        for (int i = live.size() - 1; i >= 0; i--) {
            live.get(i).markDisposed();
        }
        live.clear();
        accumulator = 0f;
        sim.dispose();
    }

    /** Package-visible for fail-closed / teardown asserts. */
    int liveBodyCount() {
        return live.size();
    }

    @Override
    public List<Body2D> liveBodies() {
        return java.util.Collections.unmodifiableList(new ArrayList<Body2D>(live));
    }

    private void applyGravityToSim() {
        sim.setGravity(gravityX * metersPerCell, gravityY * metersPerCell);
    }

    private static float degreesToRadians(float degrees) {
        return (float) Math.toRadians(degrees);
    }

    private static float radiansToDegrees(float radians) {
        return (float) Math.toDegrees(radians);
    }

    private void readAuthorOwnedPoses() {
        for (int i = 0; i < live.size(); i++) {
            GdxBody2D body = live.get(i);
            if (body.disposed) {
                continue;
            }
            if (!body.character
                    && body.mode != BodyMode.STATIC
                    && body.mode != BodyMode.KINEMATIC) {
                continue;
            }
            body.simBody.setTransform(
                    body.transform.x * metersPerCell,
                    body.transform.y * metersPerCell,
                    degreesToRadians(body.transform.rotation));
        }
    }

    private void syncAuthorOwnedFromTransforms() {
        for (int i = 0; i < live.size(); i++) {
            GdxBody2D body = live.get(i);
            if (body.disposed) {
                continue;
            }
            if (!body.character
                    && body.mode != BodyMode.STATIC
                    && body.mode != BodyMode.KINEMATIC) {
                continue;
            }
            float xM = body.transform.x * metersPerCell;
            float yM = body.transform.y * metersPerCell;
            if (body.mode == BodyMode.KINEMATIC) {
                float dx = xM - body.simBody.xMeters();
                float dy = yM - body.simBody.yMeters();
                body.simBody.setLinearVelocity(dx / FIXED_DT, dy / FIXED_DT);
            }
            body.simBody.setTransform(xM, yM, degreesToRadians(body.transform.rotation));
        }
    }

    private void writebackDynamic() {
        for (int i = 0; i < live.size(); i++) {
            GdxBody2D body = live.get(i);
            if ((body.mode == BodyMode.DYNAMIC || body.character) && !body.disposed) {
                body.transform.x = body.simBody.xMeters() / metersPerCell;
                body.transform.y = body.simBody.yMeters() / metersPerCell;
                body.transform.rotation = radiansToDegrees(body.simBody.angleRadians());
            }
        }
    }

    /**
     * Narrow Box2D seam. Production wraps classic {@code World}; tests inject recording stubs so CI
     * never loads natives or calls {@code World.step}.
     */
    interface Box2dSim {
        void setGravity(float metersX, float metersY);

        SimBody createBox(
                BodyMode mode,
                float centerXMeters,
                float centerYMeters,
                float halfWidthMeters,
                float halfHeightMeters,
                float density,
                float angleRadians);

        SimBody createCircle(
                BodyMode mode,
                float centerXMeters,
                float centerYMeters,
                float radiusMeters,
                float density,
                float angleRadians);

        void step(float fixedDt, int velocityIterations, int positionIterations);

        void destroy(SimBody body);

        void destroyAll();

        boolean touching(SimBody a, SimBody b);

        void setFilter(SimBody body, int layer, int mask);

        SimRayHit raycast(
                float fromXMeters,
                float fromYMeters,
                float toXMeters,
                float toYMeters,
                int mask);

        java.util.List<SimBody> overlapCircle(
                float centerXMeters, float centerYMeters, float radiusMeters, int mask);

        void setCharacter(SimBody body, boolean character);

        void setSensor(SimBody body, boolean sensor);

        boolean grounded(SimBody body);

        boolean overlaps(SimBody a, SimBody b);

        void dispose();
    }

    /** Portable sim hit; {@link GdxPhysics} maps {@link #body} back to {@link Body2D}. */
    static final class SimRayHit {
        final SimBody body;
        final float pointXMeters;
        final float pointYMeters;
        final float normalX;
        final float normalY;

        SimRayHit(
                SimBody body,
                float pointXMeters,
                float pointYMeters,
                float normalX,
                float normalY) {
            this.body = body;
            this.pointXMeters = pointXMeters;
            this.pointYMeters = pointYMeters;
            this.normalX = normalX;
            this.normalY = normalY;
        }
    }

    interface SimBody {
        void setTransform(float xMeters, float yMeters, float angleRadians);

        float xMeters();

        float yMeters();

        float angleRadians();

        void applyForceToCenter(float forceXMeters, float forceYMeters);

        void applyLinearImpulse(float impulseXMeters, float impulseYMeters);

        void setLinearVelocity(float velocityXMeters, float velocityYMeters);

        float linearVelocityXMeters();

        float linearVelocityYMeters();
    }

    private final class GdxBody2D implements Body2D {
        private final BodyMode mode;
        private final Transform2D transform;
        private final SimBody simBody;
        private final boolean character;
        private final boolean sensor;
        private final int layer;
        private final int mask;
        private boolean disposed;

        GdxBody2D(
                BodyMode mode,
                Transform2D transform,
                SimBody simBody,
                boolean character,
                boolean sensor,
                int layer,
                int mask) {
            this.mode = mode;
            this.transform = transform;
            this.simBody = simBody;
            this.character = character;
            this.sensor = sensor;
            this.layer = layer;
            this.mask = mask;
        }

        void markDisposed() {
            disposed = true;
        }

        @Override
        public void applyForce(float forceX, float forceY) {
            if (disposed || character || mode != BodyMode.DYNAMIC) {
                return;
            }
            // Author force is in cell units / s² × mass; Box2D force is Newtons (kg·m/s²).
            // With 1 cell = metersPerCell m and mass from density×area in m², scale by metersPerCell.
            simBody.applyForceToCenter(forceX * metersPerCell, forceY * metersPerCell);
        }

        @Override
        public void applyImpulse(float impulseX, float impulseY) {
            if (disposed || character || mode != BodyMode.DYNAMIC) {
                return;
            }
            simBody.applyLinearImpulse(impulseX * metersPerCell, impulseY * metersPerCell);
        }

        @Override
        public void setLinearVelocity(float velocityX, float velocityY) {
            if (disposed) {
                return;
            }
            if (character) {
                float vy =
                        velocityY != 0f
                                ? velocityY * metersPerCell
                                : simBody.linearVelocityYMeters();
                simBody.setLinearVelocity(velocityX * metersPerCell, vy);
                return;
            }
            if (mode != BodyMode.DYNAMIC) {
                return;
            }
            simBody.setLinearVelocity(velocityX * metersPerCell, velocityY * metersPerCell);
        }

        @Override
        public float linearVelocityX() {
            if (disposed) {
                return 0f;
            }
            return simBody.linearVelocityXMeters() / metersPerCell;
        }

        @Override
        public float linearVelocityY() {
            if (disposed) {
                return 0f;
            }
            return simBody.linearVelocityYMeters() / metersPerCell;
        }

        @Override
        public boolean inContactWith(Body2D other) {
            if (disposed || !(other instanceof GdxBody2D)) {
                return false;
            }
            GdxBody2D o = (GdxBody2D) other;
            if (o.disposed) {
                return false;
            }
            if (sensor || o.sensor) {
                return false;
            }
            return sim.touching(simBody, o.simBody);
        }

        @Override
        public boolean grounded() {
            return !disposed && character && sim.grounded(simBody);
        }

        @Override
        public void dispose() {
            if (disposed) {
                return;
            }
            disposed = true;
            live.remove(this);
            sim.destroy(simBody);
        }
    }

    /** Production Box2D world — constructed only from the no-arg {@link GdxPhysics} ctor. */
    private static final class LibGdxBox2dSim implements Box2dSim {
        private final com.badlogic.gdx.physics.box2d.World world;
        private final Map<SimBody, com.badlogic.gdx.physics.box2d.Body> bodies =
                new IdentityHashMap<SimBody, com.badlogic.gdx.physics.box2d.Body>();
        private final Map<com.badlogic.gdx.physics.box2d.Body, SimBody> reverse =
                new IdentityHashMap<com.badlogic.gdx.physics.box2d.Body, SimBody>();
        private final IdentityHashMap<SimBody, IdentityHashMap<SimBody, Boolean>> contacts =
                new IdentityHashMap<SimBody, IdentityHashMap<SimBody, Boolean>>();
        private boolean disposed;

        LibGdxBox2dSim() {
            world =
                    new com.badlogic.gdx.physics.box2d.World(
                            new com.badlogic.gdx.math.Vector2(0f, -20f), true);
            world.setContactListener(
                    new com.badlogic.gdx.physics.box2d.ContactListener() {
                        @Override
                        public void beginContact(com.badlogic.gdx.physics.box2d.Contact contact) {
                            mark(contact, true);
                        }

                        @Override
                        public void endContact(com.badlogic.gdx.physics.box2d.Contact contact) {
                            mark(contact, false);
                        }

                        @Override
                        public void preSolve(
                                com.badlogic.gdx.physics.box2d.Contact contact,
                                com.badlogic.gdx.physics.box2d.Manifold oldManifold) {}

                        @Override
                        public void postSolve(
                                com.badlogic.gdx.physics.box2d.Contact contact,
                                com.badlogic.gdx.physics.box2d.ContactImpulse impulse) {}

                        private void mark(
                                com.badlogic.gdx.physics.box2d.Contact contact, boolean touching) {
                            SimBody a = reverse.get(contact.getFixtureA().getBody());
                            SimBody b = reverse.get(contact.getFixtureB().getBody());
                            if (a == null || b == null) {
                                return;
                            }
                            if (touching) {
                                putContact(a, b);
                                putContact(b, a);
                            } else {
                                removeContact(a, b);
                                removeContact(b, a);
                            }
                        }
                    });
        }

        private void putContact(SimBody a, SimBody b) {
            IdentityHashMap<SimBody, Boolean> row = contacts.get(a);
            if (row == null) {
                row = new IdentityHashMap<SimBody, Boolean>();
                contacts.put(a, row);
            }
            row.put(b, Boolean.TRUE);
        }

        private void removeContact(SimBody a, SimBody b) {
            IdentityHashMap<SimBody, Boolean> row = contacts.get(a);
            if (row != null) {
                row.remove(b);
                if (row.isEmpty()) {
                    contacts.remove(a);
                }
            }
        }

        @Override
        public void setGravity(float metersX, float metersY) {
            if (disposed) {
                return;
            }
            world.setGravity(new com.badlogic.gdx.math.Vector2(metersX, metersY));
        }

        @Override
        public SimBody createBox(
                BodyMode mode,
                float centerXMeters,
                float centerYMeters,
                float halfWidthMeters,
                float halfHeightMeters,
                float density,
                float angleRadians) {
            if (disposed) {
                throw new EngineException("Physics world is disposed");
            }
            com.badlogic.gdx.physics.box2d.BodyDef def =
                    new com.badlogic.gdx.physics.box2d.BodyDef();
            if (mode == BodyMode.STATIC) {
                def.type = com.badlogic.gdx.physics.box2d.BodyDef.BodyType.StaticBody;
            } else if (mode == BodyMode.KINEMATIC) {
                def.type = com.badlogic.gdx.physics.box2d.BodyDef.BodyType.KinematicBody;
            } else {
                def.type = com.badlogic.gdx.physics.box2d.BodyDef.BodyType.DynamicBody;
            }
            def.position.set(centerXMeters, centerYMeters);
            def.angle = angleRadians;
            com.badlogic.gdx.physics.box2d.Body body = world.createBody(def);
            com.badlogic.gdx.physics.box2d.PolygonShape shape =
                    new com.badlogic.gdx.physics.box2d.PolygonShape();
            shape.setAsBox(halfWidthMeters, halfHeightMeters);
            com.badlogic.gdx.physics.box2d.FixtureDef fixture =
                    new com.badlogic.gdx.physics.box2d.FixtureDef();
            fixture.shape = shape;
            fixture.density = mode == BodyMode.DYNAMIC ? density : 0f;
            fixture.friction = 0.3f;
            body.createFixture(fixture);
            shape.dispose();
            LibGdxSimBody handle = new LibGdxSimBody(body);
            bodies.put(handle, body);
            reverse.put(body, handle);
            return handle;
        }

        @Override
        public SimBody createCircle(
                BodyMode mode,
                float centerXMeters,
                float centerYMeters,
                float radiusMeters,
                float density,
                float angleRadians) {
            if (disposed) {
                throw new EngineException("Physics world is disposed");
            }
            com.badlogic.gdx.physics.box2d.BodyDef def =
                    new com.badlogic.gdx.physics.box2d.BodyDef();
            if (mode == BodyMode.STATIC) {
                def.type = com.badlogic.gdx.physics.box2d.BodyDef.BodyType.StaticBody;
            } else if (mode == BodyMode.KINEMATIC) {
                def.type = com.badlogic.gdx.physics.box2d.BodyDef.BodyType.KinematicBody;
            } else {
                def.type = com.badlogic.gdx.physics.box2d.BodyDef.BodyType.DynamicBody;
            }
            def.position.set(centerXMeters, centerYMeters);
            def.angle = angleRadians;
            com.badlogic.gdx.physics.box2d.Body body = world.createBody(def);
            com.badlogic.gdx.physics.box2d.CircleShape shape =
                    new com.badlogic.gdx.physics.box2d.CircleShape();
            shape.setRadius(radiusMeters);
            com.badlogic.gdx.physics.box2d.FixtureDef fixture =
                    new com.badlogic.gdx.physics.box2d.FixtureDef();
            fixture.shape = shape;
            fixture.density = mode == BodyMode.DYNAMIC ? density : 0f;
            fixture.friction = 0.3f;
            body.createFixture(fixture);
            shape.dispose();
            LibGdxSimBody handle = new LibGdxSimBody(body);
            bodies.put(handle, body);
            reverse.put(body, handle);
            return handle;
        }

        @Override
        public void step(float fixedDt, int velocityIterations, int positionIterations) {
            if (disposed) {
                return;
            }
            world.step(fixedDt, velocityIterations, positionIterations);
        }

        @Override
        public void destroy(SimBody body) {
            if (disposed) {
                return;
            }
            com.badlogic.gdx.physics.box2d.Body nativeBody = bodies.remove(body);
            if (nativeBody != null) {
                reverse.remove(nativeBody);
                contacts.remove(body);
                for (IdentityHashMap<SimBody, Boolean> row : contacts.values()) {
                    row.remove(body);
                }
                world.destroyBody(nativeBody);
            }
        }

        @Override
        public void destroyAll() {
            if (disposed) {
                return;
            }
            List<SimBody> snapshot = new ArrayList<SimBody>(bodies.keySet());
            for (int i = 0; i < snapshot.size(); i++) {
                destroy(snapshot.get(i));
            }
            contacts.clear();
        }

        @Override
        public boolean touching(SimBody a, SimBody b) {
            IdentityHashMap<SimBody, Boolean> row = contacts.get(a);
            return row != null && row.containsKey(b);
        }

        @Override
        public void setFilter(SimBody body, int layer, int mask) {
            com.badlogic.gdx.physics.box2d.Body nativeBody = bodies.get(body);
            if (nativeBody == null) {
                return;
            }
            short category = (short) (1 << layer);
            short maskBits = (short) mask;
            com.badlogic.gdx.utils.Array<com.badlogic.gdx.physics.box2d.Fixture> fixtures =
                    nativeBody.getFixtureList();
            for (int i = 0; i < fixtures.size; i++) {
                com.badlogic.gdx.physics.box2d.Filter filter = fixtures.get(i).getFilterData();
                filter.categoryBits = category;
                filter.maskBits = maskBits;
                fixtures.get(i).setFilterData(filter);
            }
        }

        @Override
        public SimRayHit raycast(
                final float fromXMeters,
                final float fromYMeters,
                final float toXMeters,
                final float toYMeters,
                final int mask) {
            if (disposed) {
                return null;
            }
            final SimRayHit[] best = new SimRayHit[1];
            final float[] bestFraction = new float[] {Float.POSITIVE_INFINITY};
            world.rayCast(
                    new com.badlogic.gdx.physics.box2d.RayCastCallback() {
                        @Override
                        public float reportRayFixture(
                                com.badlogic.gdx.physics.box2d.Fixture fixture,
                                com.badlogic.gdx.math.Vector2 point,
                                com.badlogic.gdx.math.Vector2 normal,
                                float fraction) {
                            SimBody handle = reverse.get(fixture.getBody());
                            if (handle == null || fixture.isSensor()) {
                                return -1f;
                            }
                            short category = fixture.getFilterData().categoryBits;
                            if ((category & mask) == 0) {
                                return -1f;
                            }
                            if (fraction < bestFraction[0]) {
                                bestFraction[0] = fraction;
                                best[0] =
                                        new SimRayHit(
                                                handle, point.x, point.y, normal.x, normal.y);
                            }
                            return fraction;
                        }
                    },
                    new com.badlogic.gdx.math.Vector2(fromXMeters, fromYMeters),
                    new com.badlogic.gdx.math.Vector2(toXMeters, toYMeters));
            return best[0];
        }

        @Override
        public void setCharacter(SimBody body, boolean character) {
            com.badlogic.gdx.physics.box2d.Body nativeBody = bodies.get(body);
            if (nativeBody == null) {
                return;
            }
            nativeBody.setFixedRotation(character);
        }

        @Override
        public void setSensor(SimBody body, boolean sensor) {
            com.badlogic.gdx.physics.box2d.Body nativeBody = bodies.get(body);
            if (nativeBody == null) {
                return;
            }
            com.badlogic.gdx.utils.Array<com.badlogic.gdx.physics.box2d.Fixture> fixtures =
                    nativeBody.getFixtureList();
            for (int i = 0; i < fixtures.size; i++) {
                fixtures.get(i).setSensor(sensor);
            }
        }

        @Override
        public boolean grounded(SimBody body) {
            com.badlogic.gdx.physics.box2d.Body nativeBody = bodies.get(body);
            if (nativeBody == null || nativeBody.getFixtureList().size == 0) {
                return false;
            }
            IdentityHashMap<SimBody, Boolean> row = contacts.get(body);
            if (row == null) {
                return false;
            }
            float[] selfHalf = halfExtents(nativeBody);
            for (SimBody other : row.keySet()) {
                com.badlogic.gdx.physics.box2d.Body otherBody = bodies.get(other);
                if (otherBody == null || otherBody.getFixtureList().size == 0) {
                    continue;
                }
                boolean otherSensor = otherBody.getFixtureList().first().isSensor();
                float[] otherHalf = halfExtents(otherBody);
                if (CharacterGrounded.feetOnSupport(
                        nativeBody.getPosition().x,
                        nativeBody.getPosition().y,
                        selfHalf[0],
                        selfHalf[1],
                        nativeBody.getLinearVelocity().y,
                        otherBody.getPosition().x,
                        otherBody.getPosition().y,
                        otherHalf[0],
                        otherHalf[1],
                        otherSensor)) {
                    return true;
                }
            }
            return false;
        }

        private static float[] halfExtents(com.badlogic.gdx.physics.box2d.Body body) {
            com.badlogic.gdx.physics.box2d.Shape shape = body.getFixtureList().first().getShape();
            if (shape instanceof com.badlogic.gdx.physics.box2d.CircleShape) {
                float radius = ((com.badlogic.gdx.physics.box2d.CircleShape) shape).getRadius();
                return new float[] {radius, radius};
            }
            if (shape instanceof com.badlogic.gdx.physics.box2d.PolygonShape) {
                com.badlogic.gdx.physics.box2d.PolygonShape poly =
                        (com.badlogic.gdx.physics.box2d.PolygonShape) shape;
                com.badlogic.gdx.math.Vector2 vertex = new com.badlogic.gdx.math.Vector2();
                float halfW = 0f;
                float halfH = 0f;
                for (int i = 0; i < poly.getVertexCount(); i++) {
                    poly.getVertex(i, vertex);
                    halfW = Math.max(halfW, Math.abs(vertex.x));
                    halfH = Math.max(halfH, Math.abs(vertex.y));
                }
                return new float[] {halfW, halfH};
            }
            return new float[] {0f, 0f};
        }

        @Override
        public boolean overlaps(SimBody a, SimBody b) {
            return touching(a, b);
        }

        @Override
        public java.util.List<SimBody> overlapCircle(
                final float centerXMeters,
                final float centerYMeters,
                final float radiusMeters,
                final int mask) {
            final java.util.List<SimBody> hits = new ArrayList<SimBody>();
            if (disposed) {
                return hits;
            }
            world.QueryAABB(
                    new com.badlogic.gdx.physics.box2d.QueryCallback() {
                        @Override
                        public boolean reportFixture(
                                com.badlogic.gdx.physics.box2d.Fixture fixture) {
                            SimBody handle = reverse.get(fixture.getBody());
                            if (handle == null) {
                                return true;
                            }
                            if (fixture.isSensor() || (fixture.getFilterData().categoryBits & mask) == 0) {
                                return true;
                            }
                            if (fixture.testPoint(centerXMeters, centerYMeters)
                                    || circleOverlapsFixture(
                                            fixture,
                                            centerXMeters,
                                            centerYMeters,
                                            radiusMeters)) {
                                if (!hits.contains(handle)) {
                                    hits.add(handle);
                                }
                            }
                            return true;
                        }
                    },
                    centerXMeters - radiusMeters,
                    centerYMeters - radiusMeters,
                    centerXMeters + radiusMeters,
                    centerYMeters + radiusMeters);
            return hits;
        }

        private boolean circleOverlapsFixture(
                com.badlogic.gdx.physics.box2d.Fixture fixture,
                float cx,
                float cy,
                float radius) {
            com.badlogic.gdx.physics.box2d.Shape shape = fixture.getShape();
            com.badlogic.gdx.physics.box2d.Body body = fixture.getBody();
            if (shape instanceof com.badlogic.gdx.physics.box2d.CircleShape) {
                com.badlogic.gdx.physics.box2d.CircleShape circle =
                        (com.badlogic.gdx.physics.box2d.CircleShape) shape;
                com.badlogic.gdx.math.Vector2 worldCenter =
                        body.getWorldPoint(circle.getPosition());
                float dx = worldCenter.x - cx;
                float dy = worldCenter.y - cy;
                float r = circle.getRadius() + radius;
                return dx * dx + dy * dy <= r * r;
            }
            if (shape instanceof com.badlogic.gdx.physics.box2d.PolygonShape) {
                com.badlogic.gdx.physics.box2d.PolygonShape poly =
                        (com.badlogic.gdx.physics.box2d.PolygonShape) shape;
                int n = poly.getVertexCount();
                com.badlogic.gdx.math.Vector2 vertex = new com.badlogic.gdx.math.Vector2();
                float best = Float.POSITIVE_INFINITY;
                for (int i = 0; i < n; i++) {
                    poly.getVertex(i, vertex);
                    com.badlogic.gdx.math.Vector2 a = body.getWorldPoint(vertex);
                    poly.getVertex((i + 1) % n, vertex);
                    com.badlogic.gdx.math.Vector2 b = body.getWorldPoint(vertex);
                    float d = distSqPointToSegment(cx, cy, a.x, a.y, b.x, b.y);
                    if (d < best) {
                        best = d;
                    }
                }
                return best <= radius * radius;
            }
            return false;
        }

        private static float distSqPointToSegment(
                float px, float py, float ax, float ay, float bx, float by) {
            float abx = bx - ax;
            float aby = by - ay;
            float apx = px - ax;
            float apy = py - ay;
            float abLenSq = abx * abx + aby * aby;
            float t = abLenSq <= 0f ? 0f : (apx * abx + apy * aby) / abLenSq;
            if (t < 0f) {
                t = 0f;
            } else if (t > 1f) {
                t = 1f;
            }
            float dx = px - (ax + abx * t);
            float dy = py - (ay + aby * t);
            return dx * dx + dy * dy;
        }

        @Override
        public void dispose() {
            if (disposed) {
                return;
            }
            disposed = true;
            destroyAll();
            world.dispose();
        }

        private static final class LibGdxSimBody implements SimBody {
            private final com.badlogic.gdx.physics.box2d.Body body;

            LibGdxSimBody(com.badlogic.gdx.physics.box2d.Body body) {
                this.body = body;
            }

            @Override
            public void setTransform(float xMeters, float yMeters, float angleRadians) {
                body.setTransform(xMeters, yMeters, angleRadians);
            }

            @Override
            public float xMeters() {
                return body.getPosition().x;
            }

            @Override
            public float yMeters() {
                return body.getPosition().y;
            }

            @Override
            public float angleRadians() {
                return body.getAngle();
            }

            @Override
            public void applyForceToCenter(float forceXMeters, float forceYMeters) {
                body.applyForceToCenter(forceXMeters, forceYMeters, true);
            }

            @Override
            public void applyLinearImpulse(float impulseXMeters, float impulseYMeters) {
                body.applyLinearImpulse(
                        impulseXMeters,
                        impulseYMeters,
                        body.getWorldCenter().x,
                        body.getWorldCenter().y,
                        true);
            }

            @Override
            public void setLinearVelocity(float velocityXMeters, float velocityYMeters) {
                body.setLinearVelocity(velocityXMeters, velocityYMeters);
            }

            @Override
            public float linearVelocityXMeters() {
                return body.getLinearVelocity().x;
            }

            @Override
            public float linearVelocityYMeters() {
                return body.getLinearVelocity().y;
            }
        }
    }
}
