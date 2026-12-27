package io.github.logeshlodi.apiframework.designpatterns;

import static io.restassured.RestAssured.given;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.framework.auth.BearerTokenAuth;
import io.github.logeshlodi.apiframework.framework.base.BaseApiTest;
import io.github.logeshlodi.apiframework.framework.client.ApiRequest;
import io.github.logeshlodi.apiframework.framework.filters.CorrelationIdFilter;
import io.restassured.response.Response;

/** Fluent Builder and the filter chain (docs/design-patterns.md, sections 5 and 8). */
public class FluentRequestTest extends BaseApiTest {

    @Test(description = "Fluent builder: optional parts are simply left out")
    public void fluentGet() {
        Response response = ApiRequest.on(spec)
                .path("/users/{id}").pathParam("id", "42")
                .query("include", "roles")
                .expectStatus(200)
                .get();

        assertEquals(response.jsonPath().getString("query"), "include=roles");
    }

    @Test(description = "Strategies plug into the builder too")
    public void fluentWithAuth() {
        ApiRequest.on(spec)
                .path("/secure/bearer")
                .auth(new BearerTokenAuth("demo-token"))
                .expectStatus(200)
                .get();
    }

    @Test(description = "Chain of Responsibility: the filter added a correlation id to the request")
    public void correlationIdFilterAddsHeader() {
        String sent = given().spec(spec).when().get("/debug/headers").then().statusCode(200)
                .extract().path("correlationId");
        assertTrue(sent.startsWith("ra-"), sent);
    }

    @Test(description = "A header set by the test is kept; the filter only fills in a missing one")
    public void explicitCorrelationIdIsKept() {
        String sent = ApiRequest.on(spec)
                .path("/debug/headers")
                .header(CorrelationIdFilter.HEADER, "ticket-1234")
                .get()
                .jsonPath().getString("correlationId");
        assertEquals(sent, "ticket-1234");
    }
}
