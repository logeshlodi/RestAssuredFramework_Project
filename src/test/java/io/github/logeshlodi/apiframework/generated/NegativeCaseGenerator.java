package io.github.logeshlodi.apiframework.generated;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;
import tools.jackson.dataformat.yaml.YAMLMapper;

/**
 * Module 13e: generates negative test cases from an OpenAPI schema.
 *
 * <p>Start from the schema's valid {@code example}, then break exactly one rule per case:
 * drop a required field, send null, send the wrong JSON type, go one step past
 * {@code minimum}/{@code maximum}/{@code minLength}/{@code maxLength}, break a
 * {@code pattern} or {@code enum}, add a field when {@code additionalProperties: false}.
 * Changing one thing at a time means a failing case points at exactly one rule.
 *
 * <p>This is the deterministic half of AI-assisted test design: rules a machine can apply
 * every time, from the spec. An LLM is useful for the other half (business cases the
 * schema cannot express, such as "a card that fails the Luhn check"); see
 * {@code docs/quality-and-reporting.md}.
 */
public final class NegativeCaseGenerator {

    /** One generated request: a readable name, the rule it breaks, and the JSON body. */
    public record NegativeCase(String name, String rule, String body) {
        @Override
        public String toString() {
            return name;
        }
    }

    private static final JsonMapper JSON = JsonMapper.builder().build();

    private NegativeCaseGenerator() {
    }

    /** Reads {@code #/components/schemas/<schemaName>} from a classpath YAML file and generates cases. */
    public static List<NegativeCase> fromSpec(String classpathYaml, String schemaName) {
        try (InputStream in = NegativeCaseGenerator.class.getClassLoader().getResourceAsStream(classpathYaml)) {
            if (in == null) {
                throw new IllegalArgumentException("Not on the classpath: " + classpathYaml);
            }
            JsonNode schema = YAMLMapper.builder().build().readTree(in).at("/components/schemas/" + schemaName);
            if (schema.isMissingNode()) {
                throw new IllegalArgumentException("No schema " + schemaName + " in " + classpathYaml);
            }
            return generate(schema);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    static List<NegativeCase> generate(JsonNode schema) {
        ObjectNode example = (ObjectNode) schema.required("example");
        List<NegativeCase> cases = new ArrayList<>();

        for (JsonNode required : schema.path("required")) {
            String field = required.asString();
            cases.add(build("missing " + field, "required", example, body -> body.remove(field)));
            cases.add(build(field + " is null", "required", example, body -> body.putNull(field)));
        }

        for (Map.Entry<String, JsonNode> property : schema.path("properties").properties()) {
            String field = property.getKey();
            JsonNode rules = property.getValue();
            String type = rules.path("type").asString();

            switch (type) {
                case "string" -> cases.add(build(field + " is a number", "type: string", example, body -> body.put(field, 12345)));
                case "integer", "number" -> cases.add(build(field + " is text", "type: " + type, example, body -> body.put(field, "abc")));
                case "boolean" -> cases.add(build(field + " is text", "type: boolean", example, body -> body.put(field, "yes")));
                default -> { /* objects and arrays: no type case in this small generator */ }
            }
            if (rules.has("minimum")) {
                long below = rules.get("minimum").asLong() - 1;
                cases.add(build(field + " = " + below + " (below minimum)", "minimum", example, body -> body.put(field, below)));
            }
            if (rules.has("maximum")) {
                long above = rules.get("maximum").asLong() + 1;
                cases.add(build(field + " = " + above + " (above maximum)", "maximum", example, body -> body.put(field, above)));
            }
            if (rules.has("minLength") && rules.get("minLength").asInt() > 0) {
                String tooShort = "x".repeat(rules.get("minLength").asInt() - 1);
                cases.add(build(field + " shorter than minLength", "minLength", example, body -> body.put(field, tooShort)));
            }
            if (rules.has("maxLength")) {
                String tooLong = "x".repeat(rules.get("maxLength").asInt() + 1);
                cases.add(build(field + " longer than maxLength", "maxLength", example, body -> body.put(field, tooLong)));
            }
            if (rules.has("pattern")) {
                cases.add(build(field + " breaks pattern " + rules.get("pattern").asString(), "pattern", example,
                        body -> body.put(field, "#!")));
            }
            if (rules.has("enum")) {
                cases.add(build(field + " not in enum", "enum", example, body -> body.put(field, "NOT_IN_ENUM")));
            }
        }

        if (schema.path("additionalProperties").isBoolean() && !schema.get("additionalProperties").asBoolean()) {
            cases.add(build("unknown field added", "additionalProperties: false", example, body -> body.put("unexpected", "x")));
        }
        return cases;
    }

    private interface Mutation {
        void apply(ObjectNode body);
    }

    private static NegativeCase build(String name, String rule, ObjectNode example, Mutation mutation) {
        ObjectNode body = example.deepCopy();
        mutation.apply(body);
        return new NegativeCase(name, rule, JSON.writeValueAsString(body));
    }
}
