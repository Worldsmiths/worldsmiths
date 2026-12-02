package io.github.worldsmiths.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Production {@link Localization}: sync CSV load via {@link Files#readString}, in-memory locale maps,
 * and {@link #tr} sentinel on missing keys. Used on the GDX service bag; headless tests use {@link
 * FakeLocalization} or this type with {@link FakeFiles}.
 *
 * <p>A second {@link #load} <strong>replaces all</strong> locale maps from the prior load; it does
 * not merge by key.
 */
public final class DefaultLocalization implements Localization {
    private final Files files;
    private String currentLocale = "en";
    private Map<String, Map<String, String>> tables = new HashMap<String, Map<String, String>>();

    public DefaultLocalization(Files files) {
        if (files == null) {
            throw new NullPointerException("files");
        }
        this.files = files;
    }

    @Override
    public void load(String internalPath) {
        if (internalPath == null) {
            throw new NullPointerException("internalPath");
        }
        String csv = files.readString(internalPath);
        tables = parseStrictMultiLocaleCsv(csv, internalPath);
    }

    @Override
    public void setLocale(String locale) {
        if (locale == null) {
            throw new NullPointerException("locale");
        }
        currentLocale = locale;
    }

    @Override
    public String locale() {
        return currentLocale;
    }

    @Override
    public String tr(String key) {
        if (key == null) {
            throw new NullPointerException("key");
        }
        Map<String, String> table = tables.get(currentLocale);
        if (table != null) {
            String value = table.get(key);
            if (value != null) {
                return value;
            }
        }
        return "???" + key + "???";
    }

    static Map<String, Map<String, String>> parseStrictMultiLocaleCsv(
            String csv, String internalPath) {
        List<String> lines = splitLines(csv);
        if (lines.isEmpty()) {
            throw parseError(internalPath, "CSV is empty");
        }
        String[] header = splitRow(lines.get(0));
        if (header.length < 2) {
            throw parseError(internalPath, "header must list key and at least one locale column");
        }
        if (!"key".equals(header[0])) {
            throw parseError(internalPath, "first header column must be \"key\"");
        }
        List<String> localeIds = new ArrayList<String>();
        for (int i = 1; i < header.length; i++) {
            String localeId = header[i].trim();
            if (localeId.isEmpty()) {
                throw parseError(internalPath, "locale column header must not be blank");
            }
            localeIds.add(localeId);
        }
        Map<String, Map<String, String>> parsed = new HashMap<String, Map<String, String>>();
        for (String localeId : localeIds) {
            parsed.put(localeId, new HashMap<String, String>());
        }
        Set<String> seenKeys = new HashSet<String>();
        for (int row = 1; row < lines.size(); row++) {
            String line = lines.get(row);
            if (line.isEmpty()) {
                continue;
            }
            String[] cells = splitRow(line);
            if (cells.length != header.length) {
                throw parseError(
                        internalPath,
                        "row "
                                + (row + 1)
                                + " has "
                                + cells.length
                                + " columns, expected "
                                + header.length);
            }
            String key = cells[0];
            if (key.isEmpty()) {
                throw parseError(internalPath, "row " + (row + 1) + " has blank key");
            }
            if (!seenKeys.add(key)) {
                throw parseError(internalPath, "duplicate key \"" + key + "\"");
            }
            for (int col = 1; col < cells.length; col++) {
                String value = cells[col];
                if (!value.isEmpty()) {
                    parsed.get(localeIds.get(col - 1)).put(key, value);
                }
            }
        }
        return parsed;
    }

    private static List<String> splitLines(String csv) {
        String[] raw = csv.split("\n", -1);
        List<String> lines = new ArrayList<String>(raw.length);
        for (String line : raw) {
            if (line.endsWith("\r")) {
                line = line.substring(0, line.length() - 1);
            }
            line = line.trim();
            if (!line.isEmpty()) {
                lines.add(line);
            }
        }
        return lines;
    }

    private static String[] splitRow(String line) {
        return line.split(",", -1);
    }

    private static EngineException parseError(String internalPath, String detail) {
        return new EngineException(
                "Failed to parse localization CSV at " + internalPath + ": " + detail);
    }
}