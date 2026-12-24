package com.kakum.lodge.apitests;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import org.hamcrest.Matcher;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchema;

/** Matches a response body against a schema in the API's OpenAPI spec (src/test/resources/openapi.yaml). */
final class Contract {

    private static final ObjectMapper JSON = new ObjectMapper();

    private Contract() {}

    static Matcher<?> schema(String name) {
        ObjectNode root = JSON.createObjectNode();
        root.put("$ref", "#/components/schemas/" + name);
        return build(root);
    }

    static Matcher<?> listOf(String name) {
        ObjectNode root = JSON.createObjectNode();
        root.put("type", "array");
        root.putObject("items").put("$ref", "#/components/schemas/" + name);
        return build(root);
    }

    private static Matcher<?> build(ObjectNode root) {
        String schemaName = root.get("$ref") != null
                ? root.get("$ref").asText()
                : "array";
        try (InputStream spec = Contract.class.getResourceAsStream("/openapi.yaml")) {
            root.set("components", new ObjectMapper(new YAMLFactory()).readTree(spec).get("components"));
            return matchesJsonSchema(JSON.writeValueAsString(root));
        } catch (IOException e) {
            throw new UncheckedIOException("Could not load OpenAPI schema " + schemaName, e);
        }
    }
}
