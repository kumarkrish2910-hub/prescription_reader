package com.intake.output;

import java.util.List;

/** Serialized using SNAKE_CASE naming — see OutputWriter. */
public record DocumentOutput(
        String documentId,
        String catalogVersion,
        String model,
        List<String> flags,
        List<CaseOutput> cases
) {}
