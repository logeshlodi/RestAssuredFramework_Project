package io.github.logeshlodi.apiframework.basics;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.emptyString;
import static org.testng.Assert.assertEquals;

import java.io.IOException;

import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.support.LearningApiFixture;
import io.restassured.http.ContentType;
import io.restassured.response.Response;

/**
 * Module 2: every HTTP method plus the parts of a response.
 *
 * <p>Interview favourites covered here: PUT vs PATCH, idempotency, HEAD vs GET,
 * what OPTIONS is for, and given/when/then versus extracting a {@link Response}.
 */
public class HttpVerbsTest {

    private final LearningApiFixture api = new LearningApiFixture();

    @BeforeClass
    public void start() throws IOException {
        api.start();
    }

    @AfterClass(alwaysRun = true)
    public void stop() {
        api.close();
    }

    @Test(description = "GET with given/when/then: the BDD-style Rest Assured DSL")
    public void getWithGivenWhenThen() {
        given().baseUri(api.baseUrl()).accept(ContentType.JSON)
        .when()
                .get("/friends/{id}", "999")
        .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("firstName", equalTo("Arshbir"));
    }

    @Test(description = "Extract the whole Response when you need several values or custom logic")
    public void extractResponseParts() {
        Response response = given().baseUri(api.baseUrl()).when().get("/friends/999");

        assertEquals(response.getStatusCode(), 200);
        assertEquals(response.getStatusLine(), "HTTP/1.1 200 OK");
        assertEquals(response.getHeader("X-Correlation-Id"), "learning-fixture-001");
        assertEquals(response.jsonPath().getString("lastName"), "Singh");
        // getTime() is the round-trip time in milliseconds; useful for logging and simple guards.
        System.out.println("GET /friends/999 took " + response.getTime() + " ms");
    }

    @Test(description = "PATCH changes only the fields you send; PUT replaces the whole resource")
    public void patchIsAPartialUpdate() {
        given().baseUri(api.baseUrl())
                .contentType(ContentType.JSON)
                .body("{\"profession\":\"QA Engineer\"}")
        .when()
                .patch("/friends/{id}", "999")
        .then()
                .statusCode(200)
                .body("profession", equalTo("QA Engineer"))
                .body("firstName", equalTo("Arshbir")); // untouched fields stay as they were
    }

    @Test(description = "HEAD returns the same headers as GET but no body")
    public void headReturnsHeadersOnly() {
        given().baseUri(api.baseUrl())
        .when()
                .head("/users/42")
        .then()
                .statusCode(200)
                .header("Content-Type", containsString("application/json"))
                .body(emptyString());
    }

    @Test(description = "OPTIONS tells a client which methods a resource allows (used by CORS preflight)")
    public void optionsListsAllowedMethods() {
        given().baseUri(api.baseUrl())
        .when()
                .options("/users")
        .then()
                .statusCode(204)
                .header("Allow", equalTo("GET, HEAD, OPTIONS"));
    }

    @Test(description = "Unknown routes return 404 with an error body")
    public void unknownRouteReturns404() {
        given().baseUri(api.baseUrl())
        .when()
                .get("/does-not-exist")
        .then()
                .statusCode(404)
                .body("error", equalTo("ROUTE_NOT_FOUND"));
    }
}
