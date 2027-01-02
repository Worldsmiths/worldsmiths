package io.github.worldsmiths.core.gdx;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.math.Matrix4;
import io.github.worldsmiths.core.EngineException;
import io.github.worldsmiths.core.WorldsmithsGame;
import io.github.worldsmiths.core.animation.Animation;
import io.github.worldsmiths.core.particles.Particles;
import io.github.worldsmiths.core.physics.Physics;
import io.github.worldsmiths.core.pipeline.Pipeline;
import io.github.worldsmiths.core.pipeline.PipelineAfterUpdate;
import io.github.worldsmiths.core.pipeline.PipelineFrameSchedule;
import io.github.worldsmiths.core.pipeline.PipelineHook;
import io.github.worldsmiths.core.pipeline.PipelineStage;
import io.github.worldsmiths.core.viewport.PresentRect;
import io.github.worldsmiths.core.viewport.Viewport;
import java.util.ArrayList;
import java.util.List;

/**
 * GDX-backed {@link Pipeline}: opaque {@link FrameBuffer} world capture, GLES2-safe stock tint
 * {@link ShaderProgram}, ping-pong-capable internals. Authors configure tint via the facade only —
 * no RT handles escape this package. When a {@link Viewport} policy requires non-1:1 present or a
 * fixed render resolution, world capture + dest-rect present run even with stock tint off. After
 * {@code update}, steps {@link Physics} then ticks {@link Animation}, optional after-animation
 * hook, then {@link Particles}. Optional before-physics hook syncs scene bodies before the step.
 * Optional after-physics hook writes DYNAMIC poses back onto local transforms.
 */
final class GdxPipeline implements Pipeline {
    private final Gpu gpu;
    private final Physics physics;
    private final Animation animation;
    private final Particles particles;
    private final Runnable beforePhysics;
    private final Runnable afterPhysics;
    private final Runnable afterAnimation;
    private final Viewport viewport;
    private final HdpiScale hdpiScale;
    private final List<PipelineHook> afterPostHooks = new ArrayList<PipelineHook>();
    private boolean stockTintEnabled;
    private float tintR;
    private float tintG;
    private float tintB;
    private float tintA;
    private int targetWidth;
    private int targetHeight;
    private Runnable immediate2dFlush;

    GdxPipeline() {
        this(new LibGdxGpu(), null, null, null, null, null, LibGdxHdpiScale.INSTANCE);
    }

    GdxPipeline(Particles particles) {
        this(new LibGdxGpu(), null, null, particles, null, null, LibGdxHdpiScale.INSTANCE);
    }

    GdxPipeline(Particles particles, Viewport viewport) {
        this(new LibGdxGpu(), null, null, particles, null, viewport, LibGdxHdpiScale.INSTANCE);
    }

    GdxPipeline(Physics physics, Particles particles, Viewport viewport) {
        this(new LibGdxGpu(), physics, null, particles, null, viewport, LibGdxHdpiScale.INSTANCE);
    }

    GdxPipeline(Physics physics, Animation animation, Particles particles, Viewport viewport) {
        this(new LibGdxGpu(), physics, animation, particles, null, viewport, LibGdxHdpiScale.INSTANCE);
    }

    GdxPipeline(
            Physics physics,
            Animation animation,
            Particles particles,
            Viewport viewport,
            Runnable afterAnimation) {
        this(
                new LibGdxGpu(),
                physics,
                animation,
                particles,
                null,
                afterAnimation,
                viewport,
                LibGdxHdpiScale.INSTANCE);
    }

    GdxPipeline(
            Physics physics,
            Animation animation,
            Particles particles,
            Viewport viewport,
            Runnable beforePhysics,
            Runnable afterAnimation) {
        this(
                physics,
                animation,
                particles,
                viewport,
                beforePhysics,
                null,
                afterAnimation);
    }

    GdxPipeline(
            Physics physics,
            Animation animation,
            Particles particles,
            Viewport viewport,
            Runnable beforePhysics,
            Runnable afterPhysics,
            Runnable afterAnimation) {
        this(
                new LibGdxGpu(),
                physics,
                animation,
                particles,
                beforePhysics,
                afterPhysics,
                afterAnimation,
                viewport,
                LibGdxHdpiScale.INSTANCE);
    }

