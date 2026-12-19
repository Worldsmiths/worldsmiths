package io.github.worldsmiths.core.particles;

import io.github.worldsmiths.core.Camera2DProjection;
import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.FakeScheduleSeq;
import io.github.worldsmiths.core.FakeTextures;
import io.github.worldsmiths.core.d3.Camera;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.IntSupplier;

/**
 * Recording {@link Particles} for headless tests. Seed textures via the shared {@link FakeTextures}
 * (or {@link #putTexture}), then assert ordered CREATE/SET_POSITION/EMIT/UPDATE/DIE/DISPOSE kinds
 * without GPU.
 * Draw commands record pass-aware ortho W/H from bag-time IntSuppliers (WORLD=logical+fallback,
 * OVERLAY=display).
 */
public final class FakeParticles implements Particles {
    private final FakeTextures textures;
    private final FakeScheduleSeq scheduleSeq;
    private final IntSupplier worldOrthoWidth;
    private final IntSupplier worldOrthoHeight;
    private final IntSupplier overlayOrthoWidth;
    private final IntSupplier overlayOrthoHeight;
    private final List<Command> commands = new ArrayList<Command>();
    private final List<LiveEmitter> live = new ArrayList<LiveEmitter>();
    private Camera activeCamera;
    private EngineServices cameraServices;
    private int maxParticles = DEFAULT_MAX_PARTICLES;
    private int maxEmitters = DEFAULT_MAX_EMITTERS;
    private int liveParticleCount;

    public FakeParticles(FakeTextures textures) {
        this(textures, zeroSupplier(), zeroSupplier(), zeroSupplier(), zeroSupplier());
    }

    /**
     * Bag-time wiring: WORLD suppliers are logical(+graphics fallback); OVERLAY suppliers are
     * display/window sizes.
     */
    public FakeParticles(
            FakeTextures textures,
            IntSupplier worldOrthoWidth,
            IntSupplier worldOrthoHeight,
            IntSupplier overlayOrthoWidth,
            IntSupplier overlayOrthoHeight) {
        this(
                textures,
                worldOrthoWidth,
                worldOrthoHeight,
                overlayOrthoWidth,
                overlayOrthoHeight,
                new FakeScheduleSeq());
    }

    /**
     * Same as the ortho constructor, sharing {@code scheduleSeq} with {@link
     * io.github.worldsmiths.core.physics.FakePhysics} for cross-facade STEP/UPDATE order.
     */
    public FakeParticles(
            FakeTextures textures,
            IntSupplier worldOrthoWidth,
            IntSupplier worldOrthoHeight,
            IntSupplier overlayOrthoWidth,
            IntSupplier overlayOrthoHeight,
            FakeScheduleSeq scheduleSeq) {
        if (textures == null) {
            throw new IllegalArgumentException("textures must be non-null");
        }
        if (worldOrthoWidth == null
                || worldOrthoHeight == null
                || overlayOrthoWidth == null
                || overlayOrthoHeight == null) {
            throw new IllegalArgumentException("ortho suppliers must be non-null");
        }
        if (scheduleSeq == null) {
            throw new IllegalArgumentException("scheduleSeq must be non-null");
        }
        this.textures = textures;
        this.scheduleSeq = scheduleSeq;
        this.worldOrthoWidth = worldOrthoWidth;
        this.worldOrthoHeight = worldOrthoHeight;
        this.overlayOrthoWidth = overlayOrthoWidth;
        this.overlayOrthoHeight = overlayOrthoHeight;
    }

    private static IntSupplier zeroSupplier() {
        return new IntSupplier() {
            @Override
            public int getAsInt() {
                return 0;
            }
        };
    }

    /** Marks an internal path as bindable for create (delegates to {@link FakeTextures#putTexture}). */
    public void putTexture(String internalPath) {
        textures.putTexture(internalPath);
    }

