package com.intake.llm;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * Calls Google's generativelanguage REST API. Uses JSON response mode and
 * a low temperature so outputs stay close to the schema.
 *
 * No SDK dependency — just the JDK's HttpClient + Jackson (already a Spring dep).
 */
public class GeminiProvider implements LlmProvider {

    private static final Logger log = LoggerFactory.getLogger(GeminiProvider.class);
    private static final String BASE = "https://generativelanguage.googleapis.com/v1beta/models/";

    private final String apiKey;
    private final String model;
    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();
    private final ObjectMapper mapper = new ObjectMapper();

    public GeminiProvider(String apiKey, String model) {
        this.apiKey = apiKey;
        this.model = model;
    }

    @Override
    public LlmResponse ask(String docId, String prompt) {
        // Up to 3 attempts for transient 429 / 5xx with exponential backoff.
        IllegalStateException last = null;
        long[] backoffMs = { 2000, 4000, 8000 };
        for (int attempt = 0; attempt < 3; attempt++) {
            try {
                return callOnce(docId, prompt);
            } catch (IllegalStateException e) {
                last = e;
                if (!isTransient(e.getMessage())) {
                    throw e;
                }
                log.warn("Gemini transient failure for {} (attempt {}/3): {}",
                        docId, attempt + 1, truncate(e.getMessage(), 180));
                try {
                    Thread.sleep(backoffMs[attempt]);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("interrupted during backoff", ie);
                }
            }
        }
        throw last;
    }

    private LlmResponse callOnce(String docId, String prompt) {
        try {
            String body = buildRequestBody(prompt);
            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(BASE + model + ":generateContent?key=" + apiKey))
                    .timeout(Duration.ofSeconds(60))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body))
                    .build();

            HttpResponse<String> resp = http.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() / 100 != 2) {
                throw new IllegalStateException(
                        "Gemini " + resp.statusCode() + " for " + docId + ": " + truncate(resp.body(), 400));
            }
            String text = extractText(resp.body());
            log.info("Gemini responded for {} ({} chars)", docId, text.length());
            return new LlmResponse(text, "gemini/" + model);

        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new IllegalStateException("Gemini call failed for " + docId, e);
        }
    }

    private boolean isTransient(String msg) {
        if (msg == null) return false;
        return msg.contains("Gemini 429") || msg.contains("Gemini 500")
                || msg.contains("Gemini 502") || msg.contains("Gemini 503") || msg.contains("Gemini 504");
    }

    @Override
    public String name() {
        return "gemini/" + model;
    }

    private String buildRequestBody(String prompt) throws Exception {
        ObjectNode root = mapper.createObjectNode();

        ObjectNode content = root.putArray("contents").addObject();
        content.putArray("parts").addObject().put("text", prompt);

        ObjectNode gen = root.putObject("generationConfig");
        gen.put("responseMimeType", "application/json");
        gen.put("temperature", 0.1);
        gen.put("maxOutputTokens", 8192);

        return mapper.writeValueAsString(root);
    }

    private String extractText(String json) throws Exception {
        JsonNode root = mapper.readTree(json);
        JsonNode candidates = root.path("candidates");
        if (!candidates.isArray() || candidates.isEmpty()) {
            throw new IllegalStateException("Gemini response has no candidates: " + truncate(json, 400));
        }
        JsonNode parts = candidates.get(0).path("content").path("parts");
        if (!parts.isArray() || parts.isEmpty()) {
            throw new IllegalStateException("Gemini candidate has no parts: " + truncate(json, 400));
        }
        return parts.get(0).path("text").asText();
    }

    private static String truncate(String s, int n) {
        return s.length() <= n ? s : s.substring(0, n) + "…";
    }
}
