package io.github.logeshlodi.apiframework.contract;

import java.util.List;

import com.networknt.schema.Schema;
import com.networknt.schema.SchemaLocation;
import com.networknt.schema.SchemaRegistry;
import com.networknt.schema.SpecificationVersion;

import tools.jackson.databind.json.JsonMapper;

/**
 * Validates JSON against a schema defined in an OpenAPI file, so the OpenAPI document is
 * the single source of truth for both documentation and tests.
 *
 * <p>It uses the networknt JSON Schema validator that Rest Assured 7's json-schema-validator
 * module already brings in, and points it at {@code #/components/schemas/<name>} inside the
 * YAML file with a JSON Pointer.
 *
 * <p>Note: full request/response OpenAPI filters (for example Atlassian's
 * openapi-request-validator-restassured 3.0.0) currently need networknt 2.x, which clashes
 * with the 3.x that Rest Assured 7 uses, so this lighter approach is used instead.
 */
public final class OpenApiSchemas {

    private static final String SPEC = "classpath:openapi/learning-api.yaml";
    private static final SchemaRegistry REGISTRY = SchemaRegistry.withDefaultDialect(SpecificationVersion.DRAFT_2020_12);
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private OpenApiSchemas() {
    }

    /** Returns the validation errors, or an empty list when {@code json} matches the named schema. */
    public static List<String> errors(String schemaName, String json) {
        return errors(SPEC, schemaName, json);
    }

    /**
     * The same check against another OpenAPI file on the classpath, for example
     * {@code "classpath:openapi/jsonplaceholder.yaml"} (used by the live twin, December 2026).
     */
    public static List<String> errors(String spec, String schemaName, String json) {
        Schema schema = REGISTRY.getSchema(SchemaLocation.of(spec + "#/components/schemas/" + schemaName));
        return schema.validate(JSON.readTree(json)).stream().map(Object::toString).toList();
    }
}
