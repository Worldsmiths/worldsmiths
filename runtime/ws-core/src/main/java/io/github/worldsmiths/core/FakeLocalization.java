package io.github.worldsmiths.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Recording {@link Localization} for headless tests. Assert {@link Command.Kind#LOAD}, {@code
 * SET_LOCALE}, and {@code MISS} without a display. Seed resolved strings via {@link #putTable};
 * {@link #load} records {@code LOAD} and calls {@link Files#readString} on the path but does not
 * parse CSV (use {@link DefaultLocalization} when tests need real parse behaviour).
 */
public final class FakeLocalization implements Localization {
    private final Files files;
    private String currentLocale = "en";
    private final Map<String, Map<String, String>> tables = new HashMap<String, Map<String, String>>();
    private final List<Command> commands = new ArrayList<Command>();

    public FakeLocalization(Files files) {
        if (files == null) {
            throw new NullPointerException("files");
        }
        this.files = files;
    }

    /** Test seed: replace the in-memory map for one locale id. */
    public void putTable(String locale, Map<String, String> entries) {
        if (locale == null) {
            throw new NullPointerException("locale");
        }
        if (entries == null) {
            throw new NullPointerException("entries");
        }
        tables.put(locale, new HashMap<String, String>(entries));
    }

    @Override
    public void load(String internalPath) {
        if (internalPath == null) {
            throw new NullPointerException("internalPath");
        }
        commands.add(Command.load(internalPath));
        files.readString(internalPath);
    }

    @Override
    public void setLocale(String locale) {
        if (locale == null) {
            throw new NullPointerException("locale");
        }
        commands.add(Command.setLocale(locale));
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
        commands.add(Command.miss(key));
        return "???" + key + "???";
    }

    public List<Command> commands() {
        return Collections.unmodifiableList(commands);
    }

    public void clearCommands() {
        commands.clear();
    }

    /** One recorded localization call. */
    public static final class Command {
        public enum Kind {
            LOAD,
            SET_LOCALE,
            MISS
        }

        public final Kind kind;
        public final String path;
        public final String locale;
        public final String key;

        private Command(Kind kind, String path, String locale, String key) {
            this.kind = kind;
            this.path = path;
            this.locale = locale;
            this.key = key;
        }

        static Command load(String path) {
            return new Command(Kind.LOAD, path, null, null);
        }

        static Command setLocale(String locale) {
            return new Command(Kind.SET_LOCALE, null, locale, null);
        }

        static Command miss(String key) {
            return new Command(Kind.MISS, null, null, key);
        }
    }
}