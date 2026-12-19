package io.github.worldsmiths.core.gdx;

import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.Scene;
import io.github.worldsmiths.core.SceneMeshBagSupport;
import io.github.worldsmiths.core.SceneSeatFeed;
import io.github.worldsmiths.core.d3.D3;
import io.github.worldsmiths.core.d3.ModelBatch;
import io.github.worldsmiths.core.d3.ModelInstance;
import java.util.Collections;
import java.util.List;

/**
 * Host retained-3D drawer: syncs the bag binder via {@link SceneMeshBagSupport}, then
 * begins/renders/ends an engine-owned {@link ModelBatch} with bag {@link
 * EngineServices#worldCamera()} / {@link EngineServices#worldEnvironment()}. Recording-only
 * instances drive FakeD3 without GL.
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
        if (scene == null) {
            renderAll(Collections.<Scene>emptyList(), services);
        } else {
            renderAll(Collections.singletonList(scene), services);
        }
    }

    /**
     * Syncs every live root in insert order (no thrash between roots) and submits one ModelBatch.
     * Empty roots skip the batch (no begin/end). Package-visible for {@link GdxEngineHost}.
     */
    void renderAll(List<Scene> roots, EngineServices services) {
        if (disposed) {
            throw new IllegalStateException("SceneMeshRenderer is disposed");
        }
        if (services == null) {
            throw new NullPointerException("services");
        }
        D3 d3 = services.d3();
        if (roots == null || roots.isEmpty()) {
            SceneSeatFeed.applyLogicalViewport(services);
            SceneMeshBagSupport.syncAll(services, Collections.<Scene>emptyList(), d3);
            lastDrawnCount = 0;
            return;
        }
        SceneSeatFeed.apply(roots, services);
        Iterable<ModelInstance> ready = SceneMeshBagSupport.syncAll(services, roots, d3);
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
}
