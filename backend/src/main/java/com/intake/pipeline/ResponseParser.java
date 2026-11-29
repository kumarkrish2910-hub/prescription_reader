package com.intake.pipeline;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.intake.output.FieldOutput;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Parses the LLM's raw JSON text into our in-memory shape.
 * Expects: { "flags": [...], "cases": [ { case_index, label, fields: { id: {status, value, ...} } } ] }
 *
 * Doesn't throw on missing bits — just puts them as empty defaults.
 * Real validation happens later in Validator.
 */
@Component
public class ResponseParser {

    private final ObjectMapper mapper = new ObjectMapper();

    public ParsedResponse parse(String rawJson) {
        try {
            JsonNode root = mapper.readTree(stripFences(rawJson));

            List<String> flags = new ArrayList<>();
            root.path("flags").forEach(n -> flags.add(n.asText()));

            List<ParsedCase> cases = new ArrayList<>();
            int idx = 0;
            for (JsonNode c : root.path("cases")) {
                int caseIndex = c.path("case_index").asInt(idx++);
                String label = c.path("label").asText("Case " + (caseIndex + 1));

                Map<String, FieldOutput> fields = new LinkedHashMap<>();
                JsonNode fieldsNode = c.path("fields");
                Iterator<Map.Entry<String, JsonNode>> it = fieldsNode.fields();
                while (it.hasNext()) {
                    Map.Entry<String, JsonNode> e = it.next();
                    fields.put(e.getKey(), toField(e.getValue()));
                }

                cases.add(new ParsedCase(caseIndex, label, fields));
            }

            return new ParsedResponse(flags, cases);
        } catch (Exception e) {
            return new ParsedResponse(List.of("parse_failed"), List.of());
        }
    }

    private FieldOutput toField(JsonNode node) {
        String status = node.path("status").asText("unknown");
        if ("unknown".equals(status)) {
            return FieldOutput.unknown(node.path("note").asText(null));
        }
        if ("conflict".equals(status)) {
            return FieldOutput.conflict(
                    node.path("note").asText("conflict"),
                    readProvenance(node.path("provenance")));
        }
        Object value = jsonToJava(node.path("value"));
        String confidence = node.path("confidence").asText(null);
        return FieldOutput.extracted(value, confidence, readProvenance(node.path("provenance")));
    }

    private List<FieldOutput.Provenance> readProvenance(JsonNode node) {
        List<FieldOutput.Provenance> out = new ArrayList<>();
        for (JsonNode p : node) {
            out.add(new FieldOutput.Provenance(
                    p.path("quote").asText(),
                    p.path("start").asInt(),
                    p.path("end").asInt()));
        }
        return out;
    }

    private Object jsonToJava(JsonNode node) {
        if (node.isMissingNode() || node.isNull()) return null;
        if (node.isInt() || node.isLong()) return node.asInt();
        if (node.isDouble() || node.isFloat()) return node.asDouble();
        if (node.isNumber()) return node.numberValue();
        if (node.isBoolean()) return node.asBoolean();
        if (node.isArray()) {
            List<Object> list = new ArrayList<>();
            node.forEach(n -> list.add(jsonToJava(n)));
            return list;
        }
        return node.asText();
    }

    /** Some models wrap JSON in ```json ... ``` — strip that if present. */
    private String stripFences(String s) {
        String t = s.trim();
        if (t.startsWith("```")) {
            t = t.replaceFirst("^```[a-zA-Z]*\\s*", "");
            if (t.endsWith("```")) t = t.substring(0, t.length() - 3);
        }
        return t.trim();
    }

    public record ParsedResponse(List<String> flags, List<ParsedCase> cases) {}
    public record ParsedCase(int caseIndex, String label, Map<String, FieldOutput> fields) {}
}
