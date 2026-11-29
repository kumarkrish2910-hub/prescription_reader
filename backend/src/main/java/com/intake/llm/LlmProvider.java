package com.intake.llm;

/**
 * One method. Hides which AI we use behind a swap-via-config interface.
 *
 * Implementations:
 *   - ReplayProvider   : reads from fixtures/, needs no key
 *   - GeminiProvider   : real HTTP call (add later when a key is available)
 */
public interface LlmProvider {

    /** Send a prompt, get a response. */
    LlmResponse ask(String docId, String prompt);

    /** Human-readable name like "gemini/gemini-2.0-flash" or "replay". */
    String name();
}
