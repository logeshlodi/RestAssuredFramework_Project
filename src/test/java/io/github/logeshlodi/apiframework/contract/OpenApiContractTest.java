package io.github.logeshlodi.apiframework.contract;

import static com.github.tomakehurst.wiremock.client.WireMock.okJson;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.options;
import static io.restassured.RestAssured.given;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

import java.io.IOException;
import java.util.List;

import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.client.WireMock;

import io.github.logeshlodi.apiframework.support.LearningApiFixture;
import io.restassured.http.ContentType;

/**
 * Module 11h: contract checks against the schemas in an OpenAPI file
 * ({@code src/test/resources/openapi/learning-api.yaml}).
 *
 * <p>JSON Schema (Module 5) keeps a separate schema file per response; here the
 * schemas live in the API's own OpenAPI spec, so docs and tests cannot drift apart.
 * Both request bodies (before sending) and responses are checked.
 */
public class OpenApiContractTest {

    private final LearningApiFixture api = new LearningApiFixture();
    private WireMockServer brokenApi;

    @BeforeClass
    public void start() throws IOException {
        api.start();
        // A "broken" implementation: id comes back as a number and "name" is missing.
        brokenApi = new WireMockServer(options().dynamicPort());
        brokenApi.start();
        brokenApi.stubFor(WireMock.get(urlEqualTo("/users/7")).willReturn(okJson("{\"id\":7,\"roles\":[]}")));
    }

    @AfterClass(alwaysRun = true)
    public void stop() {
        api.close();
        brokenApi.stop();
    }

    @Test(description = "GET /users/{id} from the fixture matches the User schema")
    public void userResponseMatchesContract() {
        String body = given().baseUri(api.baseUrl()).get("/users/{id}", "42").then().statusCode(200).extract().asString();
        assertEquals(OpenApiSchemas.errors("User", body), List.of());
    }

    @Test(description = "POST /friends: request body checked before sending, response checked after")
    public void createFriendMatchesContract() {
        String request = "{\"firstName\":\"Arshbir\",\"lastName\":\"Singh\",\"age\":9}";
        assertEquals(OpenApiSchemas.errors("NewFriend", request), List.of());

        String response = given().baseUri(api.baseUrl()).contentType(ContentType.JSON).body(request)
                .post("/friends").then().statusCode(201).extract().asString();
        assertEquals(OpenApiSchemas.errors("Friend", response), List.of());
    }

    @Test(description = "An invalid request body is caught: firstName is required")
    public void invalidRequestIsRejected() {
        List<String> errors = OpenApiSchemas.errors("NewFriend", "{\"lastName\":\"Singh\",\"age\":-1}");
        assertEquals(errors.size(), 2, errors.toString());
        assertTrue(errors.toString().contains("firstName"), errors.toString());
    }

    @Test(description = "A response that breaks the contract is reported field by field")
    public void brokenResponseIsDetected() {
        String body = given().baseUri(brokenApi.baseUrl()).get("/users/{id}", "7").then().statusCode(200).extract().asString();
        List<String> errors = OpenApiSchemas.errors("User", body);

        assertEquals(errors.size(), 2, errors.toString());     // wrong type for id, missing name
        assertTrue(errors.toString().contains("name"), errors.toString());
        assertTrue(errors.toString().contains("integer"), errors.toString());
    }
}
