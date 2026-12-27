package io.github.logeshlodi.apiframework.payloads;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;

import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.json.JSONArray;
import org.json.JSONObject;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.models.Address;
import io.github.logeshlodi.apiframework.models.UserProfile;
import io.github.logeshlodi.apiframework.support.LearningApiFixture;
import io.restassured.http.ContentType;

/**
 * Module 3: the classic interview question "How many ways can you send a request body?".
 *
 * <p>Every example posts to {@code /echo}, which returns exactly what it received,
 * so each test proves what actually went over the wire.
 *
 * <table>
 *   <caption>When to use which</caption>
 *   <tr><th>Style</th><th>Good for</th><th>Watch out for</th></tr>
 *   <tr><td>String</td><td>tiny bodies, malformed-JSON negative tests</td><td>escaping, typos</td></tr>
 *   <tr><td>Map</td><td>quick dynamic bodies</td><td>no type safety</td></tr>
 *   <tr><td>org.json</td><td>building/modifying JSON trees</td><td>extra library</td></tr>
 *   <tr><td>POJO / record</td><td>stable contracts, reuse</td><td>more classes</td></tr>
 *   <tr><td>Builder</td><td>many variations of test data</td><td>boilerplate (Lombok helps)</td></tr>
 *   <tr><td>File</td><td>large or shared fixtures</td><td>static data, hard to vary</td></tr>
 * </table>
 */
public class PayloadStylesTest {

    private final LearningApiFixture api = new LearningApiFixture();

    @BeforeClass
    public void start() throws IOException {
        api.start();
    }

    @AfterClass(alwaysRun = true)
    public void stop() {
        api.close();
    }

    @Test(description = "1. Raw JSON string (Java text block)")
    public void rawString() {
        String body = """
                {"firstName": "Arshbir", "lastName": "Singh"}
                """;
        postAndCheckFirstName(body, "Arshbir");
    }

    @Test(description = "2. Map, serialized by Jackson")
    public void map() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("firstName", "Logesh");
        body.put("skills", List.of("Rest Assured", "TestNG"));
        postAndCheckFirstName(body, "Logesh")
                .body("skills[1]", equalTo("TestNG"));
    }

    @Test(description = "3. org.json JSONObject / JSONArray")
    public void orgJson() {
        JSONObject body = new JSONObject()
                .put("firstName", "Murali")
                .put("courses", new JSONArray().put("API Testing").put("Selenium"));
        postAndCheckFirstName(body.toString(), "Murali")
                .body("courses", equalTo(List.of("API Testing", "Selenium")));
    }

    @Test(description = "4. POJO with getters and setters (the original course style)")
    public void pojo() {
        postAndCheckFirstName(PojoSimpleBody.getBodyData(), "Arshbir")
                .body("age", equalTo(9));
    }

    @Test(description = "5. Builder pattern on top of the POJO")
    public void builder() {
        PojoBodyData body = FriendBuilder.aFriend().withFirstName("Gowri").withProfession("Tester").build();
        postAndCheckFirstName(body, "Gowri")
                .body("profession", equalTo("Tester"))
                .body("lastName", equalTo("Singh")); // default from the builder
    }

    @Test(description = "6. Java record with a nested record")
    public void record() {
        UserProfile body = new UserProfile("7", "Hari", new Address("Old Bus Stand", "Chennai", "India"), List.of("tester"));
        given().baseUri(api.baseUrl()).contentType(ContentType.JSON).body(body)
        .when()
                .post("/echo")
        .then()
                .statusCode(200)
                .body("address.city", equalTo("Chennai"));
    }

    @Test(description = "7. External JSON file from src/test/resources")
    public void externalFile() throws URISyntaxException {
        Path file = Path.of(getClass().getResource("/payloads/create-friend.json").toURI());
        given().baseUri(api.baseUrl()).contentType(ContentType.JSON).body(file.toFile())
        .when()
                .post("/echo")
        .then()
                .statusCode(200)
                .body("firstName", equalTo("Yuvasree"))
                .body("address.street", equalTo("Edward Road"));
    }

    @Test(description = "Form parameters (application/x-www-form-urlencoded), as HTML forms send them")
    public void formParameters() {
        given().baseUri(api.baseUrl())
                .formParam("username", "learner")
                .formParam("password", "not-a-real-password")
        .when()
                .post("/forms/login")
        .then()
                .statusCode(200)
                .body("username", equalTo("learner"))
                .body("loggedIn", equalTo(true));
    }

    private io.restassured.response.ValidatableResponse postAndCheckFirstName(Object body, String expectedFirstName) {
        return given().baseUri(api.baseUrl()).contentType(ContentType.JSON).body(body)
        .when()
                .post("/echo")
        .then()
                .statusCode(200)
                .body("firstName", equalTo(expectedFirstName));
    }
}
