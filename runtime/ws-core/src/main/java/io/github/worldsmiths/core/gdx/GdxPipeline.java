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
import io.github.worldsmiths.core.particles.Particles;
import io.github.worldsmiths.core.pipeline.Pipeline;
import io.github.worldsmiths.core.pipeline.PipelineFrameSchedule;
import io.github.worldsmiths.core.pipeline.PipelineHook;
import io.github.worldsmiths.core.pipeline.PipelineStage;
import java.util.ArrayList;
import java.util.List;

/**
 * GDX-backed {@link Pipeline}: opaque {@link FrameBuffer} world capture, GLES2-safe stock tint
 * {@link ShaderProgram}, ping-pong-capable internals. Authors configure tint via the facade only —
 * no RT handles escape this package.
 */
final class GdxPipeline implements Pipeline {
    private final Gpu gpu;
    private final Particles particles;
    private final List<PipelineHook> afterPostHooks = new ArrayList<PipelineHook>();
    private boolean stockTintEnabled;
    private float tintR;
    private float tintG;
    private float tintB;
    private float tintA;
    private int targetWidth;
    private int targetHeight;

    GdxPipeline() {
        this(new LibGdxGpu(), null);
    }

    GdxPipeline(Particles particles) {
        this(new LibGdxGpu(), particles);
    }

    /** Package-visible for headless tests that inject a recording / force-fail {@link Gpu}. */
    GdxPipeline(Gpu gpu) {
        this(gpu, null);
    }

    GdxPipeline(Gpu gpu, Particles particles) {
        if (gpu == null) {
            throw new IllegalArgumentException("gpu must be non-null");
        }
        this.gpu = gpu;
        this.particles = particles;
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

    @Override
    public void runFrame(WorldsmithsGame game, float delta, Runnable worldPassExtra) {
        final boolean tint = stockTintEnabled;
        if (tint) {
            ensureTargetsFromBackbufferIfNeeded();
        }
        final Particles drawTarget = particles;
        PipelineFrameSchedule.run(
                game,
                delta,
                worldPassExtra,
                tint,
                drawTarget == null
                        ? null
                        : new Runnable() {
                            @Override
                            public void run() {
                                drawTarget.tickAll(delta);
                            }
                        },
                tint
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
                tint
                        ? new Runnable() {
                            @Override
                            public void run() {
                                gpu.endWorldCapture();
                                gpu.blitTinted(tintR, tintG, tintB, tintA);
                            }
                        }
                        : null,
                null,
                drawTarget == null
                        ? null
                        : new Runnable() {
                            @Override
                            public void run() {
                                drawTarget.drawOverlay();
                            }
                        },
                afterPostHooks);
    }

    /**
     * Stores the policy <em>render</em> target size (from the shared resize helper / viewport), then
     * ensures opaque FBO size when stock tint is enabled.
     */
    @Override
    public void onResize(int width, int height) {
        targetWidth = width;
        targetHeight = height;
        if (stockTintEnabled && width > 0 && height > 0) {
            gpu.ensureSize(width, height);
        }
    }

    /** Package-visible for Fake-style assertions and bag dispose. */
    boolean stockTintEnabled() {
        return stockTintEnabled;
    }

    void dispose() {
        gpu.dispose();
    }

    private void ensureTargetsFromBackbufferIfNeeded() {
        int width = targetWidth;
        int height = targetHeight;
        if (width <= 0 || height <= 0) {
            if (Gdx.graphics != null) {
                width = Gdx.graphics.getBackBufferWidth();
                height = Gdx.graphics.getBackBufferHeight();
            }
        }
        if (width > 0 && height > 0) {
            targetWidth = width;
            targetHeight = height;
            gpu.ensureSize(width, height);
        }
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

        void blitTinted(float r, float g, float b, float a);

        void dispose();
    }

    /**
     * Sequential {@link FrameBuffer} pair (ping-pong-capable) + GLES2-safe tint shader + fullscreen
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
            if (batch == null) {
                batch = new SpriteBatch();
            }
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
        public void blitTinted(float r, float g, float b, float a) {
            if (worldTarget == null || tintShader == null || batch == null) {
                throw new EngineException("Stock tint not configured");
            }
            Texture color = worldTarget.getColorBufferTexture();
            // FrameBuffer textures are upside-down relative to SpriteBatch; flip Y on draw.
            // pingTarget stays allocated so internals remain ping-pong-capable for chained effects.
            if (pingTarget == null) {
                throw new EngineException("Stock tint ping target missing");
            }
            batch.setProjectionMatrix(new Matrix4().setToOrtho2D(0f, 0f, width, height));
            batch.setShader(tintShader);
            batch.begin();
            tintShader.setUniformf("u_tint", r, g, b, a);
            batch.draw(
                    color,
                    0f,
                    0f,
                    width,
                    height,
                    0,
                    0,
                    color.getWidth(),
                    color.getHeight(),
                    false,
                    true);
            batch.end();
            batch.setShader(null);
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
