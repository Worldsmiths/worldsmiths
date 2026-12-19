package io.github.worldsmiths.core.gdx;

import io.github.worldsmiths.core.d3.PerspectiveCamera;
import io.github.worldsmiths.core.d3.Ray;
import io.github.worldsmiths.core.viewport.Viewport;

/** GDX-backed {@link PerspectiveCamera}. Not part of the author-facing API. */
final class GdxPerspectiveCamera implements PerspectiveCamera {
    private final com.badlogic.gdx.graphics.PerspectiveCamera camera;
    private final Viewport viewport;

    GdxPerspectiveCamera(com.badlogic.gdx.graphics.PerspectiveCamera camera) {
        this(camera, null);
    }

    GdxPerspectiveCamera(com.badlogic.gdx.graphics.PerspectiveCamera camera, Viewport viewport) {
        this.camera = camera;
        this.viewport = viewport;
    }

    @Override
    public void setFieldOfView(float fieldOfViewY) {
        camera.fieldOfView = fieldOfViewY;
    }

    @Override
    public void setNear(float near) {
        camera.near = near;
    }

    @Override
    public void setFar(float far) {
        camera.far = far;
    }

    @Override
    public void setPosition(float x, float y, float z) {
        camera.position.set(x, y, z);
    }

    @Override
    public void setUp(float x, float y, float z) {
        camera.up.set(x, y, z);
    }

    @Override
    public void lookAt(float x, float y, float z) {
        camera.lookAt(x, y, z);
    }

    @Override
    public void setViewportSize(float viewportWidth, float viewportHeight) {
        camera.viewportWidth = viewportWidth;
        camera.viewportHeight = viewportHeight;
    }

    @Override
    public void update() {
        camera.update();
    }

    @Override
    public Ray getPickRay(float screenX, float screenY) {
        return GdxPickRays.fromGdxCamera(camera, screenX, screenY, viewport);
    }

    com.badlogic.gdx.graphics.PerspectiveCamera delegate() {
        return camera;
    }
}
