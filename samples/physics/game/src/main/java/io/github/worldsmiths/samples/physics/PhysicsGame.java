package io.github.worldsmiths.samples.physics;

import io.github.worldsmiths.core.Draw2D;
import io.github.worldsmiths.core.DrawMode;
import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.Node;
import io.github.worldsmiths.core.Scene;
import io.github.worldsmiths.core.SceneWalk;
import io.github.worldsmiths.core.Transform2D;
import io.github.worldsmiths.core.WorldsmithsGame;
import io.github.worldsmiths.core.physics.Body2D;
import io.github.worldsmiths.core.physics.Body2DConfig;
import io.github.worldsmiths.core.physics.BodyMode;
import io.github.worldsmiths.core.physics.Physics;
import io.github.worldsmiths.core.viewport.Viewport;

/**
 * Physics facade proof for ticket 06: STATIC floor + two DYNAMIC crates bound to live
 * {@link Transform2D}. Forces/impulses run only in {@code update}; the engine steps and writebacks
 * before world draw. Game sources stay free of LibGDX / Box2D.
 *
 * <p>Visuals are Draw2D AABBs centered on each transform (matching physics box centers). Retained
 * {@link io.github.worldsmiths.core.Sprite}s stay off this sample: SceneWalk always paints one
 * cell from the transform as a bottom-left corner, which misaligns with physics centers and cannot
 * stretch to the wide floor.
 *
 * <p>3D bodies remain backlog <strong>06b</strong>.
 */
public final class PhysicsGame implements WorldsmithsGame {

    /** Floor center in scene cells (matches Fake collide/rest geometry shifted into view). */
    static final float FLOOR_X = 12.5f;

    static final float FLOOR_Y = 2f;
    static final float FLOOR_W = 22f;
    static final float FLOOR_H = 1f;

    /** Overlapping crate spawn so they collide while falling onto the floor. */
    static final float LEFT_X = 12.1f;

    static final float RIGHT_X = 12.9f;
    static final float CRATE_Y = 14f;
    static final float CRATE_SIZE = 1f;

    /** Extra downward force each {@code update} (author cell space) — teaching forces-in-update. */
    static final float FALL_FORCE_Y = -8f;

    private EngineServices services;
    private Transform2D floorPose;
    private Transform2D leftPose;
    private Transform2D rightPose;
    private Body2D floorBody;
    private Body2D leftBody;
    private Body2D rightBody;

    @Override
    public void create(EngineServices services) {
        if (services == null) {
            throw new NullPointerException("services");
        }
        this.services = services;

        floorPose = new Transform2D(FLOOR_X, FLOOR_Y);
        leftPose = new Transform2D(LEFT_X, CRATE_Y);
        rightPose = new Transform2D(RIGHT_X, CRATE_Y);

        // Transforms only — draw centered AABBs in render() so visuals match physics centers/sizes.
        Scene scene = new Scene("physics");
        scene.add(new Node("floor").add(floorPose));
        scene.add(new Node("crate-left").add(leftPose));
        scene.add(new Node("crate-right").add(rightPose));
        services.scenes().switchTo(scene);

        Physics physics = services.physics();
        floorBody =
                physics.createBody2D(
                        new Body2DConfig().mode(BodyMode.STATIC).box(FLOOR_W, FLOOR_H).density(1f),
                        floorPose);
        leftBody =
                physics.createBody2D(
                        new Body2DConfig()
                                .mode(BodyMode.DYNAMIC)
                                .box(CRATE_SIZE, CRATE_SIZE)
                                .density(1f),
                        leftPose);
        rightBody =
                physics.createBody2D(
                        new Body2DConfig()
                                .mode(BodyMode.DYNAMIC)
                                .box(CRATE_SIZE, CRATE_SIZE)
                                .density(1f),
                        rightPose);

        services.graphics().setTitle("Physics — collide then rest");
    }

    @Override
    public void update(float delta) {
        if (services == null || leftBody == null || rightBody == null) {
            return;
        }
        // Forces only here — never dual-write DYNAMIC Transform2D.
        leftBody.applyForce(0f, FALL_FORCE_Y);
        rightBody.applyForce(0f, FALL_FORCE_Y);
    }

    @Override
    public void render() {
        if (services == null || floorPose == null || leftPose == null || rightPose == null) {
            return;
        }
        float cell = SceneWalk.CELL_SIZE;
        float w = worldOrthoWidth();
        float h = worldOrthoHeight();
        Draw2D g = services.draw2d();
        g.setOrtho2D(0f, 0f, w, h);
        g.begin(DrawMode.FILLED);
        g.setColor(0.35f, 0.42f, 0.32f, 1f);
        fillCentered(g, floorPose, FLOOR_W, FLOOR_H, cell);
        g.setColor(0.9f, 0.45f, 0.2f, 1f);
        fillCentered(g, leftPose, CRATE_SIZE, CRATE_SIZE, cell);
        g.setColor(0.25f, 0.55f, 0.95f, 1f);
        fillCentered(g, rightPose, CRATE_SIZE, CRATE_SIZE, cell);
        g.end();
    }

    @Override
    public void dispose() {
        if (leftBody != null) {
            leftBody.dispose();
            leftBody = null;
        }
        if (rightBody != null) {
            rightBody.dispose();
            rightBody = null;
        }
        if (floorBody != null) {
            floorBody.dispose();
            floorBody = null;
        }
    }

    private float worldOrthoWidth() {
        Viewport vp = services.viewport();
        int logical = vp.logicalWidth();
        if (logical > 0) {
            return logical;
        }
        float w = services.graphics().getWidth();
        return w > 0f ? w : 800f;
    }

    private float worldOrthoHeight() {
        Viewport vp = services.viewport();
        int logical = vp.logicalHeight();
        if (logical > 0) {
            return logical;
        }
        float h = services.graphics().getHeight();
        return h > 0f ? h : 600f;
    }

    private static void fillCentered(
            Draw2D g, Transform2D pose, float widthCells, float heightCells, float cell) {
        float px = pose.x * cell;
        float py = pose.y * cell;
        float w = widthCells * cell;
        float h = heightCells * cell;
        g.rect(px - w * 0.5f, py - h * 0.5f, w, h);
    }

    /** Package-visible for headless tests. */
    Transform2D floorPose() {
        return floorPose;
    }

    /** Package-visible for headless tests. */
    Transform2D leftPose() {
        return leftPose;
    }

    /** Package-visible for headless tests. */
    Transform2D rightPose() {
        return rightPose;
    }

    /** Package-visible for headless tests. */
    Body2D leftBody() {
        return leftBody;
    }

    /** Package-visible for headless tests. */
    Body2D rightBody() {
        return rightBody;
    }
}
