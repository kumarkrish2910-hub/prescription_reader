package com.intake.llm;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Path;

/**
 * Wires the right LLM provider based on config.
 * Default is "replay" so everything runs offline with no key.
 */
@Configuration
public class LlmConfig {

    @Bean
    public LlmProvider llmProvider(
            @Value("${intake.llm.mode:replay}") String mode,
            @Value("${intake.fixtures.path}") String fixturesPath
    ) {
        if ("replay".equalsIgnoreCase(mode)) {
            return new ReplayProvider(Path.of(fixturesPath));
        }
        throw new IllegalStateException(
                "Unknown LLM mode: " + mode + " (supported: replay). "
                        + "Live providers can be added by implementing LlmProvider.");
    }
}
