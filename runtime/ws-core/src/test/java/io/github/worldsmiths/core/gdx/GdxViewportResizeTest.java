package io.github.worldsmiths.core.gdx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.worldsmiths.core.EngineServices;
import io.github.worldsmiths.core.FakeEngineServices;
import io.github.worldsmiths.core.WorldsmithsGame;
import io.github.worldsmiths.core.d3.Camera;
import io.github.worldsmiths.core.d3.PerspectiveCamera;
import io.github.worldsmiths.core.d3.Ray;
import io.github.worldsmiths.core.pipeline.FakePipeline;
import io.github.worldsmiths.core.viewport.FakeViewport;
import io.github.worldsmiths.core.viewport.ScaleMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class GdxViewportResizeTest {

    @Test
    void positiveResizeFansOutViewportGraphicsPipelineAndGame() {
        FakeEngineServices services = new FakeEngineServices();
        RecordingGame game = new RecordingGame();
        FakePipeline pipeline = services.pipeline();
        FakeViewport viewport = services.viewport();
        pipeline.clear();
        viewport.clear();

        GdxViewportResize.resize(services, game, 1280, 720);

        assertEquals(1280, services.graphics().getWidth());
        assertEquals(720, services.graphics().getHeight());
        assertEquals(1, viewport.commands().size());
        assertEquals(FakeViewport.Command.Kind.WINDOW_RESIZE, viewport.commands().get(0).kind);
        assertEquals(1280, viewport.commands().get(0).width);
        assertEquals(720, viewport.commands().get(0).height);
        assertEquals(1280, viewport.renderWidth());
        assertEquals(720, viewport.renderHeight());
        List<FakePipeline.Command> commands = pipeline.commands();
        assertEquals(1, commands.size());
        assertEquals(FakePipeline.Command.Kind.RESIZE_RECREATE, commands.get(0).kind);
        assertEquals(1280, commands.get(0).width);
        assertEquals(720, commands.get(0).height);
        assertEquals(Arrays.asList("resize:1280x720"), game.calls);
    }

    @Test
    void positiveResizePassesRenderDimsToPipelineUnderFixedRenderResolution() {
        FakeEngineServices services = new FakeEngineServices();
        RecordingGame game = new RecordingGame();
        FakePipeline pipeline = services.pipeline();
        services.viewport().setScaleMode(ScaleMode.FIT);
        services.viewport().setRenderResolution(960, 540);
        pipeline.clear();
        services.viewport().clear();

        GdxViewportResize.resize(services, game, 1280, 720);

        assertEquals(1280, services.graphics().getWidth());
        assertEquals(720, services.graphics().getHeight());
        assertEquals(960, services.viewport().renderWidth());
        assertEquals(540, services.viewport().renderHeight());
        assertEquals(FakePipeline.Command.Kind.RESIZE_RECREATE, pipeline.commands().get(0).kind);
        assertEquals(960, pipeline.commands().get(0).width);
        assertEquals(540, pipeline.commands().get(0).height);
        assertEquals(Arrays.asList("resize:1280x720"), game.calls);
    }

    @Test
    void positiveResizePassesLogicalContentDimsToPipelineUnderFitWithoutFixedRender() {
        FakeEngineServices services = new FakeEngineServices();
        RecordingGame game = new RecordingGame();
        FakePipeline pipeline = services.pipeline();
        services.viewport().setScaleMode(ScaleMode.FIT);
        services.viewport().setLogicalResolution(800, 600);
        pipeline.clear();
        services.viewport().clear();

        GdxViewportResize.resize(services, game, 1280, 720);

        assertEquals(1280, services.graphics().getWidth());
        assertEquals(720, services.graphics().getHeight());
        assertEquals(800, services.viewport().logicalWidth());
        assertEquals(600, services.viewport().logicalHeight());
        assertEquals(800, services.viewport().renderWidth());
        assertEquals(600, services.viewport().renderHeight());
        assertEquals(FakePipeline.Command.Kind.RESIZE_RECREATE, pipeline.commands().get(0).kind);
        assertEquals(800, pipeline.commands().get(0).width);
        assertEquals(600, pipeline.commands().get(0).height);
        assertEquals(Arrays.asList("resize:1280x720"), game.calls);
    }

    @Test
    void resizeWritesLogicalSizeIntoEngineOwnedCameraOnly() {
        FakeEngineServices services = new FakeEngineServices();
        RecordingGame game = new RecordingGame();
        services.viewport().setScaleMode(ScaleMode.FIT);
        services.viewport().setLogicalResolution(800, 600);
        PerspectiveCamera author =
                services.d3().createPerspectiveCamera(67f, 800f, 600f);
        author.setViewportSize(12f, 12f);
        author.update();
        Camera engineOwned = services.worldCamera();
        engineOwned.setViewportSize(12f, 12f);
        engineOwned.update();

        GdxViewportResize.resize(services, game, 1280, 720);

        assertEquals(800, services.viewport().logicalWidth());
        assertEquals(600, services.viewport().logicalHeight());
        Ray engineCentre = engineOwned.getPickRay(400f, 300f);
        assertEquals(0f, engineCentre.origin.x, 1e-3f);
        assertEquals(0f, engineCentre.origin.y, 1e-3f);
        Ray engineRight = engineOwned.getPickRay(800f, 300f);
        assertEquals(400f, engineRight.origin.x, 0.05f);

        Ray authorRight = author.getPickRay(12f, 6f);
        assertEquals(6f, authorRight.origin.x, 0.05f);
        Ray authorCentre = author.getPickRay(6f, 6f);
        assertEquals(0f, authorCentre.origin.x, 1e-3f);
    }

    @Test
    void nonPositiveResizeIsIgnored() {
        FakeEngineServices services = new FakeEngineServices();
        RecordingGame game = new RecordingGame();
        FakePipeline pipeline = services.pipeline();
        FakeViewport viewport = services.viewport();
        GdxViewportResize.resize(services, game, 1280, 720);
        pipeline.clear();
        viewport.clear();
        game.calls.clear();

        GdxViewportResize.resize(services, game, 0, 720);
        GdxViewportResize.resize(services, game, 1280, 0);
        GdxViewportResize.resize(services, game, -1, -1);

        assertEquals(1280, services.graphics().getWidth());
        assertEquals(720, services.graphics().getHeight());
        assertTrue(viewport.commands().isEmpty());
        assertTrue(pipeline.commands().isEmpty());
        assertTrue(game.calls.isEmpty());
    }

    private static final class RecordingGame implements WorldsmithsGame {
        final List<String> calls = new ArrayList<String>();

        @Override
        public void create(EngineServices services) {}

        @Override
        public void update(float delta) {}

        @Override
        public void render() {}

        @Override
        public void resize(int width, int height) {
            calls.add("resize:" + width + "x" + height);
        }
    }
}
