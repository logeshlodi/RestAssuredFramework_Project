package io.github.logeshlodi.apiframework.advanced;

import static io.restassured.RestAssured.given;
import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.lessThan;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.testng.Assert.assertEquals;

import java.nio.charset.StandardCharsets;

import org.testng.annotations.BeforeClass;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.live.PublicApis;
import io.github.logeshlodi.apiframework.models.Address;
import io.github.logeshlodi.apiframework.models.UserProfile;
import io.restassured.builder.RequestSpecBuilder;
import io.restassured.builder.ResponseSpecBuilder;
import io.restassured.filter.log.LogDetail;
import io.restassured.filter.log.RequestLoggingFilter;
import io.restassured.filter.log.ResponseLoggingFilter;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;
import io.restassured.specification.ResponseSpecification;

/**
 * Live twin of {@link AdvancedApiTest}: specifications, XML, three auth schemes, cookies,
 * errors, multipart, nested records, a DataProvider and JSON Schema, all on public APIs.
 *
 * <p>Added December 2026 so every topic also runs on a real public API:
 * <ul>
 *   <li>JSONPlaceholder for JSON reads/writes and the schema check;</li>
 *   <li>httpbin.org for XML and a Bearer-token check;</li>
 *   <li>Postman Echo for Basic auth (its documented demo login), cookies, query parameters,
 *       error status codes and multipart uploads (it echoes what it received).</li>
 * </ul>
 * Run with {@code ./mvnw verify -Plive}.
 */
@Test(groups = "live")
public class AdvancedApiLiveTest {

    private RequestSpecification jsonPlaceholder;
    private ResponseSpecification jsonOk;

    @BeforeClass(alwaysRun = true)
    public void buildSpecifications() {
        jsonPlaceholder = new RequestSpecBuilder()
                .setBaseUri(PublicApis.JSON_PLACEHOLDER)
                .setAccept(ContentType.JSON)
                .addHeader("X-Client", "rest-assured-learning")
                .build();
        jsonOk = new ResponseSpecBuilder()
                .expectStatusCode(200)
                .expectContentType(ContentType.JSON)
                .build();
    }

    @Test(groups = "live", description = "JSON response assertions, path parameters, query parameters, specifications and filters")
    public void validatesJsonPathQuerySpecificationsAndHeaders() {
        given().spec(jsonPlaceholder)
                .filter(new RequestLoggingFilter(LogDetail.METHOD))
                .filter(new ResponseLoggingFilter(LogDetail.STATUS))
                .queryParam("userId", 1)
        .when()
                .get("/posts")
        .then()
                .spec(jsonOk)
                .body("$", hasSize(10))
                .body("userId", everyItem(equalTo(1)));

        given().spec(jsonPlaceholder).pathParam("id", 1)
        .when()
                .get("/users/{id}")
        .then()
                .spec(jsonOk)
                .body("id", equalTo(1))
                .body("username", equalTo("Bret"));
    }

    @Test(groups = "live", description = "XML response assertions with GPath / XPath-style expressions")
    public void validatesXmlResponses() {
        given().baseUri(PublicApis.HTTPBIN)
        .when()
                .get("/xml")
        .then()
                .statusCode(200)
                .contentType(ContentType.XML)
                .body("slideshow.@title", equalTo("Sample Slide Show"))
                .body("slideshow.slide.size()", equalTo(2))
                .body("slideshow.slide[1].title", equalTo("Overview"));
    }

    @Test(groups = "live", description = "Basic, Bearer-token and API-key authentication")
    public void validatesAuthenticationSchemes() {
        given().baseUri(PublicApis.POSTMAN_ECHO)
                .auth().preemptive().basic(PublicApis.POSTMAN_ECHO_USER, PublicApis.POSTMAN_ECHO_PASSWORD)
                .when().get("/basic-auth").then().spec(jsonOk).body("authenticated", equalTo(true));

        given().baseUri(PublicApis.HTTPBIN).header("Authorization", "Bearer demo-token")
                .when().get("/bearer").then().spec(jsonOk).body("authenticated", equalTo(true)).body("token", equalTo("demo-token"));

        // Postman Echo does not check API keys; it shows that the header really went over the wire.
        given().baseUri(PublicApis.POSTMAN_ECHO).header("X-API-Key", "demo-api-key")
                .when().get("/headers").then().spec(jsonOk).body("headers.'x-api-key'", equalTo("demo-api-key"));
    }

