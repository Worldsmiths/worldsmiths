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

    @Override
    public void setFilter(GdxPhysics.SimBody body, int layer, int mask) {
        SimBodyRec rec = (SimBodyRec) body;
        rec.layer = layer;
        rec.mask = mask;
    }

    @Override
    public GdxPhysics.SimRayHit raycast(
            float fromXMeters,
            float fromYMeters,
            float toXMeters,
            float toYMeters,
            int mask) {
        float dx = toXMeters - fromXMeters;
        float dy = toYMeters - fromYMeters;
        if (dx == 0f && dy == 0f) {
            return null;
        }
        SimBodyRec best = null;
        float bestT = Float.POSITIVE_INFINITY;
        float bestPx = 0f;
        float bestPy = 0f;
        float bestNx = 0f;
        float bestNy = 0f;
        for (int i = 0; i < live.size(); i++) {
            SimBodyRec body = live.get(i);
            int bit = 1 << body.layer;
            if (body.sensor || (bit & mask) == 0) {
                continue;
            }
            float[] hit = body.rayAabb(fromXMeters, fromYMeters, dx, dy);
            if (hit != null && hit[0] < bestT) {
                bestT = hit[0];
                best = body;
                bestPx = hit[1];
                bestPy = hit[2];
                bestNx = hit[3];
                bestNy = hit[4];
            }
        }
        if (best == null) {
            return null;
        }
        return new GdxPhysics.SimRayHit(best, bestPx, bestPy, bestNx, bestNy);
    }

    @Override
    public java.util.List<GdxPhysics.SimBody> overlapCircle(
            float centerXMeters, float centerYMeters, float radiusMeters, int mask) {
        java.util.List<GdxPhysics.SimBody> hits = new java.util.ArrayList<GdxPhysics.SimBody>();
        if (!(radiusMeters > 0f)) {
            return hits;
        }
        for (int i = 0; i < live.size(); i++) {
            SimBodyRec body = live.get(i);
            if (body.sensor || (1 << body.layer & mask) == 0) {
                continue;
            }
            if (body.overlapsCircle(centerXMeters, centerYMeters, radiusMeters)) {
                hits.add(body);
            }
        }
        return hits;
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
    public GdxPhysics.SimBody createCircle(
            BodyMode mode,
            float centerXMeters,
            float centerYMeters,
            float radiusMeters,
            float density,
            float angleRadians) {
        return createBox(
                mode,
                centerXMeters,
                centerYMeters,
                radiusMeters,
                radiusMeters,
                density,
                angleRadians);
    }

    @Override
    public void step(float fixedDt, int velocityIterations, int positionIterations) {
        stepCount++;
        for (int i = 0; i < live.size(); i++) {
            SimBodyRec body = live.get(i);
            if (body.sensor) {
                continue;
            }
            if (body.mode == BodyMode.DYNAMIC || body.character) {
                body.vx += (gravityX + body.forceX) * fixedDt;
                body.vy += (gravityY + body.forceY) * fixedDt;
                body.forceX = 0f;
                body.forceY = 0f;
                body.x += body.vx * fixedDt;
                body.y += body.vy * fixedDt;
            }
        }
        for (int i = 0; i < live.size(); i++) {
            for (int j = i + 1; j < live.size(); j++) {
                SimBodyRec a = live.get(i);
                SimBodyRec b = live.get(j);
                if (a.sensor || b.sensor || !a.collidesWith(b)) {
                    continue;
                }
                separate(a, b);
            }
        }
    }

    private static void separate(SimBodyRec a, SimBodyRec b) {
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
            if (aDynamic && bDynamic) {
                a.x -= sign * overlapX * 0.5f;
                b.x += sign * overlapX * 0.5f;
            } else if (aDynamic) {
                a.x -= sign * overlapX;
                a.vx = 0f;
            } else {
                b.x += sign * overlapX;
                b.vx = 0f;
            }
        } else {
            float sign = dy < 0f ? -1f : 1f;
            if (aDynamic && bDynamic) {
                a.y -= sign * overlapY * 0.5f;
                b.y += sign * overlapY * 0.5f;
            } else if (aDynamic) {
                a.y -= sign * overlapY;
                if (sign * a.vy > 0f) {
                    a.vy = 0f;
                }
            } else {
                b.y += sign * overlapY;
                if (sign * b.vy < 0f) {
                    b.vy = 0f;
                }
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
    public void setCharacter(GdxPhysics.SimBody body, boolean character) {
        ((SimBodyRec) body).character = character;
    }

    @Override
    public void setSensor(GdxPhysics.SimBody body, boolean sensor) {
        ((SimBodyRec) body).sensor = sensor;
    }

    @Override
    public boolean grounded(GdxPhysics.SimBody body) {
        SimBodyRec character = (SimBodyRec) body;
        if (!character.character) {
            return false;
        }
        float slop = 0.05f;
        for (int i = 0; i < live.size(); i++) {
            SimBodyRec other = live.get(i);
            if (other == character || other.sensor || !character.collidesWith(other)) {
                continue;
            }
            boolean horizontal = Math.abs(other.x - character.x) < character.halfW + other.halfW;
            float characterBottom = character.y - character.halfH;
            float otherTop = other.y + other.halfH;
            if (horizontal
                    && other.y < character.y
                    && Math.abs(characterBottom - otherTop) <= slop
                    && character.vy <= 0.05f) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean overlaps(GdxPhysics.SimBody a, GdxPhysics.SimBody b) {
        SimBodyRec left = (SimBodyRec) a;
        SimBodyRec right = (SimBodyRec) b;
        return Math.abs(right.x - left.x) < left.halfW + right.halfW
                && Math.abs(right.y - left.y) < left.halfH + right.halfH;
    }

    @Override
    public void dispose() {
        disposeCount++;
        destroyAll();
    }

    final class SimBodyRec implements GdxPhysics.SimBody {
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
        int layer;
        int mask = -1;
        boolean character;
        boolean sensor;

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
            float dx = xMeters - x;
            float dy = yMeters - y;
            x = xMeters;
            y = yMeters;
            angle = angleRadians;
            if (mode != BodyMode.KINEMATIC || (dx == 0f && dy == 0f)) {
                return;
            }
            for (int i = 0; i < live.size(); i++) {
                SimBodyRec other = live.get(i);
                if (other == this || other.mode != BodyMode.DYNAMIC) {
                    continue;
                }
                float slop = 1e-4f;
                if (collidesWith(other)
                        && Math.abs(other.x - x) <= halfW + other.halfW + slop
                        && Math.abs(other.y - y) <= halfH + other.halfH + slop) {
                    other.x += dx;
                    other.y += dy;
                }
            }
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

        boolean collidesWith(SimBodyRec other) {
            int aBit = 1 << layer;
            int bBit = 1 << other.layer;
            return (aBit & other.mask) != 0 && (bBit & mask) != 0;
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
    }
}
