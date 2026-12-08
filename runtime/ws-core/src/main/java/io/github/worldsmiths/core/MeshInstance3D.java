package io.github.worldsmiths.core;

/**
 * Built-in 3D mesh instance: packaged mesh key plus flat material overrides (albedo / emissive /
 * map). Pose and node visibility gate live on {@link Transform3D}.
 */
@WsComponent
public final class MeshInstance3D {

    public String mesh;
    public float albedoR = 1f;
    public float albedoG = 1f;
    public float albedoB = 1f;
    public float albedoA = 1f;
    public String albedoMap;
    public float emissiveR;
    public float emissiveG;
    public float emissiveB;
    public float emissiveA = 1f;
    public boolean visible = true;

    public MeshInstance3D() {}

    public MeshInstance3D(String mesh) {
        this.mesh = mesh;
    }
}
