package com.intake.pipeline;

import com.intake.catalog.Catalog;
import com.intake.output.FieldOutput;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Checks one field's value against the catalog rules + provenance check.
 *
 * On any failure → returns FieldOutput.unknown(note) explaining why.
 * No silent fallback. The note is what a human reviewer reads.
 */
@Component
public class Validator {

    private static final List<String> VALID_CONFIDENCE = List.of("high", "medium", "low");

    public FieldOutput validate(Catalog.Field field, FieldOutput raw, String documentText) {
        // Honest "no answer" states pass through — no value needed.
        if ("unknown".equals(raw.status())) {
            return FieldOutput.unknown(raw.note());
        }
        if ("conflict".equals(raw.status())) {
            return FieldOutput.conflict(
                    raw.note() == null ? "two or more incompatible values" : raw.note(),
                    raw.provenance());
        }

        // From here on we're validating an "extracted" field.
        if (!"extracted".equals(raw.status())) {
            return FieldOutput.unknown("unknown status: " + raw.status());
        }

        if (raw.value() == null) {
            return FieldOutput.unknown("status=extracted but no value");
        }

        if (!VALID_CONFIDENCE.contains(raw.confidence())) {
            return FieldOutput.unknown("invalid confidence: " + raw.confidence());
        }

        if (raw.provenance() == null || raw.provenance().isEmpty()) {
            return FieldOutput.unknown("extracted value must have provenance");
        }

        String typeError = checkType(field, raw.value());
        if (typeError != null) return FieldOutput.unknown(typeError);

        String ruleError = checkCatalogRules(field, raw.value());
        if (ruleError != null) return FieldOutput.unknown(ruleError);

        // Provenance: validate each quote against the doc. If the stated positions
        // are off (common with LLMs), try to find the quote by content and
        // auto-correct the positions.
        java.util.List<FieldOutput.Provenance> fixed = new java.util.ArrayList<>();
        for (FieldOutput.Provenance p : raw.provenance()) {
            FieldOutput.Provenance resolved = resolveProvenance(p, documentText);
            if (resolved == null) {
                return FieldOutput.unknown(
                        "quote '" + truncate(p.quote(), 40) + "' not found in document");
            }
            fixed.add(resolved);
        }

        // Rebuild with the corrected provenance (may be unchanged).
        return FieldOutput.extracted(raw.value(), raw.confidence(), fixed);
    }

    private static String truncate(String s, int n) {
        return s == null ? "" : (s.length() <= n ? s : s.substring(0, n) + "…");
    }

    // ---------- type check ----------

    private String checkType(Catalog.Field field, Object value) {
        return switch (field.type()) {
            case "string" -> value instanceof String ? null : "expected string";
            case "integer" -> value instanceof Integer || value instanceof Long
                    ? null : "expected integer";
            case "number" -> value instanceof Number ? null : "expected number";
            case "date" -> value instanceof String s && s.matches("\\d{4}-\\d{2}-\\d{2}")
                    ? null : "expected date YYYY-MM-DD";
            case "coded" -> value instanceof String ? null : "expected coded string";
            case "coded_multi" -> value instanceof List<?> ? null : "expected list for coded_multi";
            case "string_list" -> value instanceof List<?> ? null : "expected list for string_list";
            default -> "unknown field type: " + field.type();
        };
    }

    // ---------- catalog rules (pattern, min, max, options) ----------

    private String checkCatalogRules(Catalog.Field field, Object value) {
        Map<String, Object> rules = field.validation();

        if (rules != null) {
            if (value instanceof String s && rules.get("pattern") instanceof String pattern
                    && !Pattern.matches(pattern, s)) {
                return "value '" + s + "' does not match pattern " + pattern;
            }
            if (value instanceof Number n) {
                if (rules.get("min") instanceof Number min && n.doubleValue() < min.doubleValue()) {
                    return "value " + n + " below min " + min;
                }
                if (rules.get("max") instanceof Number max && n.doubleValue() > max.doubleValue()) {
                    return "value " + n + " above max " + max;
                }
            }
        }

        if ("coded".equals(field.type()) && value instanceof String code) {
            if (field.options().stream().noneMatch(o -> o.code().equals(code))) {
                return "value '" + code + "' not in allowed options";
            }
        }

        if ("coded_multi".equals(field.type()) && value instanceof List<?> list) {
            List<String> allowed = field.options().stream().map(Catalog.Option::code).toList();
            for (Object item : list) {
                if (!(item instanceof String s) || !allowed.contains(s)) {
                    return "value '" + item + "' not in allowed options";
                }
            }
        }

        return null;
    }

    // ---------- provenance resolution ----------

    /**
     * Returns the provenance with correct positions. If the stated positions are
     * right, returns the input unchanged. Otherwise searches the document for the
     * quote (case/whitespace-insensitive) and returns the real positions.
     * Returns null if the quote can't be found anywhere.
     */
    private FieldOutput.Provenance resolveProvenance(FieldOutput.Provenance p, String doc) {
        // 1. Trust stated positions if they're inside the doc and match (loosely).
        if (p.start() >= 0 && p.end() <= doc.length() && p.start() < p.end()) {
            String actual = doc.substring(p.start(), p.end());
            if (normalize(actual).equals(normalize(p.quote()))) {
                return p;
            }
        }

        // 2. Otherwise, find the quote in the doc (whitespace-insensitive) and
        //    return provenance with the real positions.
        int[] range = findQuoteInDoc(p.quote(), doc);
        if (range == null) return null;
        return new FieldOutput.Provenance(doc.substring(range[0], range[1]), range[0], range[1]);
    }

    /**
     * Finds a quote in the document ignoring differences in whitespace runs and case.
     * Returns [start, end] in original-doc coordinates, or null if not found.
     */
    private int[] findQuoteInDoc(String quote, String doc) {
        if (quote == null || quote.isBlank()) return null;
        String[] needleWords = quote.toLowerCase().trim().split("\\s+");
        if (needleWords.length == 0) return null;

        // Build a lowercase version of the doc keeping original index map.
        String docLower = doc.toLowerCase();

        // Try plain indexOf for the full quote first (fast path).
        int direct = docLower.indexOf(quote.toLowerCase());
        if (direct >= 0) return new int[] { direct, direct + quote.length() };

        // Whitespace-tolerant scan: walk doc, try to match word sequence.
        int from = 0;
        while (from < doc.length()) {
            int firstPos = docLower.indexOf(needleWords[0], from);
            if (firstPos < 0) return null;

            int cursor = firstPos + needleWords[0].length();
            boolean match = true;
            for (int i = 1; i < needleWords.length; i++) {
                while (cursor < doc.length() && Character.isWhitespace(doc.charAt(cursor))) cursor++;
                if (!docLower.startsWith(needleWords[i], cursor)) {
                    match = false;
                    break;
                }
                cursor += needleWords[i].length();
            }
            if (match) {
                return new int[] { firstPos, cursor };
            }
            from = firstPos + 1;
        }
        return null;
    }

    private String normalize(String s) {
        return s.toLowerCase().replaceAll("\\s+", " ").trim();
    }
}
