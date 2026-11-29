package com.intake.catalog;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

/**
 * Loads field_catalog.json once at startup. Fails fast on bad input.
 */
@Configuration
public class CatalogLoader {

    private static final Set<String> KNOWN_TYPES = Set.of(
            "string", "integer", "number", "date",
            "coded", "coded_multi", "string_list"
    );

    @Bean
    public Catalog catalog(@Value("${intake.catalog.path}") String path) throws IOException {
        Path p = Path.of(path);
        if (!Files.exists(p)) {
            throw new IllegalStateException("Catalog file not found: " + p.toAbsolutePath());
        }

        ObjectMapper mapper = new ObjectMapper()
                .setPropertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE);
        mapper.configure(com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

        Catalog c = mapper.readValue(p.toFile(), Catalog.class);
        validate(c);
        return c;
    }

    static void validate(Catalog c) {
        if (c.fields() == null || c.fields().isEmpty()) {
            throw new IllegalStateException("Catalog has no fields");
        }
        for (Catalog.Field f : c.fields()) {
            if (!KNOWN_TYPES.contains(f.type())) {
                throw new IllegalStateException("Field " + f.id() + " has unknown type: " + f.type());
            }
            if ((f.type().equals("coded") || f.type().equals("coded_multi"))
                    && (f.options() == null || f.options().isEmpty())) {
                throw new IllegalStateException("Coded field " + f.id() + " has no options");
            }
        }
    }
}
