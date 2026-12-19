package io.github.worldsmiths.core.gdx;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.ParticleEffect;
import com.badlogic.gdx.graphics.g2d.ParticleEffectPool;
import com.badlogic.gdx.graphics.g2d.ParticleEffectPool.PooledEffect;
import com.badlogic.gdx.graphics.g2d.ParticleEmitter;
import com.badlogic.gdx.graphics.g2d.Sprite;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g3d.particles.ParticleController;
import com.badlogic.gdx.graphics.g3d.particles.ParticleSystem;
import com.badlogic.gdx.graphics.g3d.particles.batches.BillboardParticleBatch;
import com.badlogic.gdx.graphics.g3d.particles.emitters.RegularEmitter;
import com.badlogic.gdx.graphics.g3d.particles.influencers.ColorInfluencer;
import com.badlogic.gdx.graphics.g3d.particles.influencers.DynamicsInfluencer;
import com.badlogic.gdx.graphics.g3d.particles.influencers.DynamicsModifier.BrownianAcceleration;
import com.badlogic.gdx.graphics.g3d.particles.influencers.RegionInfluencer;
import com.badlogic.gdx.graphics.g3d.particles.influencers.ScaleInfluencer;
import com.badlogic.gdx.graphics.g3d.particles.influencers.SpawnInfluencer;
import com.badlogic.gdx.graphics.g3d.particles.renderers.BillboardRenderer;
import com.badlogic.gdx.graphics.g3d.particles.values.PointSpawnShapeValue;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Array;
import io.github.worldsmiths.core.Camera2DProjection;
import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.d3.Camera;
import io.github.worldsmiths.core.particles.Emitter2D;
import io.github.worldsmiths.core.particles.Emitter2DConfig;
import io.github.worldsmiths.core.particles.Emitter3D;
import io.github.worldsmiths.core.particles.Emitter3DConfig;
import io.github.worldsmiths.core.particles.ParticlePass;
import io.github.worldsmiths.core.particles.Particles;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntSupplier;

/**
 * GDX-backed {@link Particles}: wraps LibGDX {@link ParticleEffect} (+ pool) for 2D and
 * {@code g3d.particles} billboard controllers for thin 3D. Textures bind only via {@link
 * GdxTextures} (never effect {@code ownsTexture} / imagesDir load). 2D draws with an engine-owned
 * {@link SpriteBatch}; 3D draws with a private {@link com.badlogic.gdx.graphics.g3d.ModelBatch}
 * {@code render(RenderableProvider)} against {@link ParticleSystem}. WORLD 2D ortho uses logical
 * (+ graphics fallback); OVERLAY uses display/window — never presentRect as in-FBO ortho.
 */
final class GdxParticles implements Particles {
    private final GdxTextures textures;
    private final IntSupplier worldOrthoWidth;
    private final IntSupplier worldOrthoHeight;
    private final IntSupplier overlayOrthoWidth;
    private final IntSupplier overlayOrthoHeight;
    private final List<LiveEmitter> live = new ArrayList<LiveEmitter>();
    private final Map<String, ParticleEffectPool> pools = new HashMap<String, ParticleEffectPool>();
    /**
     * One {@link BillboardParticleBatch} per texture identity. LibGDX {@code setTexture} clears the
     * batch renderable list — never rebind mid {@link ParticleSystem} begin/end.
     */
    private final Map<Texture, BillboardParticleBatch> billboardBatches =
            new IdentityHashMap<Texture, BillboardParticleBatch>();
    private final Matrix4 tmpTransform = new Matrix4();
    private SpriteBatch batch;
    private ParticleSystem particleSystem;
    private com.badlogic.gdx.graphics.g3d.ModelBatch modelBatch;
    private Camera activeCamera;
    private EngineServices cameraServices;

