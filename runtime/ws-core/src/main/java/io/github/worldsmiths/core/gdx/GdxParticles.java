package io.github.worldsmiths.core.gdx;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.ParticleEffect;
import com.badlogic.gdx.graphics.g2d.ParticleEffectPool;
import com.badlogic.gdx.graphics.g2d.ParticleEffectPool.PooledEffect;
import com.badlogic.gdx.graphics.g2d.ParticleEmitter;
import com.badlogic.gdx.graphics.g2d.Sprite;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Array;
import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.particles.Emitter2D;
import io.github.worldsmiths.core.particles.Emitter2DConfig;
import io.github.worldsmiths.core.particles.Emitter3D;
import io.github.worldsmiths.core.particles.Emitter3DConfig;
import io.github.worldsmiths.core.particles.ParticlePass;
import io.github.worldsmiths.core.particles.Particles;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * GDX-backed {@link Particles}: wraps LibGDX {@link ParticleEffect} (+ pool) for 2D, binds images
 * only via {@link GdxTextures} (never effect {@code ownsTexture} / imagesDir load), and draws with
 * an engine-owned {@link SpriteBatch}. Thin 3D billboard path lands in T3.
 */
final class GdxParticles implements Particles {
    private final GdxTextures textures;
    private final List<LiveEmitter> live = new ArrayList<LiveEmitter>();
    private final Map<String, ParticleEffectPool> pools = new HashMap<String, ParticleEffectPool>();
    private SpriteBatch batch;
    private int maxParticles = DEFAULT_MAX_PARTICLES;
    private int maxEmitters = DEFAULT_MAX_EMITTERS;
    private int liveParticleCount;
    private boolean disposed;

    GdxParticles(GdxTextures textures) {
        if (textures == null) {
            throw new IllegalArgumentException("textures must be non-null");
        }
        this.textures = textures;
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
        try {
            textures.require(config.texture());
        } catch (EngineException e) {
            throw new EngineException("Missing or unloadable particle texture: " + config.texture(), e);
        }
        // T3: billboard ParticleSystem. T2 keeps a live seat that ticks/draws as no-op GPU.
        StubEmitter3D emitter = new StubEmitter3D(config.maxParticles());
        live.add(emitter);
        return emitter;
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
        for (int i = live.size() - 1; i >= 0; i--) {
            live.get(i).release();
        }
        live.clear();
        pools.clear();
        if (batch != null) {
            batch.dispose();
            batch = null;
        }
    }

    private void drawPass(ParticlePass pass) {
        if (disposed) {
            return;
        }
        boolean any = false;
        for (int i = 0; i < live.size(); i++) {
            if (live.get(i).matchesPass(pass) && live.get(i).hasDrawable()) {
                any = true;
                break;
            }
        }
        if (!any) {
            return;
        }
        SpriteBatch spriteBatch = ensureBatch();
        float width = 800f;
        float height = 600f;
        if (Gdx.graphics != null) {
            int w = Gdx.graphics.getWidth();
            int h = Gdx.graphics.getHeight();
            if (w > 0) {
                width = w;
            }
            if (h > 0) {
                height = h;
            }
        }
        spriteBatch.setProjectionMatrix(new Matrix4().setToOrtho2D(0f, 0f, width, height));
        spriteBatch.begin();
        for (int i = 0; i < live.size(); i++) {
            LiveEmitter emitter = live.get(i);
            if (emitter.matchesPass(pass) && emitter.hasDrawable()) {
                emitter.draw(spriteBatch);
            }
        }
        spriteBatch.end();
    }

    private SpriteBatch ensureBatch() {
        if (batch == null) {
            batch = new SpriteBatch();
        }
        return batch;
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

    private boolean tryReserveParticle() {
        if (liveParticleCount >= maxParticles) {
            return false;
        }
        liveParticleCount++;
        return true;
    }

    private void releaseParticle() {
        if (liveParticleCount > 0) {
            liveParticleCount--;
        }
    }

    private interface LiveEmitter {
        void tick(float delta);

        void draw(SpriteBatch batch);

        boolean matchesPass(ParticlePass pass);

        boolean hasDrawable();

        void release();
    }

    private final class GdxEmitter2D implements Emitter2D, LiveEmitter {
        private final ParticlePass pass;
        private final int maxParticles;
        private final PooledEffect effect;
        private final ParticleEffectPool pool;
        private int particleCount;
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
            if (disposed) {
                return;
            }
            if (particleCount >= maxParticles || !tryReserveParticle()) {
                return;
            }
            particleCount++;
            emitting = true;
            effect.start();
        }

        @Override
        public void stop() {
            if (disposed || !emitting) {
                return;
            }
            emitting = false;
            effect.allowCompletion();
        }

        @Override
        public void dispose() {
            if (disposed) {
                return;
            }
            disposed = true;
            emitting = false;
            while (particleCount > 0) {
                particleCount--;
                releaseParticle();
            }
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
        public void draw(SpriteBatch batch) {
            if (!disposed) {
                effect.draw(batch);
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
        public void release() {
            dispose();
        }
    }

    private final class StubEmitter3D implements Emitter3D, LiveEmitter {
        private final int maxParticles;
        private int particleCount;
        private boolean disposed;

        StubEmitter3D(int maxParticles) {
            this.maxParticles = maxParticles;
        }

        @Override
        public void setPosition(float x, float y, float z) {}

        @Override
        public void emit() {
            if (disposed) {
                return;
            }
            if (particleCount >= maxParticles || !tryReserveParticle()) {
                return;
            }
            particleCount++;
        }

        @Override
        public void stop() {}

        @Override
        public void dispose() {
            if (disposed) {
                return;
            }
            disposed = true;
            while (particleCount > 0) {
                particleCount--;
                releaseParticle();
            }
            live.remove(this);
        }

        @Override
        public void tick(float delta) {}

        @Override
        public void draw(SpriteBatch batch) {}

        @Override
        public boolean matchesPass(ParticlePass pass) {
            return false;
        }

        @Override
        public boolean hasDrawable() {
            return false;
        }

        @Override
        public void release() {
            dispose();
        }
    }
}
