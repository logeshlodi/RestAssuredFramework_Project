package io.github.logeshlodi.apiframework.basics;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.emptyString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.live.PublicApis;
import io.restassured.http.ContentType;
import io.restassured.response.Response;

/**
 * Live twin of {@link HttpVerbsTest}: the same HTTP-verb lessons against JSONPlaceholder,
 * a free fake REST API (https://jsonplaceholder.typicode.com).
 *
 * <p>Added December 2026 so every lesson also runs on a real public API; the local twin
 * stays as the fast, offline CI check. JSONPlaceholder fakes writes: PUT, PATCH and DELETE
 * answer as a real API would, but nothing is stored, so the tests can run any number of times.
 * Run with {@code ./mvnw verify -Plive}.
 */
@Test(groups = "live")
public class HttpVerbsLiveTest {

    private static final String API = PublicApis.JSON_PLACEHOLDER;

    @Test(groups = "live", description = "GET with given/when/then: the BDD-style Rest Assured DSL")
    public void getWithGivenWhenThen() {
        given().baseUri(API).accept(ContentType.JSON)
        .when()
                .get("/posts/{id}", 1)
        .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("id", equalTo(1))
                .body("userId", equalTo(1))
                .body("title", notNullValue());
    }

    @Test(groups = "live", description = "Extract the whole Response when you need several values or custom logic")
    public void extractResponseParts() {
        Response response = given().baseUri(API).when().get("/posts/1");

        assertEquals(response.getStatusCode(), 200);
        // HTTP/1.1 or HTTP/2, depending on what the client and server agree on.
        assertTrue(response.getStatusLine().contains("200"), response.getStatusLine());
        assertTrue(response.getHeader("Content-Type").startsWith("application/json"), response.getHeader("Content-Type"));
        assertEquals(response.jsonPath().getInt("userId"), 1);
        System.out.println("GET /posts/1 took " + response.getTime() + " ms");
    }

    @Test(groups = "live", description = "PUT replaces the whole resource")
    public void putReplacesTheResource() {
        given().baseUri(API).contentType(ContentType.JSON)
                .body("{\"id\":1,\"userId\":1,\"title\":\"Rest Assured\",\"body\":\"PUT sends the whole resource\"}")
        .when()
                .put("/posts/{id}", 1)
        .then()
                .statusCode(200)
                .body("title", equalTo("Rest Assured"))
                .body("body", equalTo("PUT sends the whole resource"));
    }

    @Test(groups = "live", description = "PATCH changes only the fields you send; PUT replaces the whole resource")
    public void patchIsAPartialUpdate() {
        given().baseUri(API).contentType(ContentType.JSON)
                .body("{\"title\":\"QA Engineer\"}")
        .when()
                .patch("/posts/{id}", 1)
        .then()
                .statusCode(200)
                .body("title", equalTo("QA Engineer"))
                .body("userId", equalTo(1))      // untouched fields stay as they were
                .body("body", notNullValue());
    }

    @Test(groups = "live", description = "DELETE answers 200 with an empty JSON object")
    public void deleteRemovesTheResource() {
        given().baseUri(API)
        .when()
                .delete("/posts/{id}", 1)
        .then()
                .statusCode(200)
                .body(equalTo("{}"));
    }

    @Test(groups = "live", description = "HEAD returns the same headers as GET but no body")
    public void headReturnsHeadersOnly() {
        given().baseUri(API)
        .when()
                .head("/users/1")
        .then()
                .statusCode(200)
                .header("Content-Type", containsString("application/json"))
                .body(emptyString());
    }

    @Test(groups = "live", description = "OPTIONS (a CORS preflight) tells a client which methods a resource allows")
    public void optionsListsAllowedMethods() {
        // A real API answers OPTIONS with CORS headers rather than "Allow" (the local fixture uses Allow).
        given().baseUri(API)
        .when()
                .options("/posts")
        .then()
                .statusCode(204)
                .header("Access-Control-Allow-Methods", containsString("PATCH"));
    }

    @Test(groups = "live", description = "Unknown routes return 404")
    public void unknownRouteReturns404() {
        given().baseUri(API)
        .when()
                .get("/does-not-exist")
        .then()
                .statusCode(404)
                .body(equalTo("{}"));
    }
}