    void bindCameraServices(EngineServices cameraServices) {
        this.cameraServices = cameraServices;
    }
    private int maxParticles = DEFAULT_MAX_PARTICLES;
    private int maxEmitters = DEFAULT_MAX_EMITTERS;
    private int liveParticleCount;
    private boolean disposed;

    /** Package-visible dispose-order probe for tests; null outside tests. */
    static List<String> disposeOrderProbe;

    /** Headless / dispose tests: graphics-sized ortho for both passes (no Viewport wiring). */
    GdxParticles(GdxTextures textures) {
        this(
                textures,
                graphicsWidthSupplier(),
                graphicsHeightSupplier(),
                graphicsWidthSupplier(),
                graphicsHeightSupplier());
    }

    /**
     * Bag-time wiring: WORLD suppliers = logical(+graphics fallback); OVERLAY = display/window.
     */
    GdxParticles(
            GdxTextures textures,
            IntSupplier worldOrthoWidth,
            IntSupplier worldOrthoHeight,
            IntSupplier overlayOrthoWidth,
            IntSupplier overlayOrthoHeight) {
        if (textures == null) {
            throw new IllegalArgumentException("textures must be non-null");
        }
        if (worldOrthoWidth == null
                || worldOrthoHeight == null
                || overlayOrthoWidth == null
                || overlayOrthoHeight == null) {
            throw new IllegalArgumentException("ortho suppliers must be non-null");
        }
        this.textures = textures;
        this.worldOrthoWidth = worldOrthoWidth;
        this.worldOrthoHeight = worldOrthoHeight;
        this.overlayOrthoWidth = overlayOrthoWidth;
        this.overlayOrthoHeight = overlayOrthoHeight;
    }

    private static IntSupplier graphicsWidthSupplier() {
        return new IntSupplier() {
            @Override
            public int getAsInt() {
                if (Gdx.graphics != null) {
                    int w = Gdx.graphics.getWidth();
                    if (w > 0) {
                        return w;
                    }
                }
                return 800;
            }
        };
    }

    private static IntSupplier graphicsHeightSupplier() {
        return new IntSupplier() {
            @Override
            public int getAsInt() {
                if (Gdx.graphics != null) {
                    int h = Gdx.graphics.getHeight();
                    if (h > 0) {
                        return h;
                    }
                }
                return 600;
            }
        };
    }

    @Override
    public Emitter2D createEmitter2D(Emitter2DConfig config) {
        if (config == null || config.texture() == null || config.texture().isEmpty()) {
            throw new EngineException("Emitter2D requires a texture path");
        }
        if (live.size() >= maxEmitters) {
            throw new EngineException("Emitter cap exceeded: " + maxEmitters);
        }
        Texture texture;
        try {
            texture = textures.require(config.texture());
        } catch (EngineException e) {
            throw new EngineException("Missing or unloadable particle texture: " + config.texture(), e);
        }
        if (texture == null) {
            throw new EngineException("Missing or unloadable particle texture: " + config.texture());
        }
        ParticleEffectPool pool = poolFor(config.texture(), texture, config.maxParticles());
        PooledEffect effect = pool.obtain();
        effect.setPosition(0f, 0f);
        effect.allowCompletion();
        GdxEmitter2D emitter = new GdxEmitter2D(config, effect, pool);
        live.add(emitter);
        return emitter;
    }

    @Override
    public Emitter3D createEmitter3D(Emitter3DConfig config) {
        if (config == null || config.texture() == null || config.texture().isEmpty()) {
            throw new EngineException("Emitter3D requires a texture path");
        }
        if (live.size() >= maxEmitters) {
            throw new EngineException("Emitter cap exceeded: " + maxEmitters);
        }
        Texture texture;
        try {
            texture = textures.require(config.texture());
        } catch (EngineException e) {
            throw new EngineException("Missing or unloadable particle texture: " + config.texture(), e);
        }
        if (texture == null) {
            throw new EngineException("Missing or unloadable particle texture: " + config.texture());
        }
        BillboardParticleBatch batch = batchFor(texture);
        com.badlogic.gdx.graphics.g3d.particles.ParticleEffect effect =
                buildBillboardEffect(batch, texture, config.maxParticles());
        effect.init();
        particleSystem.add(effect);
        GdxEmitter3D emitter = new GdxEmitter3D(config, effect);
        live.add(emitter);
        return emitter;
    }

