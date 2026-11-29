package com.intake.catalog;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The field catalog — the single source of truth for what we extract.
 * Loaded once from field_catalog.json at startup.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record Catalog(
        String catalogVersion,
        List<Section> sections,
        List<Field> fields
) {
    public Optional<Field> findField(String id) {
        return fields.stream().filter(f -> f.id().equals(id)).findFirst();
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Section(String id, String label) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Field(
            String id,
            String label,
            String section,
            String type,
            List<Option> options,
            Map<String, Object> validation,
            String guidance
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Option(String code, String label) {}
}
