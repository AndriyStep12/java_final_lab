package org.example.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.example.entity.Booking;
import org.example.entity.Flight;
import org.example.entity.Passenger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Testcontainers
@DisplayName("BookingRepository PostgreSQL 17 Integration Tests")
class BookingRepositoryIT {

    private static final Instant DEPARTURE = Instant.now().plus(72, ChronoUnit.HOURS).truncatedTo(ChronoUnit.SECONDS);

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    private FlightRepository flightRepository;

    @Autowired
    private PassengerRepository passengerRepository;

    @Autowired
    private BookingRepository bookingRepository;

    @Test
    @DisplayName("Partial unique index rejects duplicate active seat on the same flight")
    void saveAndFlush_duplicateActiveSeat_throwsDataIntegrityViolation() {
        // given
        var flight = this.flightRepository.saveAndFlush(
                new Flight("PS501", "KBP", "WAW", DEPARTURE, 5, new BigDecimal("100.00")));
        var firstPassenger = this.passengerRepository.saveAndFlush(
                new Passenger("Anna", "Koval", "AA100001", "anna.seat@example.com"));
        var secondPassenger = this.passengerRepository.saveAndFlush(
                new Passenger("Ivan", "Petrenko", "AA100002", "ivan.seat@example.com"));
        var now = DEPARTURE.minus(48, ChronoUnit.HOURS);
        this.bookingRepository.saveAndFlush(new Booking(flight, firstPassenger, "1", now));

        // when // then
        assertThrows(
                DataIntegrityViolationException.class,
                () -> this.bookingRepository.saveAndFlush(new Booking(flight, secondPassenger, "1", now)));
    }

    @Test
    @DisplayName("Partial unique index rejects second active booking for same passenger on same flight")
    void saveAndFlush_duplicateActivePassenger_throwsDataIntegrityViolation() {
        // given
        var flight = this.flightRepository.saveAndFlush(
                new Flight("PS502", "KBP", "BER", DEPARTURE, 5, new BigDecimal("120.00")));
        var passenger = this.passengerRepository.saveAndFlush(
                new Passenger("Olena", "Shevchenko", "AA100003", "olena.dup@example.com"));
        var now = DEPARTURE.minus(48, ChronoUnit.HOURS);
        this.bookingRepository.saveAndFlush(new Booking(flight, passenger, "1", now));

        // when // then
        assertThrows(
                DataIntegrityViolationException.class,
                () -> this.bookingRepository.saveAndFlush(new Booking(flight, passenger, "2", now)));
    }

    @Test
    @DisplayName("Cancelling a booking frees seat and passenger for rebooking under partial unique indexes")
    void saveAndFlush_afterCancellation_allowsRebookingSameSeatAndPassenger() {
        // given
        var flight = this.flightRepository.saveAndFlush(
                new Flight("PS503", "KBP", "PRG", DEPARTURE, 5, new BigDecimal("130.00")));
        var passenger = this.passengerRepository.saveAndFlush(
                new Passenger("Taras", "Bondar", "AA100004", "taras.rebook@example.com"));
        var now = DEPARTURE.minus(48, ChronoUnit.HOURS);
        var original = this.bookingRepository.saveAndFlush(new Booking(flight, passenger, "3", now));
        original.cancel(now.plusSeconds(60));
        this.bookingRepository.saveAndFlush(original);

        // when
        var rebooked = this.bookingRepository.saveAndFlush(new Booking(flight, passenger, "3", now.plusSeconds(120)));

        // then
        assertEquals("3", rebooked.getSeatNumber());
        assertEquals(1L, this.bookingRepository.countActiveByFlightId(flight.getId()));
        assertTrue(this.bookingRepository.existsActiveSeat(flight.getId(), "3"));
        assertFalse(this.bookingRepository.existsActiveSeat(flight.getId(), "1"));
    }
}
