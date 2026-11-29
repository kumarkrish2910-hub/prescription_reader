package com.intake.llm;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ReplayProviderTest {

    @Test
    void returns_saved_response(@TempDir Path dir) throws Exception {
        Files.writeString(dir.resolve("D01.json"),
                "{ \"response\": \"{\\\"cases\\\":[]}\", \"model\": \"test-model\" }");

        LlmResponse r = new ReplayProvider(dir).ask("D01", "any prompt");

        assertEquals("{\"cases\":[]}", r.text());
        assertEquals("test-model", r.model());
    }

    @Test
    void fails_loudly_when_fixture_missing(@TempDir Path dir) {
        var ex = assertThrows(IllegalStateException.class,
                () -> new ReplayProvider(dir).ask("DOES_NOT_EXIST", "prompt"));
        assertTrue(ex.getMessage().contains("No fixture"));
    }

    @Test
    void name_is_replay(@TempDir Path dir) {
        assertEquals("replay", new ReplayProvider(dir).name());
    }
}
