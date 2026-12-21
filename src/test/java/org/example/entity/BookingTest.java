package org.example.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.example.exception.DomainInvariantViolationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Booking State Machine Tests")
class BookingTest {

    private static final Instant DEPARTURE = Instant.parse("2027-06-15T12:00:00Z");

    @Test
    @DisplayName("Constructor initializes CREATED status and snapshots flight price")
    void constructor_validInputs_createsBookingWithPriceSnapshot() {
        // given
        var flight = createFlight();
        var passenger = createPassenger();
        var createdAt = DEPARTURE.minus(48, ChronoUnit.HOURS);

        // when
        var booking = new Booking(flight, passenger, "2", createdAt);

        // then
        assertEquals(BookingStatus.CREATED, booking.getStatus());
        assertEquals("2", booking.getSeatNumber());
        assertEquals(new BigDecimal("150.00"), booking.getPrice());
        assertEquals(createdAt, booking.getCreatedAt());
    }

    @Test
    @DisplayName("Constructor rejects departed flight")
    void constructor_departedFlight_throwsDomainException() {
        // given
        var flight = createFlight();
        var passenger = createPassenger();

        // when // then
        assertThrows(
                DomainInvariantViolationException.class,
                () -> new Booking(flight, passenger, "1", DEPARTURE));
    }

    @Test
    @DisplayName("confirm transitions CREATED booking to CONFIRMED before departure")
    void confirm_createdBeforeDeparture_transitionsToConfirmed() {
        // given
        var booking = new Booking(createFlight(), createPassenger(), "1", DEPARTURE.minus(48, ChronoUnit.HOURS));
        var confirmedAt = DEPARTURE.minus(30, ChronoUnit.HOURS);

        // when
        booking.confirm(confirmedAt);

        // then
        assertEquals(BookingStatus.CONFIRMED, booking.getStatus());
        assertEquals(confirmedAt, booking.getConfirmedAt());
    }

    @Test
    @DisplayName("confirm rejects booking after flight departure")
    void confirm_afterDeparture_throwsDomainException() {
        // given
        var booking = new Booking(createFlight(), createPassenger(), "1", DEPARTURE.minus(48, ChronoUnit.HOURS));

        // when // then
        assertThrows(DomainInvariantViolationException.class, () -> booking.confirm(DEPARTURE));
    }

    @Test
    @DisplayName("confirm rejects already confirmed booking")
    void confirm_alreadyConfirmed_throwsDomainException() {
        // given
        var booking = createConfirmedBooking();

        // when // then
        assertThrows(
                DomainInvariantViolationException.class,
                () -> booking.confirm(DEPARTURE.minus(25, ChronoUnit.HOURS)));
    }

    @Test
    @DisplayName("checkIn succeeds at exact 24-hour boundary before departure")
    void checkIn_exact24HourBoundary_transitionsToCheckedIn() {
        // given
        var booking = createConfirmedBooking();
        var checkInTime = DEPARTURE.minus(24, ChronoUnit.HOURS);

        // when
        booking.checkIn(checkInTime);

        // then
        assertEquals(BookingStatus.CHECKED_IN, booking.getStatus());
        assertEquals(checkInTime, booking.getCheckedInAt());
    }

    @Test
    @DisplayName("checkIn rejects CREATED booking even within 24 hours")
    void checkIn_createdStatus_throwsDomainException() {
        // given
        var booking = new Booking(createFlight(), createPassenger(), "1", DEPARTURE.minus(12, ChronoUnit.HOURS));

        // when // then
        assertThrows(
                DomainInvariantViolationException.class,
                () -> booking.checkIn(DEPARTURE.minus(10, ChronoUnit.HOURS)));
    }

    @Test
    @DisplayName("checkIn rejects request earlier than 24 hours before departure")
    void checkIn_moreThan24HoursBeforeDeparture_throwsDomainException() {
        // given
        var booking = createConfirmedBooking();
        var tooEarly = DEPARTURE.minus(24, ChronoUnit.HOURS).minusSeconds(1);

        // when // then
        assertThrows(DomainInvariantViolationException.class, () -> booking.checkIn(tooEarly));
    }

    @Test
    @DisplayName("checkIn rejects request at departure time")
    void checkIn_atDepartureTime_throwsDomainException() {
        // given
        var booking = createConfirmedBooking();

        // when // then
        assertThrows(DomainInvariantViolationException.class, () -> booking.checkIn(DEPARTURE));
    }

    @Test
    @DisplayName("cancel transitions CREATED booking at exact 24-hour deadline")
    void cancel_createdAtExact24Hours_transitionsToCancelled() {
        // given
        var booking = new Booking(createFlight(), createPassenger(), "1", DEPARTURE.minus(48, ChronoUnit.HOURS));
        var cancelTime = DEPARTURE.minus(24, ChronoUnit.HOURS);

        // when
        booking.cancel(cancelTime);

        // then
        assertEquals(BookingStatus.CANCELLED, booking.getStatus());
        assertNotNull(booking.getCancelledAt());
        assertEquals(cancelTime, booking.getCancelledAt());
    }

    @Test
    @DisplayName("cancel transitions CONFIRMED booking more than 24 hours before departure")
    void cancel_confirmedBeforeDeadline_transitionsToCancelled() {
        // given
        var booking = createConfirmedBooking();
        var cancelTime = DEPARTURE.minus(30, ChronoUnit.HOURS);

        // when
        booking.cancel(cancelTime);

        // then
        assertEquals(BookingStatus.CANCELLED, booking.getStatus());
        assertEquals(cancelTime, booking.getCancelledAt());
    }

    @Test
    @DisplayName("cancel rejects request less than 24 hours before departure")
    void cancel_lessThan24HoursBeforeDeparture_throwsDomainException() {
        // given
        var booking = createConfirmedBooking();
        var tooLate = DEPARTURE.minus(24, ChronoUnit.HOURS).plusSeconds(1);

        // when // then
        assertThrows(DomainInvariantViolationException.class, () -> booking.cancel(tooLate));
    }

    @Test
    @DisplayName("cancel rejects CHECKED_IN booking")
    void cancel_checkedInStatus_throwsDomainException() {
        // given
        var booking = createConfirmedBooking();
        booking.checkIn(DEPARTURE.minus(12, ChronoUnit.HOURS));

        // when // then
        assertThrows(
                DomainInvariantViolationException.class,
                () -> booking.cancel(DEPARTURE.minus(30, ChronoUnit.HOURS)));
    }

    private Flight createFlight() {
        return new Flight("PS101", "KBP", "WAW", DEPARTURE, 5, new BigDecimal("150.00"));
    }

    private Passenger createPassenger() {
        return new Passenger("Ivan", "Petrenko", "CD998877", "ivan@example.com");
    }

    private Booking createConfirmedBooking() {
        var booking = new Booking(createFlight(), createPassenger(), "1", DEPARTURE.minus(48, ChronoUnit.HOURS));
        booking.confirm(DEPARTURE.minus(40, ChronoUnit.HOURS));
        return booking;
    }
}
