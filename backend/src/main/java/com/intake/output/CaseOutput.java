package com.intake.output;

import java.util.Map;

public record CaseOutput(
        int caseIndex,
        String label,
        Map<String, FieldOutput> fields
) {}
