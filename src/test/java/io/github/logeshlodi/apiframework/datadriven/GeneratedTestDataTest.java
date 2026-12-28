package io.github.logeshlodi.apiframework.datadriven;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNotEquals;
import static org.testng.Assert.assertTrue;

import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.IntStream;

import org.testng.Reporter;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import io.github.logeshlodi.apiframework.models.Booking;
import io.github.logeshlodi.apiframework.support.LearningApiFixture;
import io.restassured.http.ContentType;

/**
 * Module 6, part 2: generated test data with Datafaker, next to the JSON, CSV and Excel files of
 * {@link DataDrivenTest}.
 *
 * <p>Files are best when the exact values matter (a known customer, a boundary). Generated data is best
 * when only the shape matters and you want many different values without writing them: it finds bugs
 * that a fixed "John Smith" never meets (long names, apostrophes, Unicode). The price is reproducibility,
 * which a fixed seed gives back: every value below comes from {@link TestDataFactory#DEFAULT_SEED}.
 *
 * <p>The idea of a Faker-based data layer comes from the bookmarked
 * amuthansakthivel/RestAssuredAprilMonthFramework; the code here is written fresh.
 */
public class GeneratedTestDataTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 28);

    private final LearningApiFixture api = new LearningApiFixture();
    private TestDataFactory data;

    @BeforeClass
    public void start() throws IOException {
        api.start();
        data = TestDataFactory.fromSystemProperty(TODAY);
        // Print the seed so a failing run can be repeated with -Dtestdata.seed=...
        Reporter.log("testdata.seed=" + data.seed(), true);
    }

    @AfterClass(alwaysRun = true)
    public void stop() {
        api.close();
    }

    @Test
    public void theSameSeedGivesTheSameData() {
        Booking first = new TestDataFactory(42, TODAY).validBooking();
        Booking again = new TestDataFactory(42, TODAY).validBooking();
        Booking other = new TestDataFactory(43, TODAY).validBooking();

        assertEquals(again, first);
        assertNotEquals(other, first);
    }

    @Test
    public void aGeneratedBookingRoundTripsThroughTheApi() {
        Booking booking = data.validBooking();

        Booking echoed = given().baseUri(api.baseUrl()).contentType(ContentType.JSON).body(booking)
            .when().post("/echo")
            .then().statusCode(200)
                .body("firstname", equalTo(booking.firstname()),
                      "bookingdates.checkin", equalTo(booking.bookingdates().checkin()))
                .extract().as(Booking.class);

        assertEquals(echoed, booking);
    }

    @DataProvider(name = "generatedBookings")
    public Object[][] generatedBookings() {
        TestDataFactory rows = new TestDataFactory(data.seed(), TODAY);
        return IntStream.range(0, 20).mapToObj(i -> new Object[] {rows.validBooking()}).toArray(Object[][]::new);
    }

    /** Twenty different bookings, one rule set: the kind of check generated data is made for. */
    @Test(dataProvider = "generatedBookings")
    public void everyGeneratedBookingFollowsTheRules(Booking booking) {
        LocalDate checkin = LocalDate.parse(booking.bookingdates().checkin());
        LocalDate checkout = LocalDate.parse(booking.bookingdates().checkout());

        assertTrue(!booking.firstname().isBlank() && !booking.lastname().isBlank(), "names: " + booking);
        assertTrue(booking.totalprice() >= 1_500 && booking.totalprice() < 25_000, "price: " + booking);
        assertTrue(checkin.isAfter(TODAY), "check-in in the future: " + booking);
        assertTrue(checkout.isAfter(checkin), "check-out after check-in: " + booking);
        assertTrue(List.of("Breakfast", "Late checkout", "Airport pickup", "None").contains(booking.additionalneeds()));
    }

    @Test
    public void negativeCasesChangeOneFieldOfAValidBooking() {
        Booking valid = data.validBooking();

        Booking blankName = TestDataFactory.withFirstname(valid, "");
        Booking swapped = TestDataFactory.withDatesSwapped(valid);

        assertEquals(blankName.lastname(), valid.lastname());
        assertTrue(blankName.firstname().isEmpty());
        assertTrue(LocalDate.parse(swapped.bookingdates().checkout())
                .isBefore(LocalDate.parse(swapped.bookingdates().checkin())));
    }
}
