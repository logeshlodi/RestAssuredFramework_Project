package io.github.logeshlodi.apiframework.protocols;

import static com.github.tomakehurst.wiremock.client.WireMock.containing;
import static com.github.tomakehurst.wiremock.client.WireMock.equalTo;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;

import java.util.Map;

import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;

import io.restassured.http.ContentType;

/**
 * Module 11f: GraphQL over HTTP with Rest Assured.
 *
 * <p>Every GraphQL call is a POST to one endpoint with {@code {"query": ..., "variables": ...}}.
 * The big difference from REST: errors usually come back with HTTP 200, so a test must
 * always check the {@code errors} array, not only the status code.
 */
public class GraphQlTest {

    private static final String ACCOUNT_QUERY = """
            query Account($id: ID!) {
              account(id: $id) { id currency balance cards { last4 network } }
            }""";

    private WireMockServer wireMock;

    @BeforeClass
    public void start() {
        wireMock = new WireMockServer(options().dynamicPort());
        wireMock.start();
        wireMock.stubFor(WireMock.post(urlEqualTo("/graphql"))
                .withRequestBody(matchingJsonPath("$.query", containing("account(id: $id)")))
                .withRequestBody(matchingJsonPath("$.variables.id", equalTo("ACC-1")))
                .willReturn(okJson("""
                        {"data":{"account":{"id":"ACC-1","currency":"INR","balance":2500.75,
                          "cards":[{"last4":"4242","network":"VISA"},{"last4":"1881","network":"RUPAY"}]}}}""")));
        wireMock.stubFor(WireMock.post(urlEqualTo("/graphql"))
                .withRequestBody(matchingJsonPath("$.variables.id", equalTo("NOPE")))
                .willReturn(okJson("""
                        {"data":{"account":null},
                         "errors":[{"message":"Account NOPE not found","path":["account"],"extensions":{"code":"NOT_FOUND"}}]}""")));
    }

    @AfterClass(alwaysRun = true)
    public void stop() {
        wireMock.stop();
    }

    @Test(description = "Query with variables; assert on the data tree")
    public void queryWithVariables() {
        given().baseUri(wireMock.baseUrl()).contentType(ContentType.JSON)
                .body(Map.of("query", ACCOUNT_QUERY, "variables", Map.of("id", "ACC-1")))
        .when()
                .post("/graphql")
        .then()
                .statusCode(200)
                .body("errors", nullValue())
                .body("data.account.currency", org.hamcrest.Matchers.equalTo("INR"))
                .body("data.account.cards", hasSize(2))
                .body("data.account.cards.find { it.network == 'RUPAY' }.last4", org.hamcrest.Matchers.equalTo("1881"));
    }

    @Test(description = "GraphQL errors arrive with HTTP 200: check the errors array")
    public void errorsComeBackWith200() {
        given().baseUri(wireMock.baseUrl()).contentType(ContentType.JSON)
                .body(Map.of("query", ACCOUNT_QUERY, "variables", Map.of("id", "NOPE")))
        .when()
                .post("/graphql")
        .then()
                .statusCode(200)
                .body("data.account", nullValue())
                .body("errors", hasSize(1))
                .body("errors[0].extensions.code", org.hamcrest.Matchers.equalTo("NOT_FOUND"));
    }
}
