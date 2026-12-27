package io.github.logeshlodi.apiframework.cucumber;

import java.util.HashMap;
import java.util.Map;

import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

/**
 * <b>Dependency injection</b> with PicoContainer (cucumber-picocontainer).
 *
 * <p>Several step-definition classes need the same last response. Instead of a static
 * field (shared across scenarios and threads, a common source of flaky tests), each
 * step class asks for a {@code ScenarioContext} in its constructor. PicoContainer creates
 * ONE context per scenario and injects that same object into every step class, then
 * throws it away when the scenario ends.
 *
 * <p>Live scenarios (tag {@code @live}, December 2026) start with "Given the public practice API ...",
 * which points this context at a real public API instead of the local fixture.
 */
public class ScenarioContext {

    private final Map<String, Object> values = new HashMap<>();
    private Response response;
    private String baseUrl;
    private String accept;

    public RequestSpecification request() {
        if (baseUrl == null) {
            return RestAssured.given().baseUri(LocalApiHooks.baseUrl()).accept(ContentType.JSON);
        }
        return RestAssured.given().baseUri(baseUrl).accept(accept);
    }

    /** Sends this scenario's requests to a public API; {@code acceptHeader} is sent exactly as given. */
    public void usePublicApi(String publicBaseUrl, String acceptHeader) {
        this.baseUrl = publicBaseUrl;
        this.accept = acceptHeader;
    }

    /** Remembers a value (an id, a token) for a later step of the same scenario. */
    public void remember(String key, Object value) {
        values.put(key, value);
    }

    @SuppressWarnings("unchecked")
    public <T> T recall(String key) {
        Object value = values.get(key);
        if (value == null) {
            throw new IllegalStateException("No value remembered as '" + key + "' in this scenario.");
        }
        return (T) value;
    }

    public Response response() {
        if (response == null) {
            throw new IllegalStateException("No request has been sent in this scenario yet.");
        }
        return response;
    }

    public void response(Response response) {
        this.response = response;
    }
}
