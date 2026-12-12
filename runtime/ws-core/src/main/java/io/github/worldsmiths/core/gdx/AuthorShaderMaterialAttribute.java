package io.github.worldsmiths.core.gdx;

import com.badlogic.gdx.graphics.g3d.Attribute;
import com.badlogic.gdx.graphics.g3d.Material;

/** Links a g3d {@link Material} to an author {@link GdxShaderMaterial} for {@link WsShaderProvider}. */
final class AuthorShaderMaterialAttribute extends Attribute {
    static final String Alias = "worldsmithsAuthorShaderMaterial";
    static final long Type = register(Alias);

    final GdxShaderMaterial material;

    AuthorShaderMaterialAttribute(GdxShaderMaterial material) {
        super(Type);
        if (material == null) {
            throw new IllegalArgumentException("material must be non-null");
        }
        this.material = material;
    }

    static GdxShaderMaterial from(Material gdxMaterial) {
        if (gdxMaterial == null) {
            return null;
        }
        AuthorShaderMaterialAttribute attribute =
                (AuthorShaderMaterialAttribute) gdxMaterial.get(Type);
        return attribute == null ? null : attribute.material;
    }

    @Override
    public int compareTo(Attribute other) {
        if (type != other.type) {
            return (int) (type - other.type);
        }
        AuthorShaderMaterialAttribute o = (AuthorShaderMaterialAttribute) other;
        if (material == o.material) {
            return 0;
        }
        return System.identityHashCode(material) - System.identityHashCode(o.material);
    }

    @Override
    public Attribute copy() {
        return new AuthorShaderMaterialAttribute(material);
    }
}