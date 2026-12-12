package io.github.worldsmiths.core.gdx;

import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.g3d.model.MeshPart;
import com.badlogic.gdx.graphics.g3d.model.Node;
import com.badlogic.gdx.graphics.g3d.model.NodePart;
import io.github.worldsmiths.core.d3.AuthorShaderMeshAttributes;
import io.github.worldsmiths.core.d3.ShaderVertexAttributeCatalog;
import java.util.HashSet;
import java.util.Set;

/** Collects g3d mesh vertex attribute names for author-shader bind validation. */
final class GdxAuthorShaderMeshAttributes {
    private GdxAuthorShaderMeshAttributes() {}

    static Set<String> attributeNamesFrom(com.badlogic.gdx.graphics.g3d.ModelInstance instance) {
        Set<String> names = new HashSet<String>();
        if (instance == null || instance.nodes == null) {
            return names;
        }
        for (Node node : instance.nodes) {
            if (node == null || node.parts == null) {
                continue;
            }
            for (NodePart part : node.parts) {
                if (part == null || part.meshPart == null || part.meshPart.mesh == null) {
                    continue;
                }
                names.addAll(namesFromVertexAttributes(part.meshPart.mesh.getVertexAttributes()));
            }
        }
        return names;
    }

    static void requireMeshProvides(
            com.badlogic.gdx.graphics.g3d.ModelInstance instance,
            ShaderVertexAttributeCatalog shaderAttributes) {
        AuthorShaderMeshAttributes.requireMeshProvides(
                shaderAttributes, attributeNamesFrom(instance));
    }

    private static Set<String> namesFromVertexAttributes(VertexAttributes attributes) {
        Set<String> names = new HashSet<String>();
        if (attributes == null) {
            return names;
        }
        for (VertexAttribute attribute : attributes) {
            String authorName = authorNameFor(attribute);
            if (authorName != null) {
                names.add(authorName);
            }
        }
        return names;
    }

    private static String authorNameFor(VertexAttribute attribute) {
        if (attribute == null) {
            return null;
        }
        long usage = attribute.usage;
        if ((usage & VertexAttributes.Usage.Position) == VertexAttributes.Usage.Position) {
            return "a_position";
        }
        if ((usage & VertexAttributes.Usage.Normal) == VertexAttributes.Usage.Normal) {
            return "a_normal";
        }
        if ((usage & VertexAttributes.Usage.TextureCoordinates)
                == VertexAttributes.Usage.TextureCoordinates) {
            return "a_texCoord" + attribute.unit;
        }
        return null;
    }
}