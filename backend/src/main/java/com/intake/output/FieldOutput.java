package com.intake.output;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/**
 * One field's result in the final output.
 * Nulls are hidden from JSON so the shape matches the schema.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record FieldOutput(
        String status,            // "extracted" | "unknown" | "conflict"
        Object value,             // only when status == "extracted"
        String confidence,        // only when status == "extracted"
        List<Provenance> provenance,
        String note
) {
    public static FieldOutput extracted(Object value, String confidence, List<Provenance> prov) {
        return new FieldOutput("extracted", value, confidence, prov, null);
    }

    public static FieldOutput unknown(String note) {
        return new FieldOutput("unknown", null, null, null, note);
    }

    public static FieldOutput conflict(String note, List<Provenance> prov) {
        return new FieldOutput("conflict", null, null, prov, note);
    }

    public record Provenance(String quote, int start, int end) {}
}
