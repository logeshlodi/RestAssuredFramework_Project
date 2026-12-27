package io.github.logeshlodi.apiframework.contract;

import static io.restassured.RestAssured.given;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertTrue;

import java.util.List;

import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.live.PublicApis;
import io.restassured.http.ContentType;

/**
 * Live twin of {@link OpenApiContractTest}: contract checks of a real public API against the
 * schemas in an OpenAPI file ({@code src/test/resources/openapi/jsonplaceholder.yaml}).
 *
 * <p>Added December 2026. The "broken response" lesson needs no fake server here: checking the
 * real JSONPlaceholder user against the local learning API's {@code User} schema shows exactly
 * how contract drift between two services is reported. Run with {@code ./mvnw verify -Plive}.
 */
@Test(groups = "live")
public class OpenApiContractLiveTest {

    private static final String SPEC = "classpath:openapi/jsonplaceholder.yaml";

    @Test(groups = "live", description = "GET /users/{id} from JSONPlaceholder matches the User schema")
    public void userResponseMatchesContract() {
        String body = given().baseUri(PublicApis.JSON_PLACEHOLDER).get("/users/{id}", 1).then().statusCode(200).extract().asString();
        assertEquals(OpenApiSchemas.errors(SPEC, "User", body), List.of());
    }

    @Test(groups = "live", description = "POST /posts: request body checked before sending, response checked after")
    public void createPostMatchesContract() {
        String request = "{\"userId\":1,\"title\":\"Contract testing\",\"body\":\"Schemas live in the OpenAPI file\"}";
        assertEquals(OpenApiSchemas.errors(SPEC, "NewPost", request), List.of());
        String response = given().baseUri(PublicApis.JSON_PLACEHOLDER).contentType(ContentType.JSON).body(request)
                .post("/posts").then().statusCode(201).extract().asString();
        assertEquals(OpenApiSchemas.errors(SPEC, "Post", response), List.of());
    }

    @Test(groups = "live", description = "An invalid request body is caught before it is sent")
    public void invalidRequestIsRejected() {
        List<String> errors = OpenApiSchemas.errors(SPEC, "NewPost", "{\"userId\":0,\"body\":\"no title\"}");
        assertEquals(errors.size(), 2, errors.toString()); // userId below minimum, title missing
        assertTrue(errors.toString().contains("title"), errors.toString());
    }

    @Test(groups = "live", description = "A response that breaks another contract is reported field by field")
    public void contractDriftIsDetected() {
        String body = given().baseUri(PublicApis.JSON_PLACEHOLDER).get("/users/{id}", 1).then().statusCode(200).extract().asString();
        // The learning API's User has a string id and a roles array; JSONPlaceholder's has neither.
        List<String> errors = OpenApiSchemas.errors("User", body);
        assertEquals(errors.size(), 2, errors.toString());
        assertTrue(errors.toString().contains("roles"), errors.toString());
        assertTrue(errors.toString().contains("integer"), errors.toString());
    }
}
