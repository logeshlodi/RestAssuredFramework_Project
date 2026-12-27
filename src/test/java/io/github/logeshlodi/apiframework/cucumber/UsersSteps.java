package io.github.logeshlodi.apiframework.cucumber;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;

/** Steps for users.feature; shares the response with CommonSteps through ScenarioContext. */
public class UsersSteps {

    private final ScenarioContext context;

    public UsersSteps(ScenarioContext context) {
        this.context = context;
    }

    @Given("the users API is available")
    public void usersApiIsAvailable() {
        context.request().when().get("/users").then().statusCode(200);
    }

    @When("I request user {string}")
    public void requestUser(String id) {
        context.response(context.request().when().get("/users/{id}", id));
    }

    @When("I request the path {string}")
    public void requestPath(String path) {
        context.response(context.request().when().get(path));
    }
}
