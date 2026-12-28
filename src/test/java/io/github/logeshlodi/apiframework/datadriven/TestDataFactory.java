package io.github.logeshlodi.apiframework.datadriven;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Random;

import io.github.logeshlodi.apiframework.models.Booking;
import io.github.logeshlodi.apiframework.models.BookingDates;
import net.datafaker.Faker;

/**
 * Makes realistic, valid bookings from a seed, so a test gets fresh-looking data that is the same
 * on every run with the same seed. A failure can then be replayed: the seed is in the test log.
 *
 * <p>It is an Object Mother: {@link #validBooking()} is the default, and tests change one field
 * for their own case ({@code withFirstname("")} for a negative test) instead of building everything.
 *
 * <p>Fixed dates come from {@link #today}, not the clock, so a test that passes today passes tomorrow.
 */
public final class TestDataFactory {

    /** The seed CI uses. Run with {@code -Dtestdata.seed=1234} to try other data. */
    public static final long DEFAULT_SEED = 20261228L;

    private static final String[] NEEDS = {"Breakfast", "Late checkout", "Airport pickup", "None"};

    private final long seed;
    private final Faker faker;
    private final LocalDate today;

    public TestDataFactory(long seed, LocalDate today) {
        this.seed = seed;
        // Indian English names, numbers from our own Random: same seed, same data.
        this.faker = new Faker(Locale.forLanguageTag("en-IN"), new Random(seed));
        this.today = today;
    }

    /** A factory with the seed from {@code -Dtestdata.seed}, or {@link #DEFAULT_SEED}. */
    public static TestDataFactory fromSystemProperty(LocalDate today) {
        return new TestDataFactory(Long.getLong("testdata.seed", DEFAULT_SEED), today);
    }

    public long seed() {
        return seed;
    }

    public Booking validBooking() {
        int nightsAhead = faker.number().numberBetween(1, 60);
        int nights = faker.number().numberBetween(1, 14);
        LocalDate checkin = today.plusDays(nightsAhead);
        return new Booking(
                faker.name().firstName(),
                faker.name().lastName(),
                faker.number().numberBetween(1_500, 25_000),
                faker.bool().bool(),
                new BookingDates(checkin.toString(), checkin.plusDays(nights).toString()),
                faker.options().option(NEEDS));
    }

    /** One booking with a changed first name: the usual shape of a negative test. */
    public static Booking withFirstname(Booking booking, String firstname) {
        return new Booking(firstname, booking.lastname(), booking.totalprice(), booking.depositpaid(),
                booking.bookingdates(), booking.additionalneeds());
    }

    /** The same booking with check-out before check-in. */
    public static Booking withDatesSwapped(Booking booking) {
        BookingDates dates = booking.bookingdates();
        return new Booking(booking.firstname(), booking.lastname(), booking.totalprice(), booking.depositpaid(),
                new BookingDates(dates.checkout(), dates.checkin()), booking.additionalneeds());
    }
}
