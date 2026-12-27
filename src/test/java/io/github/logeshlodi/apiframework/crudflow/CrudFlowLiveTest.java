package io.github.logeshlodi.apiframework.crudflow;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.notNullValue;

import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.live.PublicApis;
import io.github.logeshlodi.apiframework.models.Booking;
import io.github.logeshlodi.apiframework.models.BookingDates;
import io.restassured.http.ContentType;
import io.restassured.specification.RequestSpecification;

/**
 * Live twin of {@link CrudFlowTest}: the same ordered Create, Read, Update, Delete flow, with the same
 * {@code priority} and {@code dependsOnMethods} set-up, against Restful-Booker, a public
 * practice API that really stores and deletes bookings.
 *
 * <p>Added December 2026. The original flow used json-server on localhost (and the offline
 * dummy.restapiexample.com), so it never had a live target; Restful-Booker keeps the lesson
 * (state shared between ordered steps, later steps skipped when the POST fails).
 * The admin login is Restful-Booker's documented demo login. Run with {@code ./mvnw verify -Plive}.
 */
@Test(groups = "live")
public class CrudFlowLiveTest {

    private int bookingId;
    private String token;

    @BeforeClass(alwaysRun = true)
    public void logIn() {
        token = PublicApis.restfulBookerToken();
    }

    private static RequestSpecification booker() {
        return given().baseUri(PublicApis.RESTFUL_BOOKER).contentType(ContentType.JSON).accept(PublicApis.RESTFUL_BOOKER_ACCEPT);
    }

    @Test(groups = "live", priority = 1, description = "POST creates a booking")
    public void createBooking() {
        Booking booking = new Booking("Arshbir", "Singh", 120, true, new BookingDates("2027-02-01", "2027-02-03"), "Breakfast");
        bookingId = booker().body(booking)
        .when()
                .post("/booking")
        .then()
                .statusCode(200) // Restful-Booker answers a create with 200, not 201
                .body("bookingid", notNullValue())
                .extract().path("bookingid");
    }

    @Test(groups = "live", priority = 2, dependsOnMethods = "createBooking", description = "GET reads the booking")
    public void readBooking() {
        booker().when().get("/booking/{id}", bookingId)
        .then()
                .statusCode(200)
                .body("firstname", equalTo("Arshbir"))
                .body("lastname", equalTo("Singh"));
    }

    @Test(groups = "live", priority = 3, dependsOnMethods = "createBooking", description = "PUT updates the booking (needs the auth token)")
    public void updateBooking() {
        Booking updated = new Booking("Arshbir", "Singh Bhatti", 150, true, new BookingDates("2027-02-01", "2027-02-04"), "Dinner");
        booker().cookie("token", token).body(updated)
        .when()
                .put("/booking/{id}", bookingId)
        .then()
                .statusCode(200)
                .body("lastname", equalTo("Singh Bhatti"))
                .body("totalprice", equalTo(150));
    }

    @Test(groups = "live", priority = 4, dependsOnMethods = { "readBooking", "updateBooking" }, description = "DELETE removes the booking")
    public void deleteBooking() {
        // Restful-Booker answers a successful DELETE with 201 Created (a known quirk of this practice API).
        given().baseUri(PublicApis.RESTFUL_BOOKER).cookie("token", token)
                .when().delete("/booking/{id}", bookingId)
                .then().statusCode(201);
        booker().when().get("/booking/{id}", bookingId).then().statusCode(404);
    }
}
