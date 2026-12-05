package io.github.worldsmiths.samples.animation;

import io.github.worldsmiths.core.Draw2D;
import io.github.worldsmiths.core.DrawMode;
import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.Node;
import io.github.worldsmiths.core.Scene;
import io.github.worldsmiths.core.SceneWalk;
import io.github.worldsmiths.core.Sprite;
import io.github.worldsmiths.core.Transform2D;
import io.github.worldsmiths.core.Transform3D;
import io.github.worldsmiths.core.WorldsmithsGame;
import io.github.worldsmiths.core.animation.Ease;
import io.github.worldsmiths.core.animation.KeyframeTrack;
import io.github.worldsmiths.core.animation.SpriteChannel;
import io.github.worldsmiths.core.d3.D3;
import io.github.worldsmiths.core.d3.Environment;
import io.github.worldsmiths.core.d3.Model;
import io.github.worldsmiths.core.d3.ModelBatch;
import io.github.worldsmiths.core.d3.ModelInstance;
import io.github.worldsmiths.core.d3.PerspectiveCamera;
import io.github.worldsmiths.core.viewport.Viewport;

/**
 * Animation facade proof for ticket 08: engine-owned 2D tween + keyed sprite tint and Transform3D
 * motion with a sample mesh bridge. {@code update} must not lerp driven fields — {@code
 * animation()} owns writeback after physics.
 *
 * <p>Game sources stay free of LibGDX. Visible retained 2D spin is backlog <strong>08d</strong>;
 * flipbook/UV <strong>08b</strong>; Dynamic physics bodies are not animation targets
 * (kinematic → <strong>06d</strong>).
 */
public final class AnimationGame implements WorldsmithsGame {

    /** Tween start / end in scene cells (visible Draw2D rect). */
    static final float TWEEN_FROM_X = 2f;

    static final float TWEEN_FROM_Y = 10f;
    static final float TWEEN_TO_X = 14f;
    static final float TWEEN_TO_Y = 10f;
    /** Long enough to focus the window and run M2 minimize mid-flight. */
    static final float TWEEN_DURATION_SEC = 8f;

    /** Keyed sprite alpha: opaque → near-transparent → opaque (same wall clock as tweens). */
    static final float TINT_DURATION_SEC = 8f;

    static final float TINT_KEY_MID_A = 0.15f;

    static final float CUBE_FROM_X = -1.2f;
    static final float CUBE_TO_X = 1.2f;
    static final float CUBE_Y = 0.4f;
    static final float CUBE_Z = 0f;
    static final float CUBE_DURATION_SEC = 8f;
    static final float CUBE_SIZE = 0.5f;

    private EngineServices services;
    private Transform2D tweenPose;
    private Sprite tintSprite;
    private Transform2D tintPose;
    private Transform3D cubePose;

    private PerspectiveCamera camera;
    private Environment environment;
    private ModelBatch modelBatch;
    private Model cubeModel;
    private ModelInstance cubeInstance;

    @Override
    public void create(EngineServices services) {
        if (services == null) {
            throw new NullPointerException("services");
        }
        this.services = services;

        tweenPose = new Transform2D(TWEEN_FROM_X, TWEEN_FROM_Y);
        tintPose = new Transform2D(8f, 4f);
        tintSprite = new Sprite();
        tintSprite.r = 0.2f;
        tintSprite.g = 0.75f;
        tintSprite.b = 1f;
        tintSprite.a = 1f;

        cubePose = new Transform3D(CUBE_FROM_X, CUBE_Y, CUBE_Z);

        Scene scene = new Scene("animation");
        scene.add(new Node("tween-2d").add(tweenPose));
        scene.add(new Node("tint-sprite").add(tintPose).add(tintSprite));
        scene.add(new Node("cube-3d").add(cubePose));
        services.scenes().switchTo(scene);

        // Engine owns motion — no sample-local lerp of these fields in update.
        services
                .animation()
                .tweenTransform2D(
                        tweenPose, TWEEN_TO_X, TWEEN_TO_Y, TWEEN_DURATION_SEC, Ease.SMOOTH);
        services
                .animation()
                .playSprite(
                        tintSprite,
                        SpriteChannel.A,
                        KeyframeTrack.floats(
                                0f,
                                1f,
                                TINT_DURATION_SEC * 0.5f,
                                TINT_KEY_MID_A,
                                TINT_DURATION_SEC,
                                1f));
        services
                .animation()
                .tweenTransform3D(
                        cubePose, CUBE_TO_X, CUBE_Y, CUBE_Z, CUBE_DURATION_SEC, Ease.SMOOTH);

        services.graphics().setTitle("Animation — tween + keyed + 3D");
        setupMeshBridge();
    }

