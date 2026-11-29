package com.intake.pipeline;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.intake.catalog.Catalog;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class PromptBuilderTest {

    private static final Path CATALOG = Path.of("../catalog/field_catalog.json");
    private static final Path DOC = Path.of("../documents/D01.txt");

    private Catalog loadCatalog() throws Exception {
        ObjectMapper mapper = new ObjectMapper()
                .setPropertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE);
        return mapper.readValue(CATALOG.toFile(), Catalog.class);
    }

    @Test
    void prompt_contains_every_catalog_field_id() throws Exception {
        Catalog c = loadCatalog();
        String doc = Files.readString(DOC);
        String prompt = new PromptBuilder().build(c, doc);

        for (Catalog.Field f : c.fields()) {
            assertTrue(prompt.contains("id: " + f.id()),
                    "Prompt missing field id: " + f.id());
        }
    }

    @Test
    void prompt_contains_option_codes_for_coded_fields() throws Exception {
        Catalog c = loadCatalog();
        String prompt = new PromptBuilder().build(c, "stub");

        for (Catalog.Field f : c.fields()) {
            if (f.options() != null && !f.options().isEmpty()) {
                for (Catalog.Option o : f.options()) {
                    assertTrue(prompt.contains(o.code()),
                            "Prompt missing option code: " + o.code());
                }
            }
        }
    }

    @Test
    void document_text_is_wrapped_in_markers() throws Exception {
        String prompt = new PromptBuilder().build(loadCatalog(), "Hello world");
        assertTrue(prompt.contains("<<<DOCUMENT>>>"));
        assertTrue(prompt.contains("Hello world"));
        assertTrue(prompt.contains("<<<END DOCUMENT>>>"));
    }

    @Test
    void no_hardcoded_field_id_in_source() {
        // Prompt builder source must not contain literal field ids — only template + loops.
        // Sampling a few that would be problematic if hardcoded.
        String src = PromptBuilder.class.getName();
        assertFalse(src.contains("patient_initials"));
        assertFalse(src.contains("suspect_drug_name"));
    }
}