    @Override
    public void setActiveCamera(Camera camera) {
        this.activeCamera = camera;
    }

    @Override
    public void setMaxParticles(int maxParticles) {
        this.maxParticles = Math.max(0, maxParticles);
    }

    @Override
    public int maxParticles() {
        return maxParticles;
    }

    @Override
    public void setMaxEmitters(int maxEmitters) {
        this.maxEmitters = Math.max(0, maxEmitters);
    }

    @Override
    public int maxEmitters() {
        return maxEmitters;
    }

    @Override
    public void tickAll(float delta) {
        if (disposed) {
            return;
        }
        for (int i = 0; i < live.size(); i++) {
            live.get(i).tick(delta);
        }
    }

    @Override
    public void drawWorld() {
        drawPass(ParticlePass.WORLD);
    }

    @Override
    public void drawOverlay() {
        drawPass(ParticlePass.OVERLAY);
    }

    void dispose() {
        if (disposed) {
            return;
        }
        disposed = true;
        if (disposeOrderProbe != null) {
            disposeOrderProbe.add("particles");
        }
        for (int i = live.size() - 1; i >= 0; i--) {
            live.get(i).release();
        }
        live.clear();
        pools.clear();
        if (batch != null) {
            batch.dispose();
            batch = null;
        }
        if (particleSystem != null) {
            particleSystem.removeAll();
            particleSystem = null;
        }
        billboardBatches.clear();
        if (modelBatch != null) {
            modelBatch.dispose();
            modelBatch = null;
        }
    }

    private void drawPass(ParticlePass pass) {
        if (disposed) {
            return;
        }
        draw2DPass(pass);
        draw3DPass(pass);
    }

    private void draw2DPass(ParticlePass pass) {
        boolean any = false;
        for (int i = 0; i < live.size(); i++) {
            LiveEmitter emitter = live.get(i);
            if (!emitter.is3D() && emitter.matchesPass(pass) && emitter.hasDrawable()) {
                any = true;
                break;
            }
        }
        if (!any) {
            return;
        }
        SpriteBatch spriteBatch = ensureBatch();
        float width;
        float height;
        float originX = 0f;
        float originY = 0f;
        if (pass == ParticlePass.WORLD) {
            width = positiveOrDefault(worldOrthoWidth.getAsInt(), 800);
            height = positiveOrDefault(worldOrthoHeight.getAsInt(), 600);
            Camera2DProjection projection =
                    cameraServices == null
                            ? Camera2DProjection.of(null, width, height)
                            : Camera2DProjection.of(cameraServices.worldCamera2D(), width, height);
            originX = projection.x;
            originY = projection.y;
            width = projection.width;
            height = projection.height;
        } else {
            width = positiveOrDefault(overlayOrthoWidth.getAsInt(), 800);
            height = positiveOrDefault(overlayOrthoHeight.getAsInt(), 600);
        }
        spriteBatch.setProjectionMatrix(new Matrix4().setToOrtho2D(originX, originY, width, height));
        spriteBatch.begin();
        for (int i = 0; i < live.size(); i++) {
            LiveEmitter emitter = live.get(i);
            if (!emitter.is3D() && emitter.matchesPass(pass) && emitter.hasDrawable()) {
                emitter.draw2d(spriteBatch);
            }
        }
        spriteBatch.end();
    }