    @Override
    public void update(float delta) {
        // Engine animation ticks after physics inside pipeline.runFrame — do not lerp driven fields.
        if (camera != null) {
            camera.update();
        }
    }

    @Override
    public void render() {
        if (services == null || tweenPose == null || tintSprite == null || cubePose == null) {
            return;
        }
        float cell = SceneWalk.CELL_SIZE;
        float w = worldOrthoWidth();
        float h = worldOrthoHeight();
        Draw2D g = services.draw2d();
        g.setOrtho2D(0f, 0f, w, h);
        g.begin(DrawMode.FILLED);
        // Dark plate under the cyan tint target so alpha pulse is visible against the clear color.
        g.setColor(0.08f, 0.08f, 0.1f, 1f);
        fillCell(g, tintPose, 2.2f, 2.2f, cell);
        g.setColor(0.95f, 0.45f, 0.15f, 1f);
        fillCell(g, tweenPose, 1.2f, 1.2f, cell);
        // ShapeRenderer often draws opaque; scale RGB by Sprite.a so the keyed pulse is visible.
        float tintA = tintSprite.a;
        g.setColor(tintSprite.r * tintA, tintSprite.g * tintA, tintSprite.b * tintA, 1f);
        fillCell(g, tintPose, 1.5f, 1.5f, cell);
        g.end();

        if (modelBatch != null && cubeInstance != null && camera != null && environment != null) {
            writeInstanceTransform(cubeInstance, cubePose);
            modelBatch.begin(camera);
            modelBatch.render(cubeInstance, environment);
            modelBatch.end();
        }
    }

    @Override
    public void dispose() {
        cubeInstance = null;
        cubeModel = null;
        modelBatch = null;
        environment = null;
        camera = null;
    }

    private void setupMeshBridge() {
        D3 d3 = services.d3();
        float w = services.graphics().getWidth();
        float h = services.graphics().getHeight();
        if (w <= 0f) {
            w = 800f;
        }
        if (h <= 0f) {
            h = 600f;
        }
        camera = d3.createPerspectiveCamera(55f, w, h);
        camera.setNear(0.1f);
        camera.setFar(100f);
        camera.setPosition(0f, 1.4f, 3.2f);
        camera.setUp(0f, 1f, 0f);
        camera.lookAt(0f, 0.3f, 0f);
        camera.update();

        environment = d3.createEnvironment();
        environment.setAmbientLight(0.5f, 0.5f, 0.55f, 1f);
        environment.addDirectionalLight(0.9f, 0.9f, 0.85f, -0.35f, -1f, -0.25f);

        modelBatch = d3.createModelBatch();
        cubeModel =
                d3.createModelBuilder()
                        .createBox(CUBE_SIZE, CUBE_SIZE, CUBE_SIZE, 0.85f, 0.35f, 0.9f, 1f);
        cubeInstance = d3.createInstance(cubeModel);
        writeInstanceTransform(cubeInstance, cubePose);
    }

    private float worldOrthoWidth() {
        Viewport vp = services.viewport();
        int logical = vp.logicalWidth();
        if (logical > 0) {
            return logical;
        }
        float width = services.graphics().getWidth();
        return width > 0f ? width : 800f;
    }

    private float worldOrthoHeight() {
        Viewport vp = services.viewport();
        int logical = vp.logicalHeight();
        if (logical > 0) {
            return logical;
        }
        float height = services.graphics().getHeight();
        return height > 0f ? height : 600f;
    }

    private static void fillCell(
            Draw2D g, Transform2D pose, float widthCells, float heightCells, float cell) {
        float px = pose.x * cell;
        float py = pose.y * cell;
        float w = widthCells * cell;
        float h = heightCells * cell;
        g.rect(px - w * 0.5f, py - h * 0.5f, w, h);
    }

    private static void writeInstanceTransform(ModelInstance instance, Transform3D tx) {
        instance.setTranslationAndScaling(tx.x, tx.y, tx.z, tx.scale, tx.scale, tx.scale);
    }

    /** Package-visible for headless tests. */
    Transform2D tweenPose() {
        return tweenPose;
    }

    /** Package-visible for headless tests. */
    Sprite tintSprite() {
        return tintSprite;
    }

    /** Package-visible for headless tests. */
    Transform3D cubePose() {
        return cubePose;
    }
}
