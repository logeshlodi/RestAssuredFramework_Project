package io.github.logeshlodi.apiframework.cucumber;

import static org.testng.Assert.assertEquals;

import io.cucumber.java.en.Then;

/** Assertion steps reused by every feature. */
public class CommonSteps {

    private final ScenarioContext context;

    public CommonSteps(ScenarioContext context) {
        this.context = context;
    }

    @Then("the response status is {int}")
    public void responseStatusIs(int statusCode) {
        assertEquals(context.response().getStatusCode(), statusCode, context.response().asPrettyString());
    }

    @Then("the response field {string} equals {string}")
    public void responseFieldEquals(String field, String expectedValue) {
        assertEquals(context.response().jsonPath().getString(field), expectedValue, context.response().asPrettyString());
    }
}
