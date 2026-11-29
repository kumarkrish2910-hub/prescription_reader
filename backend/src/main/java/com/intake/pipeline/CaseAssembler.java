package com.intake.pipeline;

import com.intake.catalog.Catalog;
import com.intake.output.CaseOutput;
import com.intake.output.FieldOutput;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * For each parsed case:
 *   1. Run every catalog field through the validator (missing ones become "unknown").
 *   2. Check the 4 minimum elements (patient / reporter / drug / event) — if any is missing,
 *      drop the case and add a flag saying why.
 */
@Component
public class CaseAssembler {

    private final Validator validator;

    public CaseAssembler(Validator validator) {
        this.validator = validator;
    }

    public Result assemble(Catalog catalog, List<ResponseParser.ParsedCase> parsedCases, String documentText) {
        List<CaseOutput> outCases = new ArrayList<>();
        List<String> flags = new ArrayList<>();

        for (ResponseParser.ParsedCase pc : parsedCases) {
            Map<String, FieldOutput> fields = new LinkedHashMap<>();
            for (Catalog.Field f : catalog.fields()) {
                FieldOutput raw = pc.fields().getOrDefault(f.id(), FieldOutput.unknown("not in model response"));
                fields.put(f.id(), validator.validate(f, raw, documentText));
            }

            String missing = missingMinimumElement(fields);
            if (missing != null) {
                flags.add(missing);
                continue;
            }

            outCases.add(new CaseOutput(pc.caseIndex(), pc.label(), fields));
        }

        return new Result(outCases, flags);
    }

    /** Returns a flag name if a required element is missing, else null. */
    private String missingMinimumElement(Map<String, FieldOutput> fields) {
        boolean hasPatient =
                isExtracted(fields.get("patient_initials"))
                        || isExtracted(fields.get("patient_age_years"))
                        || isExtracted(fields.get("patient_sex"));
        if (!hasPatient) return "no_patient";

        if (!isExtracted(fields.get("reporter_type"))) return "no_reporter";
        if (!isExtracted(fields.get("suspect_drug_name"))) return "no_suspect_drug";

        FieldOutput events = fields.get("event_terms");
        if (!isExtracted(events) || (events.value() instanceof List<?> l && l.isEmpty())) {
            return "no_adverse_event";
        }
        return null;
    }

    private boolean isExtracted(FieldOutput f) {
        return f != null && "extracted".equals(f.status()) && f.value() != null;
    }

    public record Result(List<CaseOutput> cases, List<String> flags) {}
}
