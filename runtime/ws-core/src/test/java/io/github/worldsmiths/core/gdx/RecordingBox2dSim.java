package io.github.worldsmiths.core.gdx;

import io.github.worldsmiths.core.physics.BodyMode;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;

/** Recording {@link GdxPhysics.Box2dSim} for headless {@link GdxPhysics} tests (no real World). */
final class RecordingBox2dSim implements GdxPhysics.Box2dSim {
    private final List<SimBodyRec> live = new ArrayList<SimBodyRec>();
    private final IdentityHashMap<GdxPhysics.SimBody, IdentityHashMap<GdxPhysics.SimBody, Boolean>>
            contacts =
                    new IdentityHashMap<
                            GdxPhysics.SimBody, IdentityHashMap<GdxPhysics.SimBody, Boolean>>();
    private float gravityX;
    private float gravityY;
    private int stepCount;
    private int disposeCount;
    private boolean failNextCreate;

    void failNextCreate() {
        failNextCreate = true;
    }

    int liveBodyCount() {
        return live.size();
    }

    GdxPhysics.SimBody bodyAt(int index) {
        return live.get(index);
    }

    int stepCount() {
        return stepCount;
    }

    int disposeCount() {
        return disposeCount;
    }

    float gravityX() {
        return gravityX;
    }

    float gravityY() {
        return gravityY;
    }

    void setTouching(GdxPhysics.SimBody a, GdxPhysics.SimBody b, boolean touching) {
        if (touching) {
            put(a, b);
            put(b, a);
        } else {
            remove(a, b);
            remove(b, a);
        }
    }

    private void put(GdxPhysics.SimBody a, GdxPhysics.SimBody b) {
        IdentityHashMap<GdxPhysics.SimBody, Boolean> row = contacts.get(a);
        if (row == null) {
            row = new IdentityHashMap<GdxPhysics.SimBody, Boolean>();
            contacts.put(a, row);
        }
        row.put(b, Boolean.TRUE);
    }

    private void remove(GdxPhysics.SimBody a, GdxPhysics.SimBody b) {
        IdentityHashMap<GdxPhysics.SimBody, Boolean> row = contacts.get(a);
        if (row != null) {
            row.remove(b);
            if (row.isEmpty()) {
                contacts.remove(a);
            }
        }
    }

    @Override
    public void setGravity(float metersX, float metersY) {
        gravityX = metersX;
        gravityY = metersY;
    }

    @Override
    public GdxPhysics.SimBody createBox(
            BodyMode mode,
            float centerXMeters,
            float centerYMeters,
            float halfWidthMeters,
            float halfHeightMeters,
            float density,
            float angleRadians) {
        if (failNextCreate) {
            failNextCreate = false;
            throw new RuntimeException("stub create failed");
        }
        SimBodyRec body =
                new SimBodyRec(
                        mode, centerXMeters, centerYMeters, halfWidthMeters, halfHeightMeters, angleRadians);
        live.add(body);
        return body;
    }

    @Override
    public void step(float fixedDt, int velocityIterations, int positionIterations) {
        stepCount++;
        for (int i = 0; i < live.size(); i++) {
            SimBodyRec body = live.get(i);
            if (body.mode == BodyMode.DYNAMIC) {
                body.vx += (gravityX + body.forceX) * fixedDt;
                body.vy += (gravityY + body.forceY) * fixedDt;
                body.forceX = 0f;
                body.forceY = 0f;
                body.x += body.vx * fixedDt;
                body.y += body.vy * fixedDt;
            }
        }
    }

    @Override
    public void destroy(GdxPhysics.SimBody body) {
        live.remove(body);
        contacts.remove(body);
        for (IdentityHashMap<GdxPhysics.SimBody, Boolean> row : contacts.values()) {
            row.remove(body);
        }
    }

    @Override
    public void destroyAll() {
        live.clear();
        contacts.clear();
    }

    @Override
    public boolean touching(GdxPhysics.SimBody a, GdxPhysics.SimBody b) {
        IdentityHashMap<GdxPhysics.SimBody, Boolean> row = contacts.get(a);
        return row != null && row.containsKey(b);
    }

    @Override
    public void dispose() {
        disposeCount++;
        destroyAll();
    }

    static final class SimBodyRec implements GdxPhysics.SimBody {
        final BodyMode mode;
        final float halfW;
        final float halfH;
        float x;
        float y;
        float angle;
        float vx;
        float vy;
        float forceX;
        float forceY;

        SimBodyRec(
                BodyMode mode,
                float x,
                float y,
                float halfW,
                float halfH,
                float angle) {
            this.mode = mode;
            this.x = x;
            this.y = y;
            this.halfW = halfW;
            this.halfH = halfH;
            this.angle = angle;
        }

        @Override
        public void setTransform(float xMeters, float yMeters, float angleRadians) {
            x = xMeters;
            y = yMeters;
            angle = angleRadians;
        }

        @Override
        public float xMeters() {
            return x;
        }

        @Override
        public float yMeters() {
            return y;
        }

        @Override
        public float angleRadians() {
            return angle;
        }

        @Override
        public void applyForceToCenter(float forceXMeters, float forceYMeters) {
            forceX += forceXMeters;
            forceY += forceYMeters;
        }

        @Override
        public void applyLinearImpulse(float impulseXMeters, float impulseYMeters) {
            vx += impulseXMeters;
            vy += impulseYMeters;
        }

        @Override
        public void setLinearVelocity(float velocityXMeters, float velocityYMeters) {
            vx = velocityXMeters;
            vy = velocityYMeters;
        }

        @Override
        public float linearVelocityXMeters() {
            return vx;
        }

        @Override
        public float linearVelocityYMeters() {
            return vy;
        }
    }
}
