package io.github.logeshlodi.apiframework.cucumber;

import io.github.logeshlodi.apiframework.live.PublicApis;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.When;
import io.restassured.http.ContentType;

/**
 * Steps for the live features under {@code src/test/resources/features/live} (tag {@code @live},
 * added December 2026). They reuse {@link CommonSteps} and {@link UsersSteps}; only the target
 * changes, through {@link ScenarioContext#usePublicApi(String, String)}.
 */
public class LiveApiSteps {

    private final ScenarioContext context;

    public LiveApiSteps(ScenarioContext context) {
        this.context = context;
    }

    @Given("the public practice API JSONPlaceholder")
    public void useJsonPlaceholder() {
        context.usePublicApi(PublicApis.JSON_PLACEHOLDER, "application/json");
    }

    @Given("the public practice API Restful-Booker")
    public void useRestfulBooker() {
        // Restful-Booker answers 418 unless Accept is exactly application/json.
        context.usePublicApi(PublicApis.RESTFUL_BOOKER, PublicApis.RESTFUL_BOOKER_ACCEPT);
    }

    @Given("I am logged in to Restful-Booker as the demo admin")
    public void logIn() {
        context.remember("token", PublicApis.restfulBookerToken());
    }

    @When("I create a booking for {string} {string}")
    public void createBooking(String firstName, String lastName) {
        String body = "{\"firstname\":\"" + firstName + "\",\"lastname\":\"" + lastName + "\",\"totalprice\":111,"
                + "\"depositpaid\":true,\"bookingdates\":{\"checkin\":\"2027-03-01\",\"checkout\":\"2027-03-02\"},"
                + "\"additionalneeds\":\"Breakfast\"}";
        context.response(context.request().contentType(ContentType.JSON).body(body).when().post("/booking"));
        Integer bookingId = context.response().path("bookingid");
        if (bookingId != null) {
            context.remember("bookingId", bookingId);
        }
    }

    @When("I read the booking back")
    public void readBooking() {
        context.response(context.request().when().get("/booking/{id}", context.<Integer>recall("bookingId")));
    }

    @When("I change the booking's last name to {string}")
    public void patchLastName(String lastName) {
        context.response(context.request()
                .contentType(ContentType.JSON)
                .cookie("token", context.<String>recall("token"))
                .body("{\"lastname\":\"" + lastName + "\"}")
                .when()
                .patch("/booking/{id}", context.<Integer>recall("bookingId")));
    }

    @When("I delete the booking")
    public void deleteBooking() {
        context.response(context.request()
                .cookie("token", context.<String>recall("token"))
                .when()
                .delete("/booking/{id}", context.<Integer>recall("bookingId")));
    }
}
