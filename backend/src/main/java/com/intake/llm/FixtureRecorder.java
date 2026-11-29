package com.intake.llm;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;

/**
 * Decorator: wraps any LlmProvider and saves every prompt/response pair
 * to fixtures/{docId}.json. Never writes an API key — the underlying
 * provider never passes one to us.
 */
public class FixtureRecorder implements LlmProvider {

    private final LlmProvider delegate;
    private final Path fixturesDir;
    private final ObjectMapper mapper = new ObjectMapper()
            .enable(SerializationFeature.INDENT_OUTPUT);

    public FixtureRecorder(LlmProvider delegate, Path fixturesDir) {
        this.delegate = delegate;
        this.fixturesDir = fixturesDir;
    }

    @Override
    public LlmResponse ask(String docId, String prompt) {
        LlmResponse response = delegate.ask(docId, prompt);
        record(docId, prompt, response);
        return response;
    }

    @Override
    public String name() {
        return "recorder(" + delegate.name() + ")";
    }

    private void record(String docId, String prompt, LlmResponse response) {
        try {
            Files.createDirectories(fixturesDir);
            Path file = fixturesDir.resolve(docId + ".json");

            ObjectNode node = mapper.createObjectNode();
            node.put("doc_id", docId);
            node.put("model", response.model());
            node.put("prompt_hash", sha256(prompt));
            node.put("prompt", prompt);
            node.put("response", response.text());
            node.put("recorded_at", Instant.now().toString());

            mapper.writeValue(file.toFile(), node);
        } catch (IOException e) {
            throw new IllegalStateException("Could not write fixture for " + docId, e);
        }
    }

    private static String sha256(String s) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return "sha256:" + HexFormat.of().formatHex(md.digest(s.getBytes()));
        } catch (Exception e) {
            return "sha256:unavailable";
        }
    }
}
