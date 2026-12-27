package io.github.logeshlodi.apiframework.protocols;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;

import java.util.Map;

import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.live.PublicApis;
import io.restassured.http.ContentType;

/**
 * Live twin of {@link GraphQlTest}: queries, variables and errors against the public Countries
 * GraphQL API (https://countries.trevorblades.com).
 *
 * <p>Added December 2026. As in the local twin: every call is a POST of {@code {"query", "variables"}},
 * and errors come back with HTTP 200, so the test checks the {@code errors} array. An unknown id
 * is not an error at all: GraphQL simply returns {@code null} for that field.
 * Run with {@code ./mvnw verify -Plive}.
 */
@Test(groups = "live")
public class GraphQlLiveTest {

    private static final String COUNTRY_QUERY = """
            query Country($code: ID!) {
              country(code: $code) { name capital currency languages { code name } }
            }""";

    @Test(groups = "live", description = "Query with variables; assert on the data tree")
    public void queryWithVariables() {
        given().baseUri(PublicApis.COUNTRIES_GRAPHQL).contentType(ContentType.JSON)
                .body(Map.of("query", COUNTRY_QUERY, "variables", Map.of("code", "IN")))
        .when()
                .post("/")
        .then()
                .statusCode(200)
                .body("errors", nullValue())
                .body("data.country.name", equalTo("India"))
                .body("data.country.currency", equalTo("INR"))
                .body("data.country.capital", equalTo("New Delhi"))
                .body("data.country.languages.name", hasItem("Hindi"));
    }

    @Test(groups = "live", description = "GraphQL errors arrive with HTTP 200: check the errors array")
    public void errorsComeBackWith200() {
        given().baseUri(PublicApis.COUNTRIES_GRAPHQL).contentType(ContentType.JSON)
                .body(Map.of("query", "{ countryy }"))
        .when()
                .post("/")
        .then()
                .statusCode(200)
                .body("data", nullValue())
                .body("errors", hasSize(1))
                .body("errors[0].extensions.code", equalTo("GRAPHQL_VALIDATION_FAILED"));
    }

    @Test(groups = "live", description = "An unknown id is not an error: the field is simply null")
    public void unknownIdGivesNullData() {
        given().baseUri(PublicApis.COUNTRIES_GRAPHQL).contentType(ContentType.JSON)
                .body(Map.of("query", COUNTRY_QUERY, "variables", Map.of("code", "ZZ")))
        .when()
                .post("/")
        .then()
                .statusCode(200)
                .body("errors", nullValue())
                .body("data.country", nullValue());
    }
}