    private void draw3DPass(ParticlePass pass) {
        if (activeCamera == null || particleSystem == null || billboardBatches.isEmpty()) {
            return;
        }
        boolean any = false;
        for (int i = 0; i < live.size(); i++) {
            LiveEmitter emitter = live.get(i);
            if (emitter.is3D() && emitter.matchesPass(pass) && emitter.hasDrawable()) {
                any = true;
                break;
            }
        }
        if (!any) {
            return;
        }
        com.badlogic.gdx.graphics.Camera gdxCam = unwrapCamera(activeCamera);
        for (BillboardParticleBatch billboardBatch : billboardBatches.values()) {
            billboardBatch.setCamera(gdxCam);
        }
        // No setTexture here or in draw3d — LibGDX BillboardParticleBatch.setTexture clears
        // renderables; each batch was bound once in batchFor at emitter create.
        particleSystem.begin();
        for (int i = 0; i < live.size(); i++) {
            LiveEmitter emitter = live.get(i);
            if (emitter.is3D() && emitter.matchesPass(pass) && emitter.hasDrawable()) {
                emitter.draw3d();
            }
        }
        particleSystem.end();
        com.badlogic.gdx.graphics.g3d.ModelBatch mb = ensureModelBatch();
        mb.begin(gdxCam);
        mb.render(particleSystem);
        mb.end();
    }

    private void ensure3D() {
        if (particleSystem != null) {
            return;
        }
        particleSystem = new ParticleSystem();
        modelBatch = new com.badlogic.gdx.graphics.g3d.ModelBatch();
    }

    /**
     * Returns the billboard batch for {@code texture}, creating and binding it once. Safe for
     * multi-emitter passes: siblings with different textures use different batches; same texture
     * shares one batch without mid-pass {@code setTexture}.
     */
    private BillboardParticleBatch batchFor(Texture texture) {
        ensure3D();
        BillboardParticleBatch existing = billboardBatches.get(texture);
        if (existing != null) {
            return existing;
        }
        BillboardParticleBatch batch = new BillboardParticleBatch();
        batch.setTexture(texture);
        particleSystem.add(batch);
        billboardBatches.put(texture, batch);
        return batch;
    }

    /**
     * True when calling {@code BillboardParticleBatch.setTexture} that many times inside one
     * begin/end would clear prior submitters (LibGDX frees/clears the renderable list).
     */
    static boolean midPassSetTextureClobbersPriorSubmitters(int setTextureCallsInSameBeginEnd) {
        return setTextureCallsInSameBeginEnd > 1;
    }

    /**
     * Headless model of per-texture batch slots used by {@link #batchFor(Texture)}. Package-visible
     * for unit tests without a live GL {@link Texture}.
     */
    static final class BillboardBatchSlots {
        private final Map<Object, Object> slots = new IdentityHashMap<Object, Object>();

        Object batchKeyFor(Object textureKey) {
            Object existing = slots.get(textureKey);
            if (existing != null) {
                return existing;
            }
            Object key = new Object();
            slots.put(textureKey, key);
            return key;
        }

        int size() {
            return slots.size();
        }
    }

    private static float positiveOrDefault(int value, float fallback) {
        return value > 0 ? value : fallback;
    }

    /** Package-visible: WORLD/OVERLAY ortho width chosen for {@link #draw2DPass}. */
    int orthoWidthForPass(ParticlePass pass) {
        return pass == ParticlePass.WORLD
                ? worldOrthoWidth.getAsInt()
                : overlayOrthoWidth.getAsInt();
    }

    /** Package-visible: WORLD/OVERLAY ortho height chosen for {@link #draw2DPass}. */
    int orthoHeightForPass(ParticlePass pass) {
        return pass == ParticlePass.WORLD
                ? worldOrthoHeight.getAsInt()
                : overlayOrthoHeight.getAsInt();
    }

    private SpriteBatch ensureBatch() {
        if (batch == null) {
            batch = new SpriteBatch();
        }
        return batch;
    }

    private com.badlogic.gdx.graphics.g3d.ModelBatch ensureModelBatch() {
        if (modelBatch == null) {
            modelBatch = new com.badlogic.gdx.graphics.g3d.ModelBatch();
        }
        return modelBatch;
    }

