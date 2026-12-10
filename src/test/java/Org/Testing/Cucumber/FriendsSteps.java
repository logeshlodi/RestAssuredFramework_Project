package Org.Testing.Cucumber;

import static org.testng.Assert.assertEquals;

import java.io.IOException;

import Org.Testing.Support.LegacyApiFixture;
import io.cucumber.java.AfterAll;
import io.cucumber.java.BeforeAll;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;

/** Step definitions illustrating Cucumber + Rest Assured without a remote API dependency. */
public class FriendsSteps {

    private static final LegacyApiFixture API_FIXTURE = new LegacyApiFixture();
    private Response response;

    @BeforeAll
    public static void startLocalApi() throws IOException {
        API_FIXTURE.start();
        System.setProperty("api.base.url", API_FIXTURE.baseUrl());
    }

    @AfterAll
    public static void stopLocalApi() {
        API_FIXTURE.close();
        System.clearProperty("api.base.url");
    }

    private String baseUri() {
        String baseUri = System.getProperty("api.base.url");
        if (baseUri == null || baseUri.isBlank()) {
            throw new IllegalStateException("The shared local API fixture is not running.");
        }
        return baseUri;
    }

    @When("I create a friend through the API")
    public void createFriend() {
        response = RestAssured.given().baseUri(baseUri())
                .contentType(ContentType.JSON)
                .body("{\"firstName\":\"Arshbir\",\"lastName\":\"Singh\"}")
                .when()
                .post("/friends");
    }

    @When("I retrieve friends through the API")
    public void getFriends() {
        response = RestAssured.given().baseUri(baseUri()).accept(ContentType.JSON).when().get("/friends");
    }

    @When("I update friend {string} through the API")
    public void updateFriend(String id) {
        response = RestAssured.given().baseUri(baseUri())
                .contentType(ContentType.JSON)
                .body("{\"lastName\":\"Singh Bhatti\"}")
                .when()
                .put("/friends/" + id);
    }

    @When("I delete friend {string} through the API")
    public void deleteFriend(String id) {
        response = RestAssured.given().baseUri(baseUri()).when().delete("/friends/" + id);
    }

    @Then("the response status is {int}")
    public void responseStatusIs(int statusCode) {
        assertEquals(response.getStatusCode(), statusCode, response.asPrettyString());
    }

    @Then("the response field {string} equals {string}")
    public void responseFieldEquals(String field, String expectedValue) {
        assertEquals(response.jsonPath().getString(field), expectedValue, response.asPrettyString());
    }
}
