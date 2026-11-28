package io.github.worldsmiths.core.gdx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.Scene;
import io.github.worldsmiths.core.WorldsmithsGame;
import io.github.worldsmiths.core.pipeline.FakePipeline;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

/**
 * Headless coverage for the shared backend bind of retained-scene draw into {@code
 * Pipeline.runFrame(..., worldPassExtra)}.
 */
class GdxPipelineFramesTest {

    @Test
    void runFrameBindsCurrentSceneIntoWorldPassBeforeOverlay() {
        FakeEngineServices services = new FakeEngineServices();
        FakePipeline pipeline = services.pipeline();
        Scene scene = new Scene("retained");
        services.scenes().switchTo(scene);

        final List<String> timeline = new ArrayList<String>();
        final AtomicReference<Scene> drawn = new AtomicReference<Scene>();

        GdxPipelineFrames.runFrame(
                pipeline,
                new WorldsmithsGame() {
                    @Override
                    public void create(EngineServices services) {}

                    @Override
                    public void update(float delta) {
                        timeline.add("update");
                    }

                    @Override
                    public void render() {
                        timeline.add("render");
                    }

                    @Override
                    public void renderOverlay() {
                        timeline.add("renderOverlay");
                    }
                },
                0.016f,
                services,
                new GdxPipelineFrames.RetainedScenePass() {
                    @Override
                    public void draw(Scene current) {
                        timeline.add("retained");
                        drawn.set(current);
                    }
                });

        assertEquals(Arrays.asList("update", "render", "retained", "renderOverlay"), timeline);
        assertSame(scene, drawn.get());
        assertEquals(FakePipeline.Command.Kind.PASS_WORLD, pipeline.commands().get(0).kind);
        assertEquals(FakePipeline.Command.Kind.PASS_OVERLAY, pipeline.commands().get(1).kind);
    }

    @Test
    void runFrameWithNullRetainedPassSkipsWorldExtra() {
        FakeEngineServices services = new FakeEngineServices();
        FakePipeline pipeline = services.pipeline();
        final List<String> timeline = new ArrayList<String>();

        GdxPipelineFrames.runFrame(
                pipeline,
                new WorldsmithsGame() {
                    @Override
                    public void create(EngineServices services) {}

                    @Override
                    public void update(float delta) {
                        timeline.add("update");
                    }

                    @Override
                    public void render() {
                        timeline.add("render");
                    }

                    @Override
                    public void renderOverlay() {
                        timeline.add("overlay");
                    }
                },
                0.016f,
                services,
                null);

        assertEquals(Arrays.asList("update", "render", "overlay"), timeline);
    }
}