    /** Package-visible for headless tests that inject a recording / force-fail {@link Gpu}. */
    GdxPipeline(Gpu gpu) {
        this(gpu, null, null, null, null, null, IdentityHdpiScale.INSTANCE);
    }

    GdxPipeline(Gpu gpu, Particles particles) {
        this(gpu, null, null, particles, null, null, IdentityHdpiScale.INSTANCE);
    }

    GdxPipeline(Gpu gpu, Particles particles, Viewport viewport) {
        this(gpu, null, null, particles, null, viewport, IdentityHdpiScale.INSTANCE);
    }

    /** Package-visible for HDPI conversion unit tests. */
    GdxPipeline(Gpu gpu, Particles particles, Viewport viewport, HdpiScale hdpiScale) {
        this(gpu, null, null, particles, null, viewport, hdpiScale);
    }

    /** Package-visible for headless schedule tests with Fake physics/animation/particles. */
    GdxPipeline(
            Gpu gpu,
            Physics physics,
            Animation animation,
            Particles particles,
            Viewport viewport,
            HdpiScale hdpiScale) {
        this(gpu, physics, animation, particles, null, null, null, viewport, hdpiScale);
    }

    GdxPipeline(
            Gpu gpu,
            Physics physics,
            Animation animation,
            Particles particles,
            Runnable afterAnimation,
            Viewport viewport,
            HdpiScale hdpiScale) {
        this(gpu, physics, animation, particles, null, null, afterAnimation, viewport, hdpiScale);
    }

    GdxPipeline(
            Gpu gpu,
            Physics physics,
            Animation animation,
            Particles particles,
            Runnable beforePhysics,
            Runnable afterAnimation,
            Viewport viewport,
            HdpiScale hdpiScale) {
        this(
                gpu,
                physics,
                animation,
                particles,
                beforePhysics,
                null,
                afterAnimation,
                viewport,
                hdpiScale);
    }

    GdxPipeline(
            Gpu gpu,
            Physics physics,
            Animation animation,
            Particles particles,
            Runnable beforePhysics,
            Runnable afterPhysics,
            Runnable afterAnimation,
            Viewport viewport,
            HdpiScale hdpiScale) {
        if (gpu == null) {
            throw new IllegalArgumentException("gpu must be non-null");
        }
        if (hdpiScale == null) {
            throw new IllegalArgumentException("hdpiScale must be non-null");
        }
        this.gpu = gpu;
        this.physics = physics;
        this.animation = animation;
        this.particles = particles;
        this.beforePhysics = beforePhysics;
        this.afterPhysics = afterPhysics;
        this.afterAnimation = afterAnimation;
        this.viewport = viewport;
        this.hdpiScale = hdpiScale;
    }

    @Override
    public void setStockTint(float r, float g, float b, float a) {
        try {
            gpu.configureTint();
        } catch (RuntimeException e) {
            if (e instanceof EngineException) {
                throw e;
            }
            throw new EngineException("Stock tint configure failed", e);
        }
        stockTintEnabled = true;
        tintR = r;
        tintG = g;
        tintB = b;
        tintA = a;
    }

    @Override
    public void addHook(PipelineStage stage, PipelineHook hook) {
        if (hook == null) {
            throw new IllegalArgumentException("hook must be non-null");
        }
        if (stage == PipelineStage.AFTER_POST) {
            afterPostHooks.add(hook);
        }
    }

    /** Package-visible: host/bag flush of leftover Draw2D / Font SpriteBatches at pass end. */
    void setImmediate2dFlush(Runnable flush) {
        this.immediate2dFlush = flush;
    }

