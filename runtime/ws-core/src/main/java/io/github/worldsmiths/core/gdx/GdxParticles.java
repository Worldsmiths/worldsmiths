package io.github.worldsmiths.core.gdx;

import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.particles.Emitter2D;
import io.github.worldsmiths.core.particles.Emitter2DConfig;
import io.github.worldsmiths.core.particles.Emitter3D;
import io.github.worldsmiths.core.particles.Emitter3DConfig;
import io.github.worldsmiths.core.particles.Particles;
import java.util.ArrayList;
import java.util.List;

/**
 * T1 stub seat for the GDX bag: compiles and ticks a live-emitter list without GPU draw (T2/T3).
 * Create validates config shape and caps; texture bind / SpriteBatch / billboard adapters land in
 * later tasks.
 */
final class GdxParticles implements Particles {
    private final List<StubEmitter> live = new ArrayList<StubEmitter>();
    private int maxParticles = DEFAULT_MAX_PARTICLES;
    private int maxEmitters = DEFAULT_MAX_EMITTERS;
    private int liveParticleCount;

    @Override
    public Emitter2D createEmitter2D(Emitter2DConfig config) {
        if (config == null || config.texture() == null || config.texture().isEmpty()) {
            throw new EngineException("Emitter2D requires a texture path");
        }
        if (live.size() >= maxEmitters) {
            throw new EngineException("Emitter cap exceeded: " + maxEmitters);
        }
        StubEmitter2D emitter = new StubEmitter2D(config.maxParticles());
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
        // T2/T3: advance GDX ParticleEffect / ParticleSystem. Stub keeps the schedule seat warm.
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

    private interface StubEmitter {
        void removeFromLive();
    }

    private final class StubEmitter2D implements Emitter2D, StubEmitter {
        private final int maxParticles;
        private int particleCount;
        private boolean disposed;

        StubEmitter2D(int maxParticles) {
            this.maxParticles = maxParticles;
        }

        @Override
        public void setPosition(float x, float y) {}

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
            removeFromLive();
        }

        @Override
        public void removeFromLive() {
            live.remove(this);
        }
    }

    private final class StubEmitter3D implements Emitter3D, StubEmitter {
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
            removeFromLive();
        }

        @Override
        public void removeFromLive() {
            live.remove(this);
        }
    }
}
