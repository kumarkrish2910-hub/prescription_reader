package com.intake.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Loads a prior AI response from fixtures/<docId>.json. No network, no key.
 * Fails loudly if the fixture is missing — no silent fallback.
 */
public class ReplayProvider implements LlmProvider {

    private final Path fixturesDir;
    private final ObjectMapper mapper = new ObjectMapper();

    public ReplayProvider(Path fixturesDir) {
        this.fixturesDir = fixturesDir;
    }

    @Override
    public LlmResponse ask(String docId, String prompt) {
        Path file = fixturesDir.resolve(docId + ".json");
        if (!Files.exists(file)) {
            throw new IllegalStateException(
                    "No fixture for " + docId + " at " + file.toAbsolutePath()
                            + ". Run pipeline in live mode first, or seed a fixture.");
        }
        try {
            JsonNode node = mapper.readTree(file.toFile());
            String response = node.path("response").asText();
            String model = node.path("model").asText("replay");
            return new LlmResponse(response, model);
        } catch (IOException e) {
            throw new IllegalStateException("Fixture unreadable: " + file, e);
        }
    }

    @Override
    public String name() {
        return "replay";
    }
}
