package io.github.logeshlodi.apiframework.designpatterns;

import static io.restassured.RestAssured.given;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.framework.auth.BearerTokenAuth;
import io.github.logeshlodi.apiframework.framework.auth.NoAuth;
import io.github.logeshlodi.apiframework.framework.client.ApiRequest;
import io.github.logeshlodi.apiframework.framework.filters.CorrelationIdFilter;
import io.github.logeshlodi.apiframework.framework.spec.SpecFactory;
import io.github.logeshlodi.apiframework.live.PublicApis;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

/**
 * Live twin of {@link FluentRequestTest}: the Fluent Builder ({@link ApiRequest}) and the
 * correlation-id filter chain against Postman Echo, which echoes the query and headers it
 * received, and httpbin.org's Bearer check.
 *
 * <p>Added December 2026. Run with {@code ./mvnw verify -Plive}.
 */
@Test(groups = "live")
public class FluentRequestLiveTest {

    private static RequestSpecification echo() {
        return SpecFactory.requestSpec(PublicApis.POSTMAN_ECHO, new NoAuth());
    }

    @Test(groups = "live", description = "Fluent builder: optional parts are simply left out")
    public void fluentGet() {
        Response response = ApiRequest.on(echo())
                .path("/get")
                .query("include", "roles")
                .expectStatus(200)
                .get();
        assertEquals(response.jsonPath().getString("args.include"), "roles");
    }

    @Test(groups = "live", description = "Strategies plug into the builder too")
    public void fluentWithAuth() {
        ApiRequest.on(SpecFactory.requestSpec(PublicApis.HTTPBIN, new NoAuth()))
                .path("/bearer")
                .auth(new BearerTokenAuth("demo-token"))
                .expectStatus(200)
                .get();
    }

    @Test(groups = "live", description = "Chain of Responsibility: the filter added a correlation id to the request")
    public void correlationIdFilterAddsHeader() {
        String sent = given().spec(echo()).when().get("/headers").then().statusCode(200)
                .extract().path("headers.'x-correlation-id'");
        assertTrue(sent.startsWith("ra-"), sent);
    }

    @Test(groups = "live", description = "A header set by the test is kept; the filter only fills in a missing one")
    public void explicitCorrelationIdIsKept() {
        String sent = ApiRequest.on(echo())
                .path("/headers")
                .header(CorrelationIdFilter.HEADER, "ticket-1234")
                .get()
                .jsonPath().getString("headers.'x-correlation-id'");
        assertEquals(sent, "ticket-1234");
    }
}
