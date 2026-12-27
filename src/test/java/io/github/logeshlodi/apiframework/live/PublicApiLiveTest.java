package io.github.logeshlodi.apiframework.live;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.models.Booking;
import io.github.logeshlodi.apiframework.models.BookingDates;
import io.restassured.http.ContentType;

/**
 * Module 8: real public demo APIs over the internet.
 *
 * <p>These tests are in the TestNG group {@code live}, which the default build leaves
 * out because public services can be slow, rate-limited or offline. Run them with:
 * <pre>mvn verify -Plive</pre>
 * CI runs them on a schedule in the "Live API smoke" workflow.
 *
 * <p>APIs used (checked December 2026):
 * <ul>
 *   <li>JSONPlaceholder, https://jsonplaceholder.typicode.com : fake read-only REST data.</li>
 *   <li>Restful-Booker, https://restful-booker.herokuapp.com : a practice API with token auth.
 *       Its admin login is published in its own docs; a real project would read
 *       credentials from environment variables or CI secrets, as shown below.</li>
 * </ul>
 * dummy.restapiexample.com, used by the original project, is offline and was dropped.
 */
@Test(groups = "live")
public class PublicApiLiveTest {

    private static final String JSON_PLACEHOLDER = "https://jsonplaceholder.typicode.com";
    private static final String RESTFUL_BOOKER = "https://restful-booker.herokuapp.com";

    /**
     * Restful-Booker answers 418 unless Accept is exactly "application/json".
     * {@code accept(ContentType.JSON)} is not enough: Rest Assured expands it to
     * "application/json, application/javascript, text/javascript, text/json".
     */
    private static final String ACCEPT_JSON_ONLY = "application/json";

    @Test(groups = "live", description = "JSONPlaceholder: GET one post")
    public void getPost() {
        given().baseUri(JSON_PLACEHOLDER).accept(ContentType.JSON)
        .when()
                .get("/posts/{id}", 1)
        .then()
                .statusCode(200)
                .body("id", equalTo(1))
                .body("userId", equalTo(1))
                .body("title", notNullValue());
    }

    @Test(groups = "live", description = "JSONPlaceholder: POST is simulated and returns id 101")
    public void createPost() {
        given().baseUri(JSON_PLACEHOLDER).contentType(ContentType.JSON)
                .body("{\"title\":\"Rest Assured\",\"body\":\"learning\",\"userId\":1}")
        .when()
                .post("/posts")
        .then()
                .statusCode(201)
                .body("id", equalTo(101))
                .body("title", equalTo("Rest Assured"));
    }

    @Test(groups = "live", description = "Restful-Booker: token auth, create, read and delete a booking")
    public void bookingLifecycle() {
        String username = System.getenv().getOrDefault("RESTFUL_BOOKER_USERNAME", "admin");
        String password = System.getenv().getOrDefault("RESTFUL_BOOKER_PASSWORD", "password123");

        String token = given().baseUri(RESTFUL_BOOKER).contentType(ContentType.JSON).accept(ACCEPT_JSON_ONLY)
                .body("{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}")
        .when()
                .post("/auth")
        .then()
                .statusCode(200)
                .body("token", notNullValue())
                .extract().path("token");

        Booking booking = new Booking("Logesh", "V", 150, true,
                new BookingDates("2027-01-10", "2027-01-12"), "Breakfast");

        int bookingId = given().baseUri(RESTFUL_BOOKER).contentType(ContentType.JSON).accept(ACCEPT_JSON_ONLY)
                .body(booking)
        .when()
                .post("/booking")
        .then()
                .statusCode(200)
                .body("booking.firstname", equalTo("Logesh"))
                .extract().path("bookingid");

        Booking saved = given().baseUri(RESTFUL_BOOKER).accept(ACCEPT_JSON_ONLY)
        .when()
                .get("/booking/{id}", bookingId)
        .then()
                .statusCode(200)
                .extract().as(Booking.class);
        org.testng.Assert.assertEquals(saved, booking);

        // Restful-Booker answers a successful DELETE with 201 Created (a known quirk of this practice API).
        given().baseUri(RESTFUL_BOOKER).cookie("token", token)
        .when()
                .delete("/booking/{id}", bookingId)
        .then()
                .statusCode(201);
    }
}