    @Override
    public void runFrame(WorldsmithsGame game, float delta, Runnable worldPassExtra) {
        final boolean rt = needsRtPath();
        final boolean tint = stockTintEnabled;
        if (rt) {
            ensureTargetsIfNeeded();
        }
        final Particles drawTarget = particles;
        final PresentRect dest = presentDest();
        final float presentR = tint ? tintR : 0f;
        final float presentG = tint ? tintG : 0f;
        final float presentB = tint ? tintB : 0f;
        final float presentA = tint ? tintA : 0f;
        final Runnable extra = worldPassExtra;
        PipelineFrameSchedule.run(
                game,
                delta,
                new Runnable() {
                    @Override
                    public void run() {
                        flushImmediate2d();
                        if (extra != null) {
                            extra.run();
                        }
                    }
                },
                rt,
                PipelineAfterUpdate.runnable(
                        physics,
                        animation,
                        particles,
                        delta,
                        beforePhysics,
                        afterPhysics,
                        afterAnimation),
                rt
                        ? new Runnable() {
                            @Override
                            public void run() {
                                gpu.beginWorldCapture();
                            }
                        }
                        : null,
                drawTarget == null
                        ? null
                        : new Runnable() {
                            @Override
                            public void run() {
                                drawTarget.drawWorld();
                            }
                        },
                rt
                        ? new Runnable() {
                            @Override
                            public void run() {
                                gpu.endWorldCapture();
                                gpu.present(
                                        dest.x,
                                        dest.y,
                                        dest.width,
                                        dest.height,
                                        presentR,
                                        presentG,
                                        presentB,
                                        presentA);
                            }
                        }
                        : null,
                null,
                new Runnable() {
                    @Override
                    public void run() {
                        flushImmediate2d();
                        if (drawTarget != null) {
                            drawTarget.drawOverlay();
                        }
                    }
                },
                afterPostHooks);
    }

    private void flushImmediate2d() {
        if (immediate2dFlush != null) {
            immediate2dFlush.run();
        }
    }

    /**
     * Stores the policy <em>render</em> target size (from the shared resize helper / viewport), then
     * ensures opaque FBO size when the RT present path is active. Display-matched logical dims are
     * converted to back-buffer pixels; fixed render resolution is used as-is.
     */
    @Override
    public void onResize(int width, int height) {
        targetWidth = width;
        targetHeight = height;
        if (needsRtPath() && width > 0 && height > 0) {
            gpu.ensureSize(fboWidth(width), fboHeight(height));
        }
    }

    /** Package-visible for Fake-style assertions and bag dispose. */
    boolean stockTintEnabled() {
        return stockTintEnabled;
    }

    void dispose() {
        gpu.dispose();
    }

    private boolean needsRtPath() {
        if (stockTintEnabled) {
            return true;
        }
        if (viewport == null) {
            return false;
        }
        if (viewport.scaleMode() != null) {
            return true;
        }
        return viewport.hasFixedRenderResolution();
    }

    private PresentRect presentDest() {
        if (viewport != null) {
            PresentRect rect = viewport.presentRect();
            if (rect != null && rect.width > 0 && rect.height > 0) {
                return rect;
            }
        }
        int w = targetWidth > 0 ? targetWidth : 0;
        int h = targetHeight > 0 ? targetHeight : 0;
        return new PresentRect(0, 0, w, h);
    }

    private void ensureTargetsIfNeeded() {
        int width = targetWidth;
        int height = targetHeight;
        boolean alreadyBackBuffer = false;
        if (width <= 0 || height <= 0) {
            if (Gdx.graphics != null) {
                width = Gdx.graphics.getBackBufferWidth();
                height = Gdx.graphics.getBackBufferHeight();
                alreadyBackBuffer = true;
            }
        }
        if (width > 0 && height > 0) {
            targetWidth = width;
            targetHeight = height;
            if (alreadyBackBuffer) {
                gpu.ensureSize(width, height);
            } else {
                gpu.ensureSize(fboWidth(width), fboHeight(height));
            }
        }
    }

    private int fboWidth(int policyRenderWidth) {
        if (viewport != null && viewport.hasFixedRenderResolution()) {
            return policyRenderWidth;
        }
        return hdpiScale.toBackBufferX(policyRenderWidth);
    }

