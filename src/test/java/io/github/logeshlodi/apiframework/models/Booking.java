package io.github.logeshlodi.apiframework.models;

/** Restful-Booker booking payload (used by the live module). Records give immutable, compact models. */
public record Booking(String firstname, String lastname, int totalprice, boolean depositpaid,
        BookingDates bookingdates, String additionalneeds) {
}
