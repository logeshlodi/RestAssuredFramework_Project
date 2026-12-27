package io.github.logeshlodi.apiframework.advanced;

import static io.restassured.RestAssured.given;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.lessThan;
import static org.hamcrest.Matchers.notNullValue;
import static org.testng.Assert.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.models.Address;
import io.github.logeshlodi.apiframework.models.UserProfile;
import io.github.logeshlodi.apiframework.support.LearningApiFixture;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.builder.ResponseSpecBuilder;
import io.restassured.filter.log.LogDetail;
import io.restassured.filter.log.RequestLoggingFilter;
import io.restassured.filter.log.ResponseLoggingFilter;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;

/**
 * Runnable examples for common Rest Assured interview and day-to-day API-test topics.
 * Each test is local and deterministic; see docs/rest-assured-learning-guide.md.
 */
public class AdvancedApiTest {

    private final LearningApiFixture apiFixture = new LearningApiFixture();
    private RequestSpecification requestSpec;
    private ResponseSpecification jsonOk;

    @BeforeClass
    public void startFixtureAndBuildSpecifications() throws IOException {
        apiFixture.start();
        requestSpec = new RequestSpecBuilder()
                .setBaseUri(apiFixture.baseUrl())
                .setAccept(ContentType.JSON)
                .addHeader("X-Client", "rest-assured-learning")
                .build();
        jsonOk = new ResponseSpecBuilder()
                .expectStatusCode(200)
                .expectContentType(ContentType.JSON)
                .build();
    }

    @AfterClass(alwaysRun = true)
    public void stopFixture() {
        apiFixture.close();
    }

    @Test(description = "JSON response assertions, path parameters, query parameters, specifications and filters")
    public void validatesJsonPathQuerySpecificationsAndHeaders() {
        given().spec(requestSpec)
                .filter(new RequestLoggingFilter(LogDetail.METHOD))
                .filter(new ResponseLoggingFilter(LogDetail.STATUS))
                .pathParam("id", "42")
                .queryParam("include", "roles")
        .when()
                .get("/users/{id}")
        .then()
                .spec(jsonOk)
                .header("X-Correlation-Id", equalTo("learning-fixture-001"))
                .body("id", equalTo("42"))
                .body("roles", equalTo(java.util.List.of("reader", "tester")))
                .body("query", equalTo("include=roles"));
    }

    @Test(description = "XML response assertions with GPath / XPath-style expressions")
    public void validatesXmlResponses() {
        given().spec(requestSpec)
        .when()
                .get("/xml/users/42")
        .then()
                .statusCode(200)
                .contentType(ContentType.XML)
                .body("user.id", equalTo("42"))
                .body("user.name", equalTo("Interview User"));
    }

    @Test(description = "Basic, Bearer-token and API-key authentication")
    public void validatesAuthenticationSchemes() {
        given().spec(requestSpec).auth().preemptive().basic("learner", "password")
                .when().get("/secure/basic").then().spec(jsonOk).body("authenticated", equalTo(true));

        given().spec(requestSpec).header("Authorization", "Bearer demo-token")
                .when().get("/secure/bearer").then().spec(jsonOk).body("authenticated", equalTo(true));

        given().spec(requestSpec).header("X-API-Key", "demo-api-key")
                .when().get("/secure/api-key").then().spec(jsonOk).body("scheme", equalTo("api-key"));
    }

    @Test(description = "Cookies, query parameters and response headers")
    public void validatesCookiesAndQueryParameters() {
        String sessionId = given().spec(requestSpec)
                .when().get("/session")
                .then().spec(jsonOk).cookie("sessionId", "demo-session")
                .extract().cookie("sessionId");

        given().spec(requestSpec).cookie("sessionId", sessionId)
                .when().get("/session/validate")
                .then().spec(jsonOk).body("session", equalTo("valid"));

        given().spec(requestSpec).queryParam("status", "active").queryParam("page", 2).queryParam("limit", 10)
                .when().get("/search")
                .then().spec(jsonOk).body("status", equalTo("active")).body("page", equalTo("2")).body("limit", equalTo("10"));
    }

    @Test(description = "Negative response validation, error body assertions and response time")
    public void validatesErrorsAndPerformance() {
        given().spec(requestSpec)
        .when()
                .get("/errors/validation")
        .then()
                .statusCode(422)
                .contentType(ContentType.JSON)
                .time(lessThan(1_000L))
                .body("error.code", equalTo("VALIDATION_ERROR"))
                .body("error.message", equalTo("email is required"));
    }

    @Test(description = "Multipart file upload")
    public void uploadsMultipartData() throws IOException {
        Path sampleFile = Files.createTempFile("rest-assured-sample-", ".txt");
        Files.writeString(sampleFile, "API testing sample");
        try {
            given().spec(requestSpec).multiPart("file", sampleFile.toFile(), "text/plain")
            .when()
                    .post("/upload")
            .then()
                    .statusCode(201)
                    .body("uploaded", equalTo(true))
                    .body("fileName", equalTo("sample.txt"));
        } finally {
            Files.deleteIfExists(sampleFile);
        }
    }

    @Test(description = "Nested POJO/record serialization and response deserialization")
    public void serializesAndDeserializesNestedJson() {
        UserProfile requestProfile = new UserProfile(
                "42", "Interview User", new Address("42 API Street", "Chennai", "India"), java.util.List.of("reader", "tester"));

        UserProfile responseProfile = given().spec(requestSpec).contentType(ContentType.JSON).body(requestProfile)
        .when()
                .post("/profiles")
        .then()
                .statusCode(201)
                .body("address.city", equalTo("Chennai"))
                .extract().as(UserProfile.class);

        assertEquals(responseProfile.address().country(), "India");
        assertEquals(responseProfile.roles().size(), 2);
    }

    @DataProvider(name = "userIds")
    public Object[][] userIds() {
        return new Object[][] { { "1" }, { "42" }, { "99" } };
    }

    @Test(dataProvider = "userIds", description = "Data-driven API testing with TestNG DataProvider")
    public void validatesUsersFromDataProvider(String userId) {
        given().spec(requestSpec)
        .when()
                .get("/users/{id}", userId)
        .then()
                .spec(jsonOk)
                .body("id", equalTo(userId))
                .body("name", notNullValue());
    }

    @Test(description = "JSON Schema validation")
    public void validatesJsonSchema() {
        given().spec(requestSpec)
        .when()
                .get("/users/42")
        .then()
                .spec(jsonOk)
                .body(matchesJsonSchemaInClasspath("schemas/user.json"));
    }
}
