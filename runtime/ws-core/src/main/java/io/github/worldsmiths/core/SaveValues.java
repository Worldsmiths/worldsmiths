package io.github.worldsmiths.core;

/**
 * Shared typed put/get helpers for {@link DefaultSave} and {@link FakeSave}. Desktop Preferences
 * reload via Properties stores every value as {@link String}; getters coerce parseable strings and
 * otherwise return the caller default (missing and corrupt alike).
 */
final class SaveValues {
    private SaveValues() {}

    static String requireKey(String key) {
        if (key == null) {
            throw new NullPointerException("key");
        }
        return key;
    }

    static void requireValue(Object value) {
        if (value == null) {
            throw new NullPointerException("value");
        }
    }

    static boolean asBoolean(Object value, boolean defaultValue) {
        if (value instanceof Boolean) {
            return ((Boolean) value).booleanValue();
        }
        if (value instanceof String) {
            String text = (String) value;
            if ("true".equalsIgnoreCase(text)) {
                return true;
            }
            if ("false".equalsIgnoreCase(text)) {
                return false;
            }
        }
        return defaultValue;
    }

    static int asInt(Object value, int defaultValue) {
        if (value instanceof Integer) {
            return ((Integer) value).intValue();
        }
        if (value instanceof String) {
            try {
                return Integer.parseInt((String) value);
            } catch (NumberFormatException ignored) {
                return defaultValue;
            }
        }
        return defaultValue;
    }

    static long asLong(Object value, long defaultValue) {
        if (value instanceof Long) {
            return ((Long) value).longValue();
        }
        if (value instanceof Integer) {
            return ((Integer) value).longValue();
        }
        if (value instanceof String) {
            try {
                return Long.parseLong((String) value);
            } catch (NumberFormatException ignored) {
                return defaultValue;
            }
        }
        return defaultValue;
    }

    static float asFloat(Object value, float defaultValue) {
        if (value instanceof Float) {
            return ((Float) value).floatValue();
        }
        if (value instanceof Double) {
            return ((Double) value).floatValue();
        }
        if (value instanceof Integer) {
            return ((Integer) value).floatValue();
        }
        if (value instanceof Long) {
            return ((Long) value).floatValue();
        }
        if (value instanceof String) {
            try {
                return Float.parseFloat((String) value);
            } catch (NumberFormatException ignored) {
                return defaultValue;
            }
        }
        return defaultValue;
    }

    static String asString(Object value, String defaultValue) {
        if (value instanceof String) {
            return (String) value;
        }
        return defaultValue;
    }
}
