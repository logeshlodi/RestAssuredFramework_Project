package Org.Testing.Cucumber;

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
 */
public class ScenarioContext {

    private Response response;

    public RequestSpecification request() {
        return RestAssured.given().baseUri(LocalApiHooks.baseUrl()).accept(ContentType.JSON);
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
