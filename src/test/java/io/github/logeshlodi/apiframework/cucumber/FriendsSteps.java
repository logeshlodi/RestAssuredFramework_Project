package io.github.logeshlodi.apiframework.cucumber;

import io.cucumber.java.en.When;
import io.restassured.http.ContentType;

/**
 * Steps for friends.feature. The {@link ScenarioContext} is injected by PicoContainer,
 * and {@link CommonSteps} reads the response from the same context.
 */
public class FriendsSteps {

    private final ScenarioContext context;

    public FriendsSteps(ScenarioContext context) {
        this.context = context;
    }

    @When("I create a friend through the API")
    public void createFriend() {
        context.response(context.request()
                .contentType(ContentType.JSON)
                .body("{\"firstName\":\"Arshbir\",\"lastName\":\"Singh\"}")
                .when()
                .post("/friends"));
    }

    @When("I retrieve friends through the API")
    public void getFriends() {
        context.response(context.request().when().get("/friends"));
    }

    @When("I update friend {string} through the API")
    public void updateFriend(String id) {
        context.response(context.request()
                .contentType(ContentType.JSON)
                .body("{\"lastName\":\"Singh Bhatti\"}")
                .when()
                .put("/friends/{id}", id));
    }

    @When("I delete friend {string} through the API")
    public void deleteFriend(String id) {
        context.response(context.request().when().delete("/friends/{id}", id));
    }
}
