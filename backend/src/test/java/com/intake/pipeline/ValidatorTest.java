package com.intake.pipeline;

import com.intake.catalog.Catalog;
import com.intake.output.FieldOutput;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ValidatorTest {

    private final Validator validator = new Validator();

    private static final String DOC = "Mrs M.K. was prescribed amoxicillin 500 mg.";
    //                                 0         1         2         3         4
    //                                 0123456789012345678901234567890123456789012

    private Catalog.Field strField(String id, Map<String, Object> validation) {
        return new Catalog.Field(id, "label", "patient", "string", null, validation, null);
    }

    private Catalog.Field codedField(String id, String... codes) {
        var options = java.util.Arrays.stream(codes)
                .map(c -> new Catalog.Option(c, c))
                .toList();
        return new Catalog.Field(id, "label", "patient", "coded", options, null, null);
    }

    private Catalog.Field intField(String id, int min, int max) {
        return new Catalog.Field(id, "label", "patient", "integer", null,
                Map.of("min", min, "max", max), null);
    }

    @Test
    void unknown_status_passes_through() {
        FieldOutput raw = FieldOutput.unknown("doc silent");
        FieldOutput r = validator.validate(strField("x", null), raw, DOC);
        assertEquals("unknown", r.status());
    }

    @Test
    void conflict_status_passes_through() {
        FieldOutput raw = FieldOutput.conflict("two values",
                List.of(new FieldOutput.Provenance("one", 0, 3)));
        FieldOutput r = validator.validate(strField("x", null), raw, DOC);
        assertEquals("conflict", r.status());
    }

    @Test
    void extracted_without_provenance_becomes_unknown() {
        FieldOutput raw = FieldOutput.extracted("MK", "high", List.of());
        FieldOutput r = validator.validate(strField("x", null), raw, DOC);
        assertEquals("unknown", r.status());
        assertTrue(r.note().contains("provenance"));
    }

    @Test
    void pattern_mismatch_becomes_unknown() {
        var field = strField("initials", Map.of("pattern", "^[A-Z]{1,4}$"));
        FieldOutput raw = FieldOutput.extracted("mk", "high",
                List.of(new FieldOutput.Provenance("Mrs M.K.", 0, 8)));
        FieldOutput r = validator.validate(field, raw, DOC);
        assertEquals("unknown", r.status());
        assertTrue(r.note().contains("pattern"));
    }

    @Test
    void integer_out_of_range_becomes_unknown() {
        FieldOutput raw = FieldOutput.extracted(200, "high",
                List.of(new FieldOutput.Provenance("Mrs", 0, 3)));
        FieldOutput r = validator.validate(intField("age", 0, 120), raw, DOC);
        assertEquals("unknown", r.status());
        assertTrue(r.note().contains("max"));
    }

    @Test
    void coded_value_not_in_options_becomes_unknown() {
        FieldOutput raw = FieldOutput.extracted("m", "high",
                List.of(new FieldOutput.Provenance("Mrs", 0, 3)));
        FieldOutput r = validator.validate(codedField("sex", "male", "female"), raw, DOC);
        assertEquals("unknown", r.status());
        assertTrue(r.note().contains("allowed options"));
    }

    @Test
    void valid_coded_value_passes() {
        FieldOutput raw = FieldOutput.extracted("female", "high",
                List.of(new FieldOutput.Provenance("Mrs", 0, 3)));
        FieldOutput r = validator.validate(codedField("sex", "male", "female"), raw, DOC);
        assertEquals("extracted", r.status());
    }

    @Test
    void wrong_positions_get_auto_corrected_when_quote_is_in_the_doc() {
        // Model got the positions wrong, but the quote "Mrs M.K." does exist
        // in the document — validator should find it and fix the offsets.
        FieldOutput raw = FieldOutput.extracted("MK", "high",
                List.of(new FieldOutput.Provenance("Mrs M.K.", 99, 107)));
        FieldOutput r = validator.validate(strField("x", null), raw, DOC);
        assertEquals("extracted", r.status());
        assertEquals(0, r.provenance().get(0).start());
        assertEquals(8, r.provenance().get(0).end());
    }

    @Test
    void quote_not_in_doc_becomes_unknown() {
        FieldOutput raw = FieldOutput.extracted("XX", "high",
                List.of(new FieldOutput.Provenance("something that is not there", 0, 10)));
        FieldOutput r = validator.validate(strField("x", null), raw, DOC);
        assertEquals("unknown", r.status());
        assertTrue(r.note().contains("not found"));
    }

    @Test
    void provenance_matches_with_whitespace_and_case_tolerance() {
        FieldOutput raw = FieldOutput.extracted("amoxicillin", "high",
                List.of(new FieldOutput.Provenance("AMOXICILLIN", 24, 35)));
        FieldOutput r = validator.validate(strField("drug", null), raw, DOC);
        assertEquals("extracted", r.status());
    }
}
