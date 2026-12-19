package io.github.worldsmiths.core;

/**
 * Composed 3D pose in scene units / degrees. Package-visible for mesh, particle, and camera walks.
 * Rotation compose adds Euler degrees (same style as 2D). A missing local {@link Transform3D} is
 * identity.
 */
final class ScenePose3D {
    static final ScenePose3D IDENTITY = new ScenePose3D(0f, 0f, 0f, 0f, 0f, 0f, 1f);

    final float x;
    final float y;
    final float z;
    final float rotationX;
    final float rotationY;
    final float rotationZ;
    final float scale;

    ScenePose3D(
            float x,
            float y,
            float z,
            float rotationX,
            float rotationY,
            float rotationZ,
            float scale) {
        this.x = x;
        this.y = y;
        this.z = z;
        this.rotationX = rotationX;
        this.rotationY = rotationY;
        this.rotationZ = rotationZ;
        this.scale = scale;
    }

    static ScenePose3D compose(ScenePose3D parent, Transform3D local) {
        if (local == null) {
            return parent;
        }
        float lx = local.x * parent.scale;
        float ly = local.y * parent.scale;
        float lz = local.z * parent.scale;
        float[] rotated = rotateEuler(lx, ly, lz, parent.rotationX, parent.rotationY, parent.rotationZ);
        return new ScenePose3D(
                parent.x + rotated[0],
                parent.y + rotated[1],
                parent.z + rotated[2],
                parent.rotationX + local.rotationX,
                parent.rotationY + local.rotationY,
                parent.rotationZ + local.rotationZ,
                parent.scale * local.scale);
    }

    /** Rotate a vector by Euler degrees X then Y then Z, matching retained mesh TRS. */
    static float[] rotateEuler(
            float x, float y, float z, float eulerX, float eulerY, float eulerZ) {
        float rx = (float) Math.toRadians(eulerX);
        float ry = (float) Math.toRadians(eulerY);
        float rz = (float) Math.toRadians(eulerZ);
        float cx = (float) Math.cos(rx);
        float sx = (float) Math.sin(rx);
        float cy = (float) Math.cos(ry);
        float sy = (float) Math.sin(ry);
        float cz = (float) Math.cos(rz);
        float sz = (float) Math.sin(rz);

        float y1 = y * cx - z * sx;
        float z1 = y * sx + z * cx;
        float x1 = x;

        float x2 = x1 * cy + z1 * sy;
        float z2 = -x1 * sy + z1 * cy;
        float y2 = y1;

        float x3 = x2 * cz - y2 * sz;
        float y3 = x2 * sz + y2 * cz;
        return new float[] {x3, y3, z2};
    }

    float[] forward() {
        return rotateEuler(0f, 0f, -1f, rotationX, rotationY, rotationZ);
    }

    float[] up() {
        return rotateEuler(0f, 1f, 0f, rotationX, rotationY, rotationZ);
    }
}