    private int fboHeight(int policyRenderHeight) {
        if (viewport != null && viewport.hasFixedRenderResolution()) {
            return policyRenderHeight;
        }
        return hdpiScale.toBackBufferY(policyRenderHeight);
    }

    /**
     * Narrow GPU seam: FBO bind/blit + tint shader. Production uses {@link LibGdxGpu}; tests inject
     * recordings without GL.
     */
    interface Gpu {
        void configureTint();

        void ensureSize(int width, int height);

        void beginWorldCapture();

        void endWorldCapture();

        /**
         * Blits the world RT into {@code dest*} on the display (logical / policy present coordinates
         * for recordings; {@link LibGdxGpu} converts to back-buffer pixels). Tint mix uses {@code
         * a}; {@code a == 0} is an identity present.
         */
        void present(int destX, int destY, int destW, int destH, float r, float g, float b, float a);

        void dispose();
    }

    /** Converts logical window coordinates to back-buffer pixels for FBO sizing / GL blit. */
    interface HdpiScale {
        int toBackBufferX(int logicalX);

        int toBackBufferY(int logicalY);
    }

    static final class IdentityHdpiScale implements HdpiScale {
        static final IdentityHdpiScale INSTANCE = new IdentityHdpiScale();

        @Override
        public int toBackBufferX(int logicalX) {
            return logicalX;
        }

        @Override
        public int toBackBufferY(int logicalY) {
            return logicalY;
        }
    }

    static final class LibGdxHdpiScale implements HdpiScale {
        static final LibGdxHdpiScale INSTANCE = new LibGdxHdpiScale();

        @Override
        public int toBackBufferX(int logicalX) {
            if (Gdx.graphics == null) {
                return logicalX;
            }
            int logicalW = Gdx.graphics.getWidth();
            if (logicalW <= 0) {
                return logicalX;
            }
            return Math.round(logicalX * (Gdx.graphics.getBackBufferWidth() / (float) logicalW));
        }

        @Override
        public int toBackBufferY(int logicalY) {
            if (Gdx.graphics == null) {
                return logicalY;
            }
            int logicalH = Gdx.graphics.getHeight();
            if (logicalH <= 0) {
                return logicalY;
            }
            return Math.round(logicalY * (Gdx.graphics.getBackBufferHeight() / (float) logicalH));
        }
    }

    /**
     * Sequential {@link FrameBuffer} pair (ping-pong-capable) + GLES2-safe tint shader + dest-rect
     * {@link SpriteBatch} blit to the backbuffer.
     */
    private static final class LibGdxGpu implements Gpu {
        private static final String VERT =
                "attribute vec4 a_position;\n"
                        + "attribute vec2 a_texCoord0;\n"
                        + "uniform mat4 u_projTrans;\n"
                        + "varying vec2 v_texCoords;\n"
                        + "void main() {\n"
                        + "  v_texCoords = a_texCoord0;\n"
                        + "  gl_Position = u_projTrans * a_position;\n"
                        + "}\n";

        private static final String FRAG =
                "#ifdef GL_ES\n"
                        + "precision mediump float;\n"
                        + "#endif\n"
                        + "varying vec2 v_texCoords;\n"
                        + "uniform sampler2D u_texture;\n"
                        + "uniform vec4 u_tint;\n"
                        + "void main() {\n"
                        + "  vec4 color = texture2D(u_texture, v_texCoords);\n"
                        // RGBA grade: mix world RGB toward tint.rgb by tint.a (engine color-grade
                        // shape). Do not multiply — gold×blue multiply reads green and tanks alpha.
                        + "  gl_FragColor = vec4(mix(color.rgb, u_tint.rgb, u_tint.a), color.a);\n"
                        + "}\n";

        private ShaderProgram tintShader;
        private SpriteBatch batch;
        private FrameBuffer worldTarget;
        private FrameBuffer pingTarget;
        private int width;
        private int height;
        private boolean disposed;

        @Override
        public void configureTint() {
            ensureBatchAndTintShader();
        }

