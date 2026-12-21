package org.example.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.example.exception.DomainInvariantViolationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("Flight Domain Model Tests")
class FlightTest {

    private static final Instant DEPARTURE = Instant.parse("2027-06-15T12:00:00Z");

    @Test
    @DisplayName("Constructor trims text fields and rounds price to two decimals")
    void constructor_validInputs_normalizesFieldsAndRoundsPrice() {
        // given
        var price = new BigDecimal("199.995");

        // when
        var flight = new Flight(" PS101 ", " KBP ", " WAW ", DEPARTURE, 3, price);

        // then
        assertEquals("PS101", flight.getFlightNumber());
        assertEquals("KBP", flight.getOrigin());
        assertEquals("WAW", flight.getDestination());
        assertEquals(DEPARTURE, flight.getDepartureTime());
        assertEquals(3, flight.getCapacity());
        assertEquals(new BigDecimal("200.00"), flight.getPrice());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    @DisplayName("Constructor rejects blank flight number")
    void constructor_blankFlightNumber_throwsDomainException(String flightNumber) {
        // given
        var price = new BigDecimal("100.00");

        // when // then
        assertThrows(
                DomainInvariantViolationException.class,
                () -> new Flight(flightNumber, "KBP", "WAW", DEPARTURE, 10, price));
    }

    @Test
    @DisplayName("Constructor rejects identical origin and destination ignoring case")
    void constructor_sameOriginAndDestination_throwsDomainException() {
        // given
        var price = new BigDecimal("100.00");

        // when // then
        assertThrows(
                DomainInvariantViolationException.class,
                () -> new Flight("PS101", "KBP", "kbp", DEPARTURE, 10, price));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1, -50})
    @DisplayName("Constructor rejects non-positive capacity")
    void constructor_nonPositiveCapacity_throwsDomainException(int capacity) {
        // given
        var price = new BigDecimal("100.00");

        // when // then
        assertThrows(
                DomainInvariantViolationException.class,
                () -> new Flight("PS101", "KBP", "WAW", DEPARTURE, capacity, price));
    }

    @Test
    @DisplayName("Constructor rejects negative price")
    void constructor_negativePrice_throwsDomainException() {
        // given
        var negativePrice = new BigDecimal("-0.01");

        // when // then
        assertThrows(
                DomainInvariantViolationException.class,
                () -> new Flight("PS101", "KBP", "WAW", DEPARTURE, 10, negativePrice));
    }

    @Test
    @DisplayName("Constructor rejects null departure time")
    void constructor_nullDepartureTime_throwsDomainException() {
        // given
        var price = new BigDecimal("50.00");

        // when // then
        assertThrows(
                DomainInvariantViolationException.class,
                () -> new Flight("PS101", "KBP", "WAW", null, 10, price));
    }

    @ParameterizedTest
    @CsvSource({
            "2027-06-15T11:59:59Z, false",
            "2027-06-15T12:00:00Z, true",
            "2027-06-15T12:00:01Z, true"
    })
    @DisplayName("hasDeparted enforces departure boundary inclusively")
    void hasDeparted_boundaryTimestamps_returnsExpectedResult(String nowText, boolean expected) {
        // given
        var flight = new Flight("PS101", "KBP", "WAW", DEPARTURE, 10, new BigDecimal("100.00"));
        var now = Instant.parse(nowText);

        // when
        boolean result = flight.hasDeparted(now);

        // then
        assertEquals(expected, result);
    }

    @ParameterizedTest
    @CsvSource({
            "2027-06-14T11:59:59Z, false",
            "2027-06-14T12:00:00Z, true",
            "2027-06-15T11:59:59Z, true",
            "2027-06-15T12:00:00Z, false"
    })
    @DisplayName("canCheckInAt allows check-in only within [departure-24h, departure)")
    void canCheckInAt_boundaryTimestamps_returnsExpectedResult(String nowText, boolean expected) {
        // given
        var flight = new Flight("PS101", "KBP", "WAW", DEPARTURE, 10, new BigDecimal("100.00"));
        var now = Instant.parse(nowText);

        // when
        boolean result = flight.canCheckInAt(now);

        // then
        assertEquals(expected, result);
    }

    @ParameterizedTest
    @CsvSource({
            "2027-06-14T11:59:59Z, true",
            "2027-06-14T12:00:00Z, true",
            "2027-06-14T12:00:01Z, false"
    })
    @DisplayName("canCancelAt allows cancellation up to 24h before departure inclusively")
    void canCancelAt_boundaryTimestamps_returnsExpectedResult(String nowText, boolean expected) {
        // given
        var flight = new Flight("PS101", "KBP", "WAW", DEPARTURE, 10, new BigDecimal("100.00"));
        var now = Instant.parse(nowText);

        // when
        boolean result = flight.canCancelAt(now);

        // then
        assertEquals(expected, result);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"0", "-1", "4", "1A", "01", "abc", "   "})
    @DisplayName("validateSeatNumber rejects invalid or out-of-range seats")
    void validateSeatNumber_invalidSeat_throwsDomainException(String seatNumber) {
        // given
        var flight = new Flight("PS101", "KBP", "WAW", DEPARTURE, 3, new BigDecimal("100.00"));

        // when // then
        assertThrows(DomainInvariantViolationException.class, () -> flight.validateSeatNumber(seatNumber));
    }

    @Test
    @DisplayName("generateAllSeats produces sequential seat labels from 1 to capacity")
    void generateAllSeats_capacityThree_returnsOrderedList() {
        // given
        var flight = new Flight("PS101", "KBP", "WAW", DEPARTURE, 3, new BigDecimal("100.00"));

        // when
        List<String> seats = flight.generateAllSeats();

        // then
        assertEquals(List.of("1", "2", "3"), seats);
    }

    @Test
    @DisplayName("updateDetails replaces validated fields on existing flight")
    void updateDetails_validInputs_updatesFlightState() {
        // given
        var flight = new Flight("PS101", "KBP", "WAW", DEPARTURE, 5, new BigDecimal("100.00"));
        var updatedDeparture = DEPARTURE.plusSeconds(3600);

        // when
        flight.updateDetails("PS202", "LWO", "BER", updatedDeparture, 12, new BigDecimal("250.5"));

        // then
        assertEquals("PS202", flight.getFlightNumber());
        assertEquals("LWO", flight.getOrigin());
        assertEquals("BER", flight.getDestination());
        assertEquals(updatedDeparture, flight.getDepartureTime());
        assertEquals(12, flight.getCapacity());
        assertEquals(new BigDecimal("250.50"), flight.getPrice());
        assertTrue(flight.isWithin24Hours(updatedDeparture.minusSeconds(60)));
        assertFalse(flight.hasDeparted(updatedDeparture.minusSeconds(60)));
    }
}
