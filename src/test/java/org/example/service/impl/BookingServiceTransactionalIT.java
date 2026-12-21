package org.example.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.example.entity.BookingStatus;
import org.example.entity.Flight;
import org.example.entity.Passenger;
import org.example.exception.DomainInvariantViolationException;
import org.example.repository.BookingRepository;
import org.example.repository.FlightRepository;
import org.example.repository.PassengerRepository;
import org.example.service.BookingService;
import org.example.service.FlightService;
import org.example.service.PassengerService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest
@Testcontainers
@DisplayName("BookingService Transactional Integration Tests")
class BookingServiceTransactionalIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    private FlightService flightService;

    @Autowired
    private PassengerService passengerService;

    @Autowired
    private BookingService bookingService;

    @Autowired
    private BookingRepository bookingRepository;

    @Autowired
    private FlightRepository flightRepository;

    @Autowired
    private PassengerRepository passengerRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void cleanDatabase() {
        this.jdbcTemplate.execute("TRUNCATE TABLE bookings, flights, passengers CASCADE");
    }

    @Test
    @DisplayName("Rejected duplicate booking leaves persisted booking count unchanged")
    void createBooking_duplicateSeat_leavesDatabaseUnchanged() {
        // given
        var departure = Instant.now().plus(72, ChronoUnit.HOURS).truncatedTo(ChronoUnit.SECONDS);
        var flight = this.flightService.createFlight(
                new Flight("PS601", "KBP", "VIE", departure, 3, new BigDecimal("140.00")));
        var first = this.passengerService.createPassenger(
                new Passenger("Anna", "Koval", "BB100001", "anna.tx@example.com"));
        var second = this.passengerService.createPassenger(
                new Passenger("Ivan", "Petrenko", "BB100002", "ivan.tx@example.com"));
        this.bookingService.createBooking(flight.getId(), first.getId(), "1");

        // when
        assertThrows(
                DomainInvariantViolationException.class,
                () -> this.bookingService.createBooking(flight.getId(), second.getId(), "1"));

        // then
        assertEquals(1L, this.bookingRepository.countActiveByFlightId(flight.getId()));
        assertEquals(1L, this.flightRepository.count());
        assertEquals(2L, this.passengerRepository.count());
    }

    @Test
    @DisplayName("Rejected check-in from CREATED preserves persisted CREATED status")
    void checkInBooking_createdStatus_keepsDatabaseStatusUnchanged() {
        // given
        var departure = Instant.now().plus(12, ChronoUnit.HOURS).truncatedTo(ChronoUnit.SECONDS);
        var flight = this.flightService.createFlight(
                new Flight("PS602", "KBP", "WAW", departure, 3, new BigDecimal("95.00")));
        var passenger = this.passengerService.createPassenger(
                new Passenger("Olena", "Shevchenko", "BB100003", "olena.tx@example.com"));
        var booking = this.bookingService.createBooking(flight.getId(), passenger.getId(), "2");

        // when
        assertThrows(
                DomainInvariantViolationException.class,
                () -> this.bookingService.checkInBooking(booking.getId()));

        // then
        var persisted = this.bookingService.getBookingById(booking.getId());
        assertEquals(BookingStatus.CREATED, persisted.getStatus());
    }
}