    private ParticleEffectPool poolFor(String texturePath, Texture texture, int maxParticles) {
        String key = texturePath + "#" + maxParticles;
        ParticleEffectPool existing = pools.get(key);
        if (existing != null) {
            return existing;
        }
        ParticleEffect prototype = buildEffect(texture, maxParticles);
        ParticleEffectPool pool = new ParticleEffectPool(prototype, 2, Math.max(4, maxEmitters));
        pools.put(key, pool);
        return pool;
    }

    /**
     * Builds a continuous spark-style effect. Sprite is bound from {@link GdxTextures}; {@link
     * ParticleEffect} never takes ownership of the texture (no imagesDir / ownsTexture path).
     */
    private static ParticleEffect buildEffect(Texture texture, int maxParticles) {
        ParticleEmitter emitter = new ParticleEmitter();
        emitter.setName("ws");
        emitter.setContinuous(true);
        emitter.setMaxParticleCount(Math.max(1, maxParticles));
        emitter.setMinParticleCount(0);
        Array<Sprite> sprites = new Array<Sprite>(1);
        sprites.add(new Sprite(texture));
        emitter.setSprites(sprites);

        emitter.getDuration().setLow(1000f);
        emitter.getEmission().setHigh(32f);
        emitter.getEmission().setLow(16f);
        emitter.getLife().setHigh(600f, 900f);
        emitter.getLife().setLow(400f);
        emitter.getXScale().setHigh(8f, 14f);
        emitter.getXScale().setLow(4f);
        emitter.getVelocity().setActive(true);
        emitter.getVelocity().setHigh(40f, 80f);
        emitter.getVelocity().setLow(10f);
        emitter.getAngle().setActive(true);
        emitter.getAngle().setHigh(0f, 360f);
        emitter.getAngle().setLow(0f);
        emitter.getTransparency().setHigh(1f);
        emitter.getTransparency().setLow(0f);
        emitter.getTransparency().setTimeline(new float[] {0f, 1f});
        emitter.getTransparency().setScaling(new float[] {1f, 0f});
        emitter.setAdditive(true);

        ParticleEffect effect = new ParticleEffect();
        effect.getEmitters().add(emitter);
        // ownsTexture stays false — Sprite wraps the GdxTextures-cached Texture.
        return effect;
    }

    /**
     * Programmatic billboard controller (no {@code .pfx} / AssetManager — packaged effects are
     * 05m). Texture is the shared {@link GdxTextures} cache entry; never ownsTexture. {@code batch}
     * is the per-texture slot from {@link #batchFor(Texture)} (bound once; not rebound on draw).
     */
    private static com.badlogic.gdx.graphics.g3d.particles.ParticleEffect buildBillboardEffect(
            BillboardParticleBatch batch, Texture texture, int maxParticles) {
        RegularEmitter emitter = new RegularEmitter();
        emitter.getDuration().setLow(1000f);
        emitter.getEmission().setHigh(48f);
        emitter.getEmission().setLow(24f);
        emitter.getLife().setHigh(700f, 1100f);
        emitter.getLife().setLow(400f);
        emitter.setMaxParticleCount(Math.max(1, maxParticles));
        emitter.setContinuous(true);

        PointSpawnShapeValue pointSpawn = new PointSpawnShapeValue();
        pointSpawn.xOffsetValue.setLow(-0.15f, 0.15f);
        pointSpawn.xOffsetValue.setActive(true);
        pointSpawn.yOffsetValue.setLow(0f, 0.25f);
        pointSpawn.yOffsetValue.setActive(true);
        pointSpawn.zOffsetValue.setLow(-0.15f, 0.15f);
        pointSpawn.zOffsetValue.setActive(true);
        SpawnInfluencer spawn = new SpawnInfluencer(pointSpawn);

        ScaleInfluencer scale = new ScaleInfluencer();
        scale.value.setTimeline(new float[] {0f, 1f});
        scale.value.setScaling(new float[] {1f, 0f});
        scale.value.setLow(0.05f);
        scale.value.setHigh(0.35f);

        ColorInfluencer.Single color = new ColorInfluencer.Single();
        color.colorValue.setColors(new float[] {1f, 0.85f, 0.4f, 0.4f, 0.2f, 0.05f});
        color.colorValue.setTimeline(new float[] {0f, 1f});
        color.alphaValue.setHigh(1f);
        color.alphaValue.setTimeline(new float[] {0f, 0.4f, 1f});
        color.alphaValue.setScaling(new float[] {0.8f, 1f, 0f});

        DynamicsInfluencer dynamics = new DynamicsInfluencer();
        BrownianAcceleration brownian = new BrownianAcceleration();
        brownian.strengthValue.setTimeline(new float[] {0f, 1f});
        brownian.strengthValue.setScaling(new float[] {0.4f, 1f});
        brownian.strengthValue.setHigh(1.5f);
        brownian.strengthValue.setLow(0.2f);
        dynamics.velocities.add(brownian);

        ParticleController controller =
                new ParticleController(
                        "ws-billboard",
                        emitter,
                        new BillboardRenderer(batch),
                        new RegionInfluencer.Single(texture),
                        spawn,
                        scale,
                        color,
                        dynamics);
        return new com.badlogic.gdx.graphics.g3d.particles.ParticleEffect(controller);
    }

