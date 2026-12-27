package io.github.logeshlodi.apiframework.payloads;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.startsWith;

import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.json.JSONArray;
import org.json.JSONObject;
import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.live.PublicApis;
import io.github.logeshlodi.apiframework.models.Address;
import io.github.logeshlodi.apiframework.models.UserProfile;
import io.restassured.http.ContentType;
import io.restassured.response.ValidatableResponse;

/**
 * Live twin of {@link PayloadStylesTest}: every way of sending a request body, posted to
 * JSONPlaceholder's {@code POST /posts}, which answers 201 with the body it received plus
 * {@code "id": 101}. Form parameters go to Postman Echo, which echoes a form back under {@code form}.
 *
 * <p>Added December 2026 so the lesson also runs on real public APIs; the local {@code /echo}
 * twin stays for fast CI. Run with {@code ./mvnw verify -Plive}.
 */
@Test(groups = "live")
public class PayloadStylesLiveTest {

    @Test(groups = "live", description = "1. Raw JSON string (Java text block)")
    public void rawString() {
        String body = """
                {"firstName": "Arshbir", "lastName": "Singh"}
                """;
        postAndCheckFirstName(body, "Arshbir");
    }

    @Test(groups = "live", description = "2. Map, serialized by Jackson")
    public void map() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("firstName", "Logesh");
        body.put("skills", List.of("Rest Assured", "TestNG"));
        postAndCheckFirstName(body, "Logesh")
                .body("skills[1]", equalTo("TestNG"));
    }

    @Test(groups = "live", description = "3. org.json JSONObject / JSONArray")
    public void orgJson() {
        JSONObject body = new JSONObject()
                .put("firstName", "Murali")
                .put("courses", new JSONArray().put("API Testing").put("Selenium"));
        postAndCheckFirstName(body.toString(), "Murali")
                .body("courses", equalTo(List.of("API Testing", "Selenium")));
    }

    @Test(groups = "live", description = "4. POJO with getters and setters (the original course style)")
    public void pojo() {
        postAndCheckFirstName(PojoSimpleBody.getBodyData(), "Arshbir")
                .body("age", equalTo(9));
    }

    @Test(groups = "live", description = "5. Builder pattern on top of the POJO")
    public void builder() {
        PojoBodyData body = FriendBuilder.aFriend().withFirstName("Gowri").withProfession("Tester").build();
        postAndCheckFirstName(body, "Gowri")
                .body("profession", equalTo("Tester"))
                .body("lastName", equalTo("Singh")); // default from the builder
    }

    @Test(groups = "live", description = "6. Java record with a nested record")
    public void record() {
        UserProfile body = new UserProfile("7", "Hari", new Address("Old Bus Stand", "Chennai", "India"), List.of("tester"));
        given().baseUri(PublicApis.JSON_PLACEHOLDER).contentType(ContentType.JSON).body(body)
        .when()
                .post("/posts")
        .then()
                .statusCode(201)
                .body("address.city", equalTo("Chennai"));
    }

    @Test(groups = "live", description = "7. External JSON file from src/test/resources")
    public void externalFile() throws URISyntaxException {
        Path file = Path.of(getClass().getResource("/payloads/create-friend.json").toURI());
        given().baseUri(PublicApis.JSON_PLACEHOLDER).contentType(ContentType.JSON).body(file.toFile())
        .when()
                .post("/posts")
        .then()
                .statusCode(201)
                .body("firstName", equalTo("Yuvasree"))
                .body("address.street", equalTo("Edward Road"));
    }

    @Test(groups = "live", description = "Form parameters (application/x-www-form-urlencoded), as HTML forms send them")
    public void formParameters() {
        // Real-world quirk: Rest Assured adds "charset=ISO-8859-1" to form posts unless told otherwise,
        // and Postman Echo answers that with 500. Saying UTF-8 explicitly is what real clients do.
        given().baseUri(PublicApis.POSTMAN_ECHO)
                .contentType(ContentType.URLENC.withCharset(StandardCharsets.UTF_8))
                .formParam("username", "learner")
                .formParam("password", "not-a-real-password")
        .when()
                .post("/post")
        .then()
                .statusCode(200)
                .body("headers.'content-type'", startsWith("application/x-www-form-urlencoded"))
                .body("form.username", equalTo("learner"));
    }

    private ValidatableResponse postAndCheckFirstName(Object body, String expectedFirstName) {
        return given().baseUri(PublicApis.JSON_PLACEHOLDER).contentType(ContentType.JSON).body(body)
        .when()
                .post("/posts")
        .then()
                .statusCode(201)
                .body("id", equalTo(101)) // JSONPlaceholder's simulated new id
                .body("firstName", equalTo(expectedFirstName));
    }
}
