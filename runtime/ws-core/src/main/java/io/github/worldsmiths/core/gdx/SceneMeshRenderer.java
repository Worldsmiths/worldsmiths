package io.github.worldsmiths.core.gdx;

import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.Scene;
import io.github.worldsmiths.core.SceneMeshBinder;
import io.github.worldsmiths.core.d3.D3;
import io.github.worldsmiths.core.d3.ModelBatch;
import io.github.worldsmiths.core.d3.ModelInstance;

/**
 * Host retained-3D drawer: syncs the bag {@link SceneMeshBinder}, then begins/renders/ends an
 * engine-owned {@link ModelBatch} with bag {@link EngineServices#worldCamera()} / {@link
 * EngineServices#worldEnvironment()}. Recording-only instances drive FakeD3 without GL.
 */
public final class SceneMeshRenderer {

    private ModelBatch batch;
    private final boolean ownsBatch;
    private int lastDrawnCount;
    private boolean disposed;

    /**
     * Recording-only instance: lazily creates a {@link ModelBatch} from the bag {@link D3} on first
     * render. Package-visible test seam mirroring {@link SceneShapeRenderer#recordingOnly()}.
     */
    static SceneMeshRenderer recordingOnly() {
        return new SceneMeshRenderer(null, true);
    }

    /**
     * Production drawer. When {@code batch} is null, creates one from {@link D3#createModelBatch()}
     * on first render and owns dispose.
     */
    SceneMeshRenderer(ModelBatch batch) {
        this(batch, batch == null);
    }

    private SceneMeshRenderer(ModelBatch batch, boolean ownsBatch) {
        this.batch = batch;
        this.ownsBatch = ownsBatch;
    }

    /**
     * Syncs the bag binder for {@code scene} and submits ready instances. Null scene skips the
     * batch (no begin/end). Package-visible for {@link GdxEngineHost}.
     */
    void render(Scene scene, EngineServices services) {
        if (disposed) {
            throw new IllegalStateException("SceneMeshRenderer is disposed");
        }
        if (services == null) {
            throw new NullPointerException("services");
        }
        SceneMeshBinder binder = binderFor(services);
        D3 d3 = services.d3();
        if (scene == null) {
            binder.sync(null, d3);
            lastDrawnCount = 0;
            return;
        }
        Iterable<ModelInstance> ready = binder.sync(scene, d3);
        ModelBatch mb = ensureBatch(d3);
        int drawn = 0;
        mb.begin(services.worldCamera());
        try {
            for (ModelInstance instance : ready) {
                mb.render(instance, services.worldEnvironment());
                drawn++;
            }
        } finally {
            mb.end();
        }
        lastDrawnCount = drawn;
    }

    /** How many instances were submitted on the most recent {@link #render}; 0 when skipped. */
    public int lastDrawnCount() {
        return lastDrawnCount;
    }

    boolean isDisposed() {
        return disposed;
    }

    void dispose() {
        if (disposed) {
            return;
        }
        disposed = true;
        if (ownsBatch && batch != null) {
            batch.dispose();
            batch = null;
        }
    }

    private ModelBatch ensureBatch(D3 d3) {
        if (batch == null) {
            batch = d3.createModelBatch();
        }
        return batch;
    }

    static SceneMeshBinder binderFor(EngineServices services) {
        if (services instanceof FakeEngineServices) {
            return ((FakeEngineServices) services).sceneMeshBinder();
        }
        return GdxEngineServices.requireSceneMeshBinder(services);
    }
}
