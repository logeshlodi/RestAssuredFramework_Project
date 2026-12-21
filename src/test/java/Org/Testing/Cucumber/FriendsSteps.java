package Org.Testing.Cucumber;

import static org.testng.Assert.assertEquals;

import java.io.IOException;

import Org.Testing.Support.LearningApiFixture;
import io.cucumber.java.AfterAll;
import io.cucumber.java.BeforeAll;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

/**
 * Step definitions: Gherkin sentences in friends.feature and users.feature map to these methods.
 *
 * <p>Cucumber creates a new instance of this class for every scenario, so the
 * {@code response} field never leaks between scenarios (test isolation). The API
 * fixture is static because {@code @BeforeAll}/{@code @AfterAll} run once per run.
 */
public class FriendsSteps {

    private static final LearningApiFixture API_FIXTURE = new LearningApiFixture();
    private Response response;

    @BeforeAll
    public static void startLocalApi() throws IOException {
        API_FIXTURE.start();
    }

    @AfterAll
    public static void stopLocalApi() {
        API_FIXTURE.close();
    }

    private RequestSpecification request() {
        return RestAssured.given().baseUri(API_FIXTURE.baseUrl()).accept(ContentType.JSON);
    }

    @When("I create a friend through the API")
    public void createFriend() {
        response = request()
                .contentType(ContentType.JSON)
                .body("{\"firstName\":\"Arshbir\",\"lastName\":\"Singh\"}")
                .when()
                .post("/friends");
    }

    @When("I retrieve friends through the API")
    public void getFriends() {
        response = request().when().get("/friends");
    }

    @When("I update friend {string} through the API")
    public void updateFriend(String id) {
        response = request()
                .contentType(ContentType.JSON)
                .body("{\"lastName\":\"Singh Bhatti\"}")
                .when()
                .put("/friends/{id}", id);
    }

    @When("I delete friend {string} through the API")
    public void deleteFriend(String id) {
        response = request().when().delete("/friends/{id}", id);
    }

    @Given("the users API is available")
    public void usersApiIsAvailable() {
        request().when().get("/users").then().statusCode(200);
    }

    @When("I request user {string}")
    public void requestUser(String id) {
        response = request().when().get("/users/{id}", id);
    }

    @When("I request the path {string}")
    public void requestPath(String path) {
        response = request().when().get(path);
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