    private static com.badlogic.gdx.graphics.Camera unwrapCamera(Camera camera) {
        if (camera instanceof GdxPerspectiveCamera) {
            return ((GdxPerspectiveCamera) camera).delegate();
        }
        if (camera instanceof GdxOrthographicCamera) {
            return ((GdxOrthographicCamera) camera).delegate();
        }
        throw new IllegalArgumentException(
                "active particles camera must come from D3.createPerspectiveCamera() or createOrthographicCamera()");
    }

    /**
     * Reserves up to {@code requested} from the global worst-case live-particle budget. Returns the
     * amount reserved (0 when exhausted). Emit stays best-effort (no throw).
     */
    private int tryReserveParticles(int requested) {
        if (requested <= 0 || liveParticleCount >= maxParticles) {
            return 0;
        }
        int available = maxParticles - liveParticleCount;
        int reserved = requested < available ? requested : available;
        liveParticleCount += reserved;
        return reserved;
    }

    private void releaseParticles(int count) {
        if (count <= 0) {
            return;
        }
        liveParticleCount -= count;
        if (liveParticleCount < 0) {
            liveParticleCount = 0;
        }
    }

    private interface LiveEmitter {
        void tick(float delta);

        void draw2d(SpriteBatch batch);

        void draw3d();

        boolean matchesPass(ParticlePass pass);

        boolean hasDrawable();

        boolean is3D();

        void release();
    }

    private final class GdxEmitter2D implements Emitter2D, LiveEmitter {
        private final ParticlePass pass;
        private final int maxParticles;
        private final PooledEffect effect;
        private final ParticleEffectPool pool;
        private int reservedParticles;
        private boolean emitting;
        private boolean disposed;

        GdxEmitter2D(Emitter2DConfig config, PooledEffect effect, ParticleEffectPool pool) {
            this.pass = config.pass();
            this.maxParticles = config.maxParticles();
            this.effect = effect;
            this.pool = pool;
        }

        @Override
        public void setPosition(float x, float y) {
            if (!disposed) {
                effect.setPosition(x, y);
            }
        }

        @Override
        public void emit() {
            if (disposed || emitting) {
                return;
            }
            int reserved = tryReserveParticles(maxParticles);
            if (reserved <= 0) {
                return;
            }
            reservedParticles = reserved;
            emitting = true;
            Array<ParticleEmitter> emitters = effect.getEmitters();
            for (int i = 0; i < emitters.size; i++) {
                emitters.get(i).setMaxParticleCount(Math.max(1, reserved));
            }
            effect.start();
        }

