package io.github.worldsmiths.core.gdx;

import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.Scene;
import io.github.worldsmiths.core.SceneOwnedResources;
import io.github.worldsmiths.core.Transform2D;
import io.github.worldsmiths.core.physics.Body2D;
import io.github.worldsmiths.core.physics.Body2DConfig;
import io.github.worldsmiths.core.physics.BodyMode;
import io.github.worldsmiths.core.physics.Physics;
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
final class GdxPhysics implements Physics {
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
        float halfW = config.boxWidth() * 0.5f * metersPerCell;
        float halfH = config.boxHeight() * 0.5f * metersPerCell;
        float xM = transform.x * metersPerCell;
        float yM = transform.y * metersPerCell;
        float angle = degreesToRadians(transform.rotation);
        SimBody simBody;
        try {
            simBody =
                    sim.createBox(
                            config.mode(),
                            xM,
                            yM,
                            halfW,
                            halfH,
                            config.density(),
                            angle);
        } catch (RuntimeException ex) {
            throw new EngineException("Body2D create failed", ex);
        }
        GdxBody2D body = new GdxBody2D(config.mode(), transform, simBody);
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
        syncStaticFromTransforms();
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

    private void applyGravityToSim() {
        sim.setGravity(gravityX * metersPerCell, gravityY * metersPerCell);
    }

    private static float degreesToRadians(float degrees) {
        return (float) Math.toRadians(degrees);
    }

    private static float radiansToDegrees(float radians) {
        return (float) Math.toDegrees(radians);
    }

    private void syncStaticFromTransforms() {
        for (int i = 0; i < live.size(); i++) {
            GdxBody2D body = live.get(i);
            if (body.mode == BodyMode.STATIC && !body.disposed) {
                body.simBody.setTransform(
                        body.transform.x * metersPerCell,
                        body.transform.y * metersPerCell,
                        degreesToRadians(body.transform.rotation));
            }
        }
    }

    private void writebackDynamic() {
        for (int i = 0; i < live.size(); i++) {
            GdxBody2D body = live.get(i);
            if (body.mode == BodyMode.DYNAMIC && !body.disposed) {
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

        void step(float fixedDt, int velocityIterations, int positionIterations);

        void destroy(SimBody body);

        void destroyAll();

        boolean touching(SimBody a, SimBody b);

        void dispose();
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
        private boolean disposed;

        GdxBody2D(BodyMode mode, Transform2D transform, SimBody simBody) {
            this.mode = mode;
            this.transform = transform;
            this.simBody = simBody;
        }

        void markDisposed() {
            disposed = true;
        }

        @Override
        public void applyForce(float forceX, float forceY) {
            if (disposed || mode != BodyMode.DYNAMIC) {
                return;
            }
            // Author force is in cell units / s² × mass; Box2D force is Newtons (kg·m/s²).
            // With 1 cell = metersPerCell m and mass from density×area in m², scale by metersPerCell.
            simBody.applyForceToCenter(forceX * metersPerCell, forceY * metersPerCell);
        }

        @Override
        public void applyImpulse(float impulseX, float impulseY) {
            if (disposed || mode != BodyMode.DYNAMIC) {
                return;
            }
            simBody.applyLinearImpulse(impulseX * metersPerCell, impulseY * metersPerCell);
        }

        @Override
        public void setLinearVelocity(float velocityX, float velocityY) {
            if (disposed || mode != BodyMode.DYNAMIC) {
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
            return sim.touching(simBody, o.simBody);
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
            def.type =
                    mode == BodyMode.STATIC
                            ? com.badlogic.gdx.physics.box2d.BodyDef.BodyType.StaticBody
                            : com.badlogic.gdx.physics.box2d.BodyDef.BodyType.DynamicBody;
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
