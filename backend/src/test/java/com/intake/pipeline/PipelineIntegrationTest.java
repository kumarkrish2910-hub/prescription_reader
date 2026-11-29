package com.intake.pipeline;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.intake.output.DocumentOutput;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/**
 * End-to-end test: Spring context boots, D01 fixture is replayed,
 * validator runs, and out/D01.json is written matching the schema.
 */
@SpringBootTest
@TestPropertySource(properties = {
        "intake.llm.mode=replay",
        "intake.catalog.path=../catalog/field_catalog.json",
        "intake.documents.path=../documents",
        "intake.fixtures.path=../fixtures",
        "intake.out.path=../out"
})
class PipelineIntegrationTest {

    @Autowired
    Pipeline pipeline;

    @Test
    void processes_D01_from_fixture_end_to_end() throws Exception {
        DocumentOutput out = pipeline.runOne("D01");

        assertEquals("D01", out.documentId());
        assertEquals("1.0", out.catalogVersion());
        assertEquals(1, out.cases().size(), "D01 has exactly one case");

        var fields = out.cases().get(0).fields();
        assertEquals("extracted", fields.get("patient_initials").status());
        assertEquals("MK", fields.get("patient_initials").value());
        assertEquals("extracted", fields.get("suspect_drug_name").status());
        assertEquals("amoxicillin", fields.get("suspect_drug_name").value());

        Path outFile = Path.of("../out/D01.json");
        assertTrue(Files.exists(outFile));

        JsonNode saved = new ObjectMapper().readTree(outFile.toFile());
        assertEquals("D01", saved.path("document_id").asText());
        assertEquals("1.0", saved.path("catalog_version").asText());
        assertTrue(saved.path("cases").isArray());
    }
}