        @Override
        public void stop() {
            if (disposed || !emitting) {
                return;
            }
            emitting = false;
            releaseParticles(reservedParticles);
            reservedParticles = 0;
            effect.allowCompletion();
        }

        @Override
        public void dispose() {
            if (disposed) {
                return;
            }
            disposed = true;
            emitting = false;
            releaseParticles(reservedParticles);
            reservedParticles = 0;
            live.remove(this);
            pool.free(effect);
        }

        @Override
        public void tick(float delta) {
            if (!disposed) {
                effect.update(delta);
            }
        }

        @Override
        public void draw2d(SpriteBatch batch) {
            if (!disposed) {
                effect.draw(batch);
            }
        }

        @Override
        public void draw3d() {}

        @Override
        public boolean matchesPass(ParticlePass pass) {
            return this.pass == pass;
        }

        @Override
        public boolean hasDrawable() {
            return !disposed && (emitting || !effect.isComplete());
        }

        @Override
        public boolean is3D() {
            return false;
        }

        @Override
        public void release() {
            dispose();
        }
    }

    private final class GdxEmitter3D implements Emitter3D, LiveEmitter {
        private final ParticlePass pass;
        private final int maxParticles;
        private final com.badlogic.gdx.graphics.g3d.particles.ParticleEffect effect;
        private final RegularEmitter regularEmitter;
        private float x;
        private float y;
        private float z;
        private int reservedParticles;
        private boolean emitting;
        private boolean disposed;

        GdxEmitter3D(
                Emitter3DConfig config,
                com.badlogic.gdx.graphics.g3d.particles.ParticleEffect effect) {
            this.pass = config.pass();
            this.maxParticles = config.maxParticles();
            this.effect = effect;
            ParticleController controller = effect.getControllers().first();
            this.regularEmitter = (RegularEmitter) controller.emitter;
        }

        @Override
        public void setPosition(float x, float y, float z) {
            this.x = x;
            this.y = y;
            this.z = z;
            if (!disposed) {
                effect.setTransform(tmpTransform.idt().translate(x, y, z));
            }
        }

        @Override
        public void emit() {
            if (disposed || emitting) {
                return;
            }
            int reserved = tryReserveParticles(maxParticles);
            if (reserved <= 0) {
                return;
            }
            reservedParticles = reserved;
            emitting = true;
            regularEmitter.setMaxParticleCount(Math.max(1, reserved));
            regularEmitter.setEmissionMode(RegularEmitter.EmissionMode.Enabled);
            effect.start();
            effect.setTransform(tmpTransform.idt().translate(x, y, z));
        }

        @Override
        public void stop() {
            if (disposed || !emitting) {
                return;
            }
            emitting = false;
            releaseParticles(reservedParticles);
            reservedParticles = 0;
            regularEmitter.setEmissionMode(RegularEmitter.EmissionMode.EnabledUntilCycleEnd);
        }

        @Override
        public void dispose() {
            if (disposed) {
                return;
            }
            disposed = true;
            emitting = false;
            releaseParticles(reservedParticles);
            reservedParticles = 0;
            live.remove(this);
            if (particleSystem != null) {
                particleSystem.remove(effect);
            }
            effect.dispose();
        }

        @Override
        public void tick(float delta) {
            if (!disposed) {
                effect.update(delta);
            }
        }

        @Override
        public void draw2d(SpriteBatch batch) {}

        @Override
        public void draw3d() {
            if (!disposed) {
                // Texture was bound once on this effect's per-texture batch at create.
                effect.draw();
            }
        }

        @Override
        public boolean matchesPass(ParticlePass pass) {
            return this.pass == pass;
        }

        @Override
        public boolean hasDrawable() {
            return !disposed && (emitting || !effect.isComplete());
        }

        @Override
        public boolean is3D() {
            return true;
        }

        @Override
        public void release() {
            dispose();
        }
    }
}
