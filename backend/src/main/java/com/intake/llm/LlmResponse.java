package com.intake.llm;

/** What the LLM gave back — plus the model name for provenance in the output. */
public record LlmResponse(String text, String model) {}
