package io.github.worldsmiths.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class FakeLocalizationTest {

    @Test
    void defaultLocaleIsEnBeforeLoad() {
        FakeEngineServices services = new FakeEngineServices();
        assertEquals("en", services.localization().locale());
    }

    @Test
    void putTableResolvesTrInTwoLocalesAfterSetLocale() {
        FakeEngineServices services = new FakeEngineServices();
        FakeLocalization loc = services.localization();
        Map<String, String> en = new HashMap<String, String>();
        en.put("ui.go", "Go");
        Map<String, String> es = new HashMap<String, String>();
        es.put("ui.go", "Ir");
        loc.putTable("en", en);
        loc.putTable("es", es);

        loc.setLocale("en");
        assertEquals("Go", loc.tr("ui.go"));
        loc.setLocale("es");
        assertEquals("Ir", loc.tr("ui.go"));
    }

    @Test
    void setLocaleRecordsCommand() {
        FakeEngineServices services = new FakeEngineServices();
        FakeLocalization loc = services.localization();
        loc.setLocale("es");

        List<FakeLocalization.Command> commands = loc.commands();
        assertEquals(1, commands.size());
        assertEquals(FakeLocalization.Command.Kind.SET_LOCALE, commands.get(0).kind);
        assertEquals("es", commands.get(0).locale);
    }

    @Test
    void missingKeyReturnsSentinelAndRecordsMiss() {
        FakeEngineServices services = new FakeEngineServices();
        FakeLocalization loc = services.localization();

        String resolved = loc.tr("demo.missing");

        assertEquals("???demo.missing???", resolved);
        List<FakeLocalization.Command> commands = loc.commands();
        assertEquals(1, commands.size());
        assertEquals(FakeLocalization.Command.Kind.MISS, commands.get(0).kind);
        assertEquals("demo.missing", commands.get(0).key);
    }

    @Test
    void loadMissingPathThrowsWithPathInMessage() {
        FakeEngineServices services = new FakeEngineServices();
        FakeLocalization loc = services.localization();

        EngineException thrown =
                assertThrows(EngineException.class, () -> loc.load("i18n/missing.csv"));
        assertTrue(thrown.getMessage().contains("i18n/missing.csv"));
    }

    @Test
    void loadExistingPathRecordsLoadCommand() {
        FakeEngineServices services = new FakeEngineServices();
        services.files().putInternal("i18n/strings.csv", "key,en\nui.go,Go\n");
        FakeLocalization loc = services.localization();

        loc.load("i18n/strings.csv");

        List<FakeLocalization.Command> commands = loc.commands();
        assertEquals(1, commands.size());
        assertEquals(FakeLocalization.Command.Kind.LOAD, commands.get(0).kind);
        assertEquals("i18n/strings.csv", commands.get(0).path);
    }
}