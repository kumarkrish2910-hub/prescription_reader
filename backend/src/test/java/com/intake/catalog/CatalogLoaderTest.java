package com.intake.catalog;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class CatalogLoaderTest {

    private static final Path CATALOG = Path.of("../catalog/field_catalog.json");

    @Test
    void loads_real_catalog() throws Exception {
        ObjectMapper mapper = new ObjectMapper()
                .setPropertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE);
        Catalog c = mapper.readValue(CATALOG.toFile(), Catalog.class);

        assertEquals("1.0", c.catalogVersion());
        assertEquals(16, c.fields().size());
        assertEquals(4, c.sections().size());
    }

    @Test
    void finds_field_by_id() throws Exception {
        ObjectMapper mapper = new ObjectMapper()
                .setPropertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE);
        Catalog c = mapper.readValue(CATALOG.toFile(), Catalog.class);

        var sex = c.findField("patient_sex").orElseThrow();
        assertEquals("coded", sex.type());
        assertEquals(2, sex.options().size());
    }

    @Test
    void rejects_unknown_field_type() {
        Catalog bad = new Catalog("1.0",
                java.util.List.of(new Catalog.Section("x", "X")),
                java.util.List.of(new Catalog.Field(
                        "weird", "Weird", "x", "banana",
                        null, null, null)));
        var ex = assertThrows(IllegalStateException.class, () -> CatalogLoader.validate(bad));
        assertTrue(ex.getMessage().contains("unknown type"));
    }

    @Test
    void rejects_coded_without_options() {
        Catalog bad = new Catalog("1.0",
                java.util.List.of(new Catalog.Section("x", "X")),
                java.util.List.of(new Catalog.Field(
                        "empty_coded", "Empty", "x", "coded",
                        java.util.List.of(), null, null)));
        var ex = assertThrows(IllegalStateException.class, () -> CatalogLoader.validate(bad));
        assertTrue(ex.getMessage().contains("no options"));
    }
}