    @Test(groups = "live", description = "Cookies, query parameters and response headers")
    public void validatesCookiesAndQueryParameters() {
        // /cookies/set answers 302 with Set-Cookie; stop the redirect to read the cookie.
        String sessionId = given().baseUri(PublicApis.POSTMAN_ECHO).redirects().follow(false)
                .queryParam("sessionId", "demo-session")
                .when().get("/cookies/set")
                .then().statusCode(302).cookie("sessionId", "demo-session")
                .extract().cookie("sessionId");

        given().baseUri(PublicApis.POSTMAN_ECHO).cookie("sessionId", sessionId)
                .when().get("/cookies")
                .then().spec(jsonOk).body("cookies.sessionId", equalTo("demo-session"));

        given().baseUri(PublicApis.POSTMAN_ECHO).queryParam("status", "active").queryParam("page", 2).queryParam("limit", 10)
                .when().get("/get")
                .then().spec(jsonOk).body("args.status", equalTo("active")).body("args.page", equalTo("2")).body("args.limit", equalTo("10"));
    }

    @Test(groups = "live", description = "Negative response validation, error body assertions and response time")
    public void validatesErrorsAndPerformance() {
        given().baseUri(PublicApis.POSTMAN_ECHO)
        .when()
                .get("/status/{code}", 422)
        .then()
                .statusCode(422)
                .contentType(ContentType.JSON)
                .time(lessThan(10_000L)) // a public API over the internet: a generous limit
                .body("status", equalTo(422));

        given().spec(jsonPlaceholder).when().get("/posts/{id}", 0).then().statusCode(404);
    }

    @Test(groups = "live", description = "Multipart file upload")
    public void uploadsMultipartData() {
        given().baseUri(PublicApis.POSTMAN_ECHO)
                .multiPart("file", "sample.txt", "API testing sample".getBytes(StandardCharsets.UTF_8), "text/plain")
        .when()
                .post("/post")
        .then()
                .statusCode(200)
                .body("files.'sample.txt'", startsWith("data:")); // Postman Echo returns the file as a data: URL
    }

    @Test(groups = "live", description = "Nested POJO/record serialization and response deserialization")
    public void serializesAndDeserializesNestedJson() {
        UserProfile requestProfile = new UserProfile(
                "42", "Interview User", new Address("42 API Street", "Chennai", "India"), java.util.List.of("reader", "tester"));

        UserProfile responseProfile = given().spec(jsonPlaceholder).contentType(ContentType.JSON).body(requestProfile)
        .when()
                .post("/users")
        .then()
                .statusCode(201)
                .body("address.city", equalTo("Chennai"))
                .extract().as(UserProfile.class);

        assertEquals(responseProfile.address().country(), "India");
        assertEquals(responseProfile.roles().size(), 2);
    }

    @DataProvider(name = "userIds")
    public Object[][] userIds() {
        return new Object[][] { { 1 }, { 2 }, { 3 } };
    }

    @Test(groups = "live", dataProvider = "userIds", description = "Data-driven API testing with TestNG DataProvider")
    public void validatesUsersFromDataProvider(int userId) {
        given().spec(jsonPlaceholder)
        .when()
                .get("/users/{id}", userId)
        .then()
                .spec(jsonOk)
                .body("id", equalTo(userId))
                .body("name", notNullValue());
    }

    @Test(groups = "live", description = "JSON Schema validation")
    public void validatesJsonSchema() {
        given().spec(jsonPlaceholder)
        .when()
                .get("/users/1")
        .then()
                .spec(jsonOk)
                .body(matchesJsonSchemaInClasspath("schemas/live/jsonplaceholder-user.json"));
    }
}
