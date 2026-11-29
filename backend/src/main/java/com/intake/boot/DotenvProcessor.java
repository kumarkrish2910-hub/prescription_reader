package com.intake.boot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Loads a backend/.env file if present and makes its keys available as Spring
 * properties. Zero dependencies — just a Map source added at highest priority.
 * .env is gitignored, so keys never get committed.
 */
public class DotenvProcessor implements EnvironmentPostProcessor {

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment env, SpringApplication app) {
        for (Path candidate : new Path[] { Path.of(".env"), Path.of("../.env") }) {
            Path abs = candidate.toAbsolutePath();
            if (Files.exists(candidate)) {
                Map<String, Object> props = parse(candidate);
                env.getPropertySources().addFirst(new MapPropertySource("dotenv", props));
                System.out.println("[dotenv] loaded " + props.size() + " keys from " + abs);
                return;
            }
        }
        System.out.println("[dotenv] no .env file found (cwd=" + Path.of("").toAbsolutePath() + ")");
    }

    private Map<String, Object> parse(Path file) {
        Map<String, Object> out = new LinkedHashMap<>();
        try (Stream<String> lines = Files.lines(file)) {
            lines.forEach(line -> {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) return;
                int eq = trimmed.indexOf('=');
                if (eq < 0) return;
                String key = trimmed.substring(0, eq).trim();
                String value = trimmed.substring(eq + 1).trim();
                if (value.length() >= 2
                        && (value.startsWith("\"") && value.endsWith("\"")
                         || value.startsWith("'") && value.endsWith("'"))) {
                    value = value.substring(1, value.length() - 1);
                }
                out.put(key, value);
            });
        } catch (Exception e) {
            // silent — missing .env is OK
        }
        return out;
    }
}