        @Override
        public void ensureSize(int width, int height) {
            if (width <= 0 || height <= 0) {
                return;
            }
            if (worldTarget != null && this.width == width && this.height == height) {
                return;
            }
            disposeTargets();
            this.width = width;
            this.height = height;
            // Color + depth; ping-pong pair ready for chained effects (tint uses world → backbuffer).
            worldTarget = new FrameBuffer(Pixmap.Format.RGBA8888, width, height, true);
            pingTarget = new FrameBuffer(Pixmap.Format.RGBA8888, width, height, false);
        }

        @Override
        public void beginWorldCapture() {
            if (worldTarget == null) {
                throw new EngineException("Stock tint targets missing; call onResize or setStockTint first");
            }
            worldTarget.begin();
            Gdx.gl.glClearColor(0f, 0f, 0f, 1f);
            Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);
        }

        @Override
        public void endWorldCapture() {
            if (worldTarget != null) {
                worldTarget.end();
            }
        }

        @Override
        public void present(int destX, int destY, int destW, int destH, float r, float g, float b, float a) {
            if (worldTarget == null) {
                throw new EngineException("World present targets missing");
            }
            ensureBatch();
            Texture color = worldTarget.getColorBufferTexture();
            // FrameBuffer textures are upside-down relative to SpriteBatch; flip Y on draw.
            // pingTarget stays allocated so internals remain ping-pong-capable for chained effects.
            if (pingTarget == null) {
                throw new EngineException("Stock tint ping target missing");
            }
            int displayW =
                    Gdx.graphics != null ? Gdx.graphics.getBackBufferWidth() : Math.max(destX + destW, width);
            int displayH =
                    Gdx.graphics != null ? Gdx.graphics.getBackBufferHeight() : Math.max(destY + destH, height);
            int px = LibGdxHdpiScale.INSTANCE.toBackBufferX(destX);
            int py = LibGdxHdpiScale.INSTANCE.toBackBufferY(destY);
            int pw = LibGdxHdpiScale.INSTANCE.toBackBufferX(destW);
            int ph = LibGdxHdpiScale.INSTANCE.toBackBufferY(destH);
            // SpriteBatch Y is bottom-up; PresentRect is top-left origin.
            float batchY = displayH - py - ph;
            batch.setProjectionMatrix(new Matrix4().setToOrtho2D(0f, 0f, displayW, displayH));
            boolean applyTint = a > 0f && tintShader != null;
            if (applyTint) {
                batch.setShader(tintShader);
            }
            batch.begin();
            if (applyTint) {
                tintShader.setUniformf("u_tint", r, g, b, a);
            }
            batch.draw(
                    color,
                    px,
                    batchY,
                    pw,
                    ph,
                    0,
                    0,
                    color.getWidth(),
                    color.getHeight(),
                    false,
                    true);
            batch.end();
            if (applyTint) {
                batch.setShader(null);
            }
        }

        @Override
        public void dispose() {
            if (disposed) {
                return;
            }
            disposed = true;
            disposeTargets();
            if (tintShader != null) {
                tintShader.dispose();
                tintShader = null;
            }
            if (batch != null) {
                batch.dispose();
                batch = null;
            }
        }

        private void ensureBatchAndTintShader() {
            ensureBatch();
            if (tintShader != null && tintShader.isCompiled()) {
                return;
            }
            ShaderProgram.pedantic = false;
            ShaderProgram shader = new ShaderProgram(VERT, FRAG);
            if (!shader.isCompiled()) {
                String log = shader.getLog();
                shader.dispose();
                throw new EngineException("Stock tint shader compile failed: " + log);
            }
            if (tintShader != null) {
                tintShader.dispose();
            }
            tintShader = shader;
        }

        private void ensureBatch() {
            if (batch == null) {
                batch = new SpriteBatch();
            }
        }

        private void disposeTargets() {
            if (worldTarget != null) {
                worldTarget.dispose();
                worldTarget = null;
            }
            if (pingTarget != null) {
                pingTarget.dispose();
                pingTarget = null;
            }
            width = 0;
            height = 0;
        }
    }
}
