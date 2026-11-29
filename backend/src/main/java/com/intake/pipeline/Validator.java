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

        for (FieldOutput.Provenance p : raw.provenance()) {
            String provError = checkProvenance(p, documentText);
            if (provError != null) return FieldOutput.unknown(provError);
        }

        return raw;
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

    // ---------- provenance check ----------

    private String checkProvenance(FieldOutput.Provenance p, String documentText) {
        if (p.start() < 0 || p.end() > documentText.length() || p.start() >= p.end()) {
            return "provenance positions out of range: " + p.start() + ".." + p.end();
        }
        String actual = documentText.substring(p.start(), p.end());
        if (!normalize(actual).equals(normalize(p.quote()))) {
            return "provenance quote does not match text at [" + p.start() + "," + p.end() + "]";
        }
        return null;
    }

    private String normalize(String s) {
        return s.toLowerCase().replaceAll("\\s+", " ").trim();
    }
}
