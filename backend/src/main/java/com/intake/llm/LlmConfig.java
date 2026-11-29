package com.intake.llm;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Path;

/**
 * Wires two LLM providers:
 *   - default LlmProvider bean — used by the startup pipeline over D01..D08.
 *     Defaults to "replay" so the committed out/ stays reproducible.
 *   - liveLlmProvider bean — used only for compounder uploads. Always Gemini
 *     (wrapped by FixtureRecorder) so every new call lands in fixtures/.
 *     Null if no API key is configured — the upload path will surface that clearly.
 */
@Configuration
public class LlmConfig {

    private static final Logger log = LoggerFactory.getLogger(LlmConfig.class);

    @Bean
    public LlmProvider llmProvider(
            @Value("${intake.llm.mode:replay}") String mode,
            @Value("${intake.fixtures.path}") String fixturesPath
    ) {
        if ("replay".equalsIgnoreCase(mode)) {
            return new ReplayProvider(Path.of(fixturesPath));
        }
        throw new IllegalStateException(
                "Unsupported default LLM mode: " + mode + ". Default pipeline uses replay.");
    }

    /**
     * Live Gemini provider — only used on upload. Wrapped by FixtureRecorder
     * so every call accumulates a fixture for later replay.
     */
    @Bean
    public LiveLlmProvider liveLlmProvider(
            @Value("${GEMINI_API_KEY:}") String apiKey,
            @Value("${GEMINI_MODEL:gemini-3.8-flash}") String model,
            @Value("${intake.fixtures.path}") String fixturesPath
    ) {
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("No GEMINI_API_KEY configured — compounder uploads will fail with a clear error.");
            return new LiveLlmProvider(null);
        }
        LlmProvider gemini = new GeminiProvider(apiKey, model);
        LlmProvider recorded = new FixtureRecorder(gemini, Path.of(fixturesPath));
        log.info("Live LLM ready: {} (fixtures recorded to {})", recorded.name(), fixturesPath);
        return new LiveLlmProvider(recorded);
    }

    /** Tiny holder so Spring can inject even when no key is set. */
    public static class LiveLlmProvider {
        private final LlmProvider delegate;
        public LiveLlmProvider(LlmProvider delegate) { this.delegate = delegate; }

        public LlmProvider require() {
            if (delegate == null) {
                throw new IllegalStateException(
                        "Live LLM is not configured. Set GEMINI_API_KEY in backend/.env and restart.");
            }
            return delegate;
        }
    }
}