    @Override
    public Emitter2D createEmitter2D(Emitter2DConfig config) {
        if (config == null || config.texture() == null || config.texture().isEmpty()) {
            throw new EngineException("Emitter2D requires a texture path");
        }
        if (live.size() >= maxEmitters) {
            throw new EngineException("Emitter cap exceeded: " + maxEmitters);
        }
        try {
            textures.resolve(config.texture());
        } catch (EngineException e) {
            throw new EngineException("Missing or unloadable particle texture: " + config.texture(), e);
        }
        commands.add(Command.createEmitter2D(config.texture(), config.pass()));
        FakeEmitter2D emitter = new FakeEmitter2D(config);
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
            textures.resolve(config.texture());
        } catch (EngineException e) {
            throw new EngineException("Missing or unloadable particle texture: " + config.texture(), e);
        }
        commands.add(Command.createEmitter3D(config.texture(), config.pass()));
        FakeEmitter3D emitter = new FakeEmitter3D(config);
        live.add(emitter);
        return emitter;
    }

    @Override
    public void setActiveCamera(Camera camera) {
        this.activeCamera = camera;
    }

    /** Package/test helper: last camera passed to {@link #setActiveCamera}. */
    public Camera activeCamera() {
        return activeCamera;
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
        for (int i = 0; i < live.size(); i++) {
            LiveEmitter emitter = live.get(i);
            if (emitter.isEmitting()) {
                commands.add(Command.update(emitter.texturePath(), delta, scheduleSeq.next()));
            }
        }
    }

    @Override
    public void drawWorld() {
        recordDraw(ParticlePass.WORLD, Command.Kind.DRAW_WORLD);
    }

    @Override
    public void drawOverlay() {
        recordDraw(ParticlePass.OVERLAY, Command.Kind.DRAW_OVERLAY);
    }

    /** Bag wiring so WORLD 2D draw records the resolved camera projection. */
    public void bindCameraServices(EngineServices cameraServices) {
        this.cameraServices = cameraServices;
    }

    private void recordDraw(ParticlePass pass, Command.Kind kind) {
        int orthoX = 0;
        int orthoY = 0;
        int orthoW;
        int orthoH;
        if (pass == ParticlePass.WORLD) {
            int logicalW = worldOrthoWidth.getAsInt();
            int logicalH = worldOrthoHeight.getAsInt();
            Camera2DProjection projection =
                    cameraServices == null
                            ? Camera2DProjection.of(null, logicalW, logicalH)
                            : Camera2DProjection.of(
                                    cameraServices.worldCamera2D(), logicalW, logicalH);
            orthoX = Math.round(projection.x);
            orthoY = Math.round(projection.y);
            orthoW = Math.round(projection.width);
            orthoH = Math.round(projection.height);
        } else {
            orthoW = overlayOrthoWidth.getAsInt();
            orthoH = overlayOrthoHeight.getAsInt();
        }
        for (int i = 0; i < live.size(); i++) {
            LiveEmitter emitter = live.get(i);
            if (emitter.isEmitting() && emitter.pass() == pass) {
                if (emitter.is3D()) {
                    // Thin 3D still participates in the pass window; DRAW_3D is the 3D oracle.
                    commands.add(
                            Command.draw(
                                    Command.Kind.DRAW_3D,
                                    emitter.texturePath(),
                                    pass,
                                    orthoX,
                                    orthoY,
                                    orthoW,
                                    orthoH));
                } else {
                    commands.add(
                            Command.draw(
                                    kind,
                                    emitter.texturePath(),
                                    pass,
                                    orthoX,
                                    orthoY,
                                    orthoW,
                                    orthoH));
                }
            }
        }
    }

    public List<Command> commands() {
        return Collections.unmodifiableList(commands);
    }

    public void clear() {
        commands.clear();
    }

    /**
     * Reserves up to {@code requested} from the global worst-case live-particle budget. Returns the
     * amount reserved (0 when the budget is exhausted). Emit stays best-effort.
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
        boolean isEmitting();

        String texturePath();

        ParticlePass pass();

        boolean is3D();
    }

    private final class FakeEmitter2D implements Emitter2D, LiveEmitter {
        private final String texturePath;
        private final ParticlePass pass;
        private final int maxParticles;
        private int reservedParticles;
        private boolean emitting;
        private boolean disposed;

        FakeEmitter2D(Emitter2DConfig config) {
            this.texturePath = config.texture();
            this.pass = config.pass();
            this.maxParticles = config.maxParticles();
        }

        @Override
        public void setPosition(float x, float y) {
            if (disposed) {
                return;
            }
            commands.add(Command.setPosition(texturePath, x, y));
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
            commands.add(Command.emit(texturePath, pass));
        }

        @Override
        public void stop() {
            if (disposed || !emitting) {
                return;
            }
            emitting = false;
            releaseParticles(reservedParticles);
            reservedParticles = 0;
            commands.add(Command.die(texturePath));
        }

        @Override
        public void dispose() {
            if (disposed) {
                return;
            }
            disposed = true;
            if (emitting) {
                emitting = false;
                commands.add(Command.die(texturePath));
            }
            releaseParticles(reservedParticles);
            reservedParticles = 0;
            live.remove(this);
            commands.add(Command.dispose(texturePath));
        }

        @Override
        public boolean isEmitting() {
            return emitting && !disposed;
        }

        @Override
        public String texturePath() {
            return texturePath;
        }

        @Override
        public ParticlePass pass() {
            return pass;
        }

        @Override
        public boolean is3D() {
            return false;
        }
    }

    private final class FakeEmitter3D implements Emitter3D, LiveEmitter {
        private final String texturePath;
        private final ParticlePass pass;
        private final int maxParticles;
        private int reservedParticles;
        private boolean emitting;
        private boolean disposed;

        FakeEmitter3D(Emitter3DConfig config) {
            this.texturePath = config.texture();
            this.pass = config.pass();
            this.maxParticles = config.maxParticles();
        }

        @Override
        public void setPosition(float x, float y, float z) {
            if (disposed) {
                return;
            }
            commands.add(Command.setPosition(texturePath, x, y, z));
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
            commands.add(Command.emit(texturePath, pass));
        }

        @Override
        public void stop() {
            if (disposed || !emitting) {
                return;
            }
            emitting = false;
            releaseParticles(reservedParticles);
            reservedParticles = 0;
            commands.add(Command.die(texturePath));
        }

        @Override
        public void dispose() {
            if (disposed) {
                return;
            }
            disposed = true;
            if (emitting) {
                emitting = false;
                commands.add(Command.die(texturePath));
            }
            releaseParticles(reservedParticles);
            reservedParticles = 0;
            live.remove(this);
            commands.add(Command.dispose(texturePath));
        }

        @Override
        public boolean isEmitting() {
            return emitting && !disposed;
        }

        @Override
        public String texturePath() {
            return texturePath;
        }

        @Override
        public ParticlePass pass() {
            return pass;
        }

        @Override
        public boolean is3D() {
            return true;
        }
    }

    /** One recorded Particles / Emitter call. */
    public static final class Command {
        public enum Kind {
            CREATE_EMITTER_2D,
            CREATE_EMITTER_3D,
            EMIT,
            UPDATE,
            DIE,
            DISPOSE,
            /** World-pass draw for world-tagged 2D emitters. */
            DRAW_WORLD,
            /** Overlay-pass draw for overlay-tagged 2D emitters. */
            DRAW_OVERLAY,
            /** Thin 3D billboard draw (pass field is WORLD or OVERLAY). */
            DRAW_3D,
            /** Emitter pose from {@code setPosition}; 2D uses z=0. */
            SET_POSITION
        }

        public final Kind kind;
        public final String path;
        public final ParticlePass pass;
        public final float delta;
        /** Ortho origin X for DRAW_* commands; {@code 0} for non-draw kinds. */
        public final int orthoX;
        /** Ortho origin Y for DRAW_* commands; {@code 0} for non-draw kinds. */
        public final int orthoY;
        /** Ortho width for DRAW_* commands; {@code 0} for non-draw kinds. */
        public final int orthoWidth;
        /** Ortho height for DRAW_* commands; {@code 0} for non-draw kinds. */
        public final int orthoHeight;
        /** Cross-facade schedule order; meaningful for {@link Kind#UPDATE}. */
        public final int scheduleIndex;
        /** X for {@link Kind#SET_POSITION}; {@code 0} otherwise. */
        public final float x;
        /** Y for {@link Kind#SET_POSITION}; {@code 0} otherwise. */
        public final float y;
        /** Z for {@link Kind#SET_POSITION} (3D); {@code 0} for 2D / other kinds. */
        public final float z;

        private Command(
                Kind kind,
                String path,
                ParticlePass pass,
                float delta,
                int orthoWidth,
                int orthoHeight,
                int scheduleIndex) {
            this(kind, path, pass, delta, 0, 0, orthoWidth, orthoHeight, scheduleIndex, 0f, 0f, 0f);
        }

        private Command(
                Kind kind,
                String path,
                ParticlePass pass,
                float delta,
                int orthoWidth,
                int orthoHeight,
                int scheduleIndex,
                float x,
                float y,
                float z) {
            this(
                    kind,
                    path,
                    pass,
                    delta,
                    0,
                    0,
                    orthoWidth,
                    orthoHeight,
                    scheduleIndex,
                    x,
                    y,
                    z);
        }

        private Command(
                Kind kind,
                String path,
                ParticlePass pass,
                float delta,
                int orthoX,
                int orthoY,
                int orthoWidth,
                int orthoHeight,
                int scheduleIndex,
                float x,
                float y,
                float z) {
            this.kind = kind;
            this.path = path;
            this.pass = pass;
            this.delta = delta;
            this.orthoX = orthoX;
            this.orthoY = orthoY;
            this.orthoWidth = orthoWidth;
            this.orthoHeight = orthoHeight;
            this.scheduleIndex = scheduleIndex;
            this.x = x;
            this.y = y;
            this.z = z;
        }

        static Command createEmitter2D(String path, ParticlePass pass) {
            return new Command(Kind.CREATE_EMITTER_2D, path, pass, 0f, 0, 0, -1);
        }

        static Command createEmitter3D(String path, ParticlePass pass) {
            return new Command(Kind.CREATE_EMITTER_3D, path, pass, 0f, 0, 0, -1);
        }

        static Command emit(String path, ParticlePass pass) {
            return new Command(Kind.EMIT, path, pass, 0f, 0, 0, -1);
        }

        static Command update(String path, float delta, int scheduleIndex) {
            return new Command(Kind.UPDATE, path, null, delta, 0, 0, scheduleIndex);
        }

        static Command die(String path) {
            return new Command(Kind.DIE, path, null, 0f, 0, 0, -1);
        }

        static Command dispose(String path) {
            return new Command(Kind.DISPOSE, path, null, 0f, 0, 0, -1);
        }

        static Command draw(Kind kind, String path, ParticlePass pass) {
            return new Command(kind, path, pass, 0f, 0, 0, -1);
        }

        static Command draw(
                Kind kind, String path, ParticlePass pass, int orthoWidth, int orthoHeight) {
            return draw(kind, path, pass, 0, 0, orthoWidth, orthoHeight);
        }

        static Command draw(
                Kind kind,
                String path,
                ParticlePass pass,
                int orthoX,
                int orthoY,
                int orthoWidth,
                int orthoHeight) {
            return new Command(
                    kind, path, pass, 0f, orthoX, orthoY, orthoWidth, orthoHeight, -1, 0f, 0f, 0f);
        }

        static Command setPosition(String path, float x, float y) {
            return new Command(Kind.SET_POSITION, path, null, 0f, 0, 0, -1, x, y, 0f);
        }

        static Command setPosition(String path, float x, float y, float z) {
            return new Command(Kind.SET_POSITION, path, null, 0f, 0, 0, -1, x, y, z);
        }
    }
}
