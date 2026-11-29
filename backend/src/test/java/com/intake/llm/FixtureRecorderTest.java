package com.intake.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class FixtureRecorderTest {

    /** A tiny stub provider so we don't need a real AI. */
    private LlmProvider stub(String text) {
        return new LlmProvider() {
            @Override
            public LlmResponse ask(String docId, String prompt) {
                return new LlmResponse(text, "stub/v1");
            }
            @Override
            public String name() { return "stub"; }
        };
    }

    @Test
    void writes_a_fixture_file_after_asking(@TempDir Path dir) throws Exception {
        var recorder = new FixtureRecorder(stub("{\"cases\":[]}"), dir);
        recorder.ask("D99", "a prompt");

        Path file = dir.resolve("D99.json");
        assertTrue(Files.exists(file), "fixture file not created");

        JsonNode saved = new ObjectMapper().readTree(file.toFile());
        assertEquals("D99", saved.path("doc_id").asText());
        assertEquals("{\"cases\":[]}", saved.path("response").asText());
        assertEquals("stub/v1", saved.path("model").asText());
        assertTrue(saved.path("prompt_hash").asText().startsWith("sha256:"));
    }

    @Test
    void recorded_fixture_can_be_replayed(@TempDir Path dir) {
        new FixtureRecorder(stub("REPLAY-ME"), dir).ask("D77", "hello");

        LlmResponse r = new ReplayProvider(dir).ask("D77", "ignored");
        assertEquals("REPLAY-ME", r.text());
    }

    @Test
    void does_not_contain_authorization_header(@TempDir Path dir) throws Exception {
        new FixtureRecorder(stub("ok"), dir).ask("D01", "my prompt");
        String json = Files.readString(dir.resolve("D01.json")).toLowerCase();
        assertFalse(json.contains("authorization"));
        assertFalse(json.contains("bearer "));
        assertFalse(json.contains("api_key"));
        assertFalse(json.contains("api-key"));
    }
}
