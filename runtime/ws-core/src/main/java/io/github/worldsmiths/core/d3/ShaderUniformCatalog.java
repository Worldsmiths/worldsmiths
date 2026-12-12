package io.github.worldsmiths.core.d3;

import io.github.worldsmiths.core.EngineException;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Parses GLES2-style {@code uniform} declarations for eager validation (Fake + GDX). */
public final class ShaderUniformCatalog {
    public enum Type {
        FLOAT,
        VEC2,
        VEC3,
        VEC4,
        INT,
        SAMPLER2D
    }

    private static final Pattern UNIFORM =
            Pattern.compile(
                    "uniform\\s+(?:(?:lowp|mediump|highp)\\s+)?(float|int|vec2|vec3|vec4|sampler2D)\\s+(\\w+)\\s*;",
                    Pattern.MULTILINE);

    private final Map<String, Type> byName;

    private ShaderUniformCatalog(Map<String, Type> byName) {
        this.byName = byName;
    }

    public static ShaderUniformCatalog parse(String vertSource, String fragSource) {
        Map<String, Type> merged = new HashMap<String, Type>();
        merge(merged, vertSource);
        merge(merged, fragSource);
        return new ShaderUniformCatalog(merged);
    }

    private static void merge(Map<String, Type> into, String source) {
        if (source == null) {
            return;
        }
        Matcher matcher = UNIFORM.matcher(source);
        while (matcher.find()) {
            String glslType = matcher.group(1);
            String name = matcher.group(2);
            Type type = fromGlslType(glslType);
            if (type == null) {
                continue;
            }
            Type existing = into.get(name);
            if (existing != null && existing != type) {
                throw new EngineException("Conflicting uniform declarations for: " + name);
            }
            into.put(name, type);
        }
    }

    private static Type fromGlslType(String glslType) {
        if ("float".equals(glslType)) {
            return Type.FLOAT;
        }
        if ("int".equals(glslType)) {
            return Type.INT;
        }
        if ("vec2".equals(glslType)) {
            return Type.VEC2;
        }
        if ("vec3".equals(glslType)) {
            return Type.VEC3;
        }
        if ("vec4".equals(glslType)) {
            return Type.VEC4;
        }
        if ("sampler2D".equals(glslType)) {
            return Type.SAMPLER2D;
        }
        return null;
    }

    public Set<String> uniformNames() {
        return Collections.unmodifiableSet(byName.keySet());
    }

    public Type typeOf(String name) {
        return byName.get(name);
    }

    public void require(String name, Type expected) {
        if (name == null || name.trim().isEmpty()) {
            throw new EngineException("Uniform name is null or blank");
        }
        Type actual = byName.get(name);
        if (actual == null) {
            throw new EngineException("Unsupported uniform: " + name);
        }
        if (actual != expected) {
            throw new EngineException("Uniform type mismatch for " + name);
        }
    }
}