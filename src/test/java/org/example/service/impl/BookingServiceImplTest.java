package org.example.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import org.example.entity.Booking;
import org.example.entity.BookingStatus;
import org.example.entity.Flight;
import org.example.entity.Passenger;
import org.example.exception.DomainInvariantViolationException;
import org.example.exception.ResourceNotFoundException;
import org.example.repository.BookingRepository;
import org.example.repository.FlightRepository;
import org.example.repository.PassengerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("BookingServiceImpl Unit Tests")
class BookingServiceImplTest {

    private static final Instant FIXED_NOW = Instant.parse("2027-06-13T12:00:00Z");
    private static final Instant DEPARTURE = FIXED_NOW.plus(48, ChronoUnit.HOURS);

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private FlightRepository flightRepository;

    @Mock
    private PassengerRepository passengerRepository;

    private BookingServiceImpl bookingService;

    @BeforeEach
    void setUp() {
        var fixedClock = Clock.fixed(FIXED_NOW, ZoneOffset.UTC);
        this.bookingService = new BookingServiceImpl(
                this.bookingRepository,
                this.flightRepository,
                this.passengerRepository,
                fixedClock);
    }

    @Test
    @DisplayName("createBooking persists CREATED booking when all checks pass")
    void createBooking_validRequest_savesBooking() {
        // given
        var flight = createFlight(5, DEPARTURE);
        var passenger = createPassenger();
        when(this.flightRepository.findById(flight.getId())).thenReturn(Optional.of(flight));
        when(this.passengerRepository.findById(passenger.getId())).thenReturn(Optional.of(passenger));
        when(this.bookingRepository.countActiveByFlightId(flight.getId())).thenReturn(0L);
        when(this.bookingRepository.existsActiveSeat(flight.getId(), "2")).thenReturn(false);
        when(this.bookingRepository.existsActivePassengerOnFlight(flight.getId(), passenger.getId()))
                .thenReturn(false);
        when(this.bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> invocation.getArgument(0));

        // when
        var result = this.bookingService.createBooking(flight.getId(), passenger.getId(), "2");

        // then
        assertEquals(BookingStatus.CREATED, result.getStatus());
        assertEquals("2", result.getSeatNumber());
        assertEquals(FIXED_NOW, result.getCreatedAt());
        verify(this.bookingRepository).save(any(Booking.class));
    }

    @Test
    @DisplayName("createBooking throws ResourceNotFoundException when flight does not exist")
    void createBooking_missingFlight_throwsNotFoundException() {
        // given
        when(this.flightRepository.findById("missing")).thenReturn(Optional.empty());

        // when // then
        assertThrows(
                ResourceNotFoundException.class,
                () -> this.bookingService.createBooking("missing", "passenger-id", "1"));
    }

    @Test
    @DisplayName("createBooking throws ResourceNotFoundException when passenger does not exist")
    void createBooking_missingPassenger_throwsNotFoundException() {
        // given
        var flight = createFlight(5, DEPARTURE);
        when(this.flightRepository.findById(flight.getId())).thenReturn(Optional.of(flight));
        when(this.passengerRepository.findById("missing")).thenReturn(Optional.empty());

        // when // then
        assertThrows(
                ResourceNotFoundException.class,
                () -> this.bookingService.createBooking(flight.getId(), "missing", "1"));
    }

    @Test
    @DisplayName("createBooking rejects booking when flight is at capacity")
    void createBooking_flightFull_throwsDomainException() {
        // given
        var flight = createFlight(2, DEPARTURE);
        var passenger = createPassenger();
        when(this.flightRepository.findById(flight.getId())).thenReturn(Optional.of(flight));
        when(this.passengerRepository.findById(passenger.getId())).thenReturn(Optional.of(passenger));
        when(this.bookingRepository.countActiveByFlightId(flight.getId())).thenReturn(2L);

        // when // then
        assertThrows(
                DomainInvariantViolationException.class,
                () -> this.bookingService.createBooking(flight.getId(), passenger.getId(), "1"));
    }

    @Test
    @DisplayName("createBooking rejects booking when seat is already taken")
    void createBooking_seatTaken_throwsDomainException() {
        // given
        var flight = createFlight(5, DEPARTURE);
        var passenger = createPassenger();
        when(this.flightRepository.findById(flight.getId())).thenReturn(Optional.of(flight));
        when(this.passengerRepository.findById(passenger.getId())).thenReturn(Optional.of(passenger));
        when(this.bookingRepository.countActiveByFlightId(flight.getId())).thenReturn(1L);
        when(this.bookingRepository.existsActiveSeat(flight.getId(), "1")).thenReturn(true);

        // when // then
        assertThrows(
                DomainInvariantViolationException.class,
                () -> this.bookingService.createBooking(flight.getId(), passenger.getId(), "1"));
    }

    @Test
    @DisplayName("createBooking rejects duplicate active booking for same passenger on flight")
    void createBooking_duplicatePassenger_throwsDomainException() {
        // given
        var flight = createFlight(5, DEPARTURE);
        var passenger = createPassenger();
        when(this.flightRepository.findById(flight.getId())).thenReturn(Optional.of(flight));
        when(this.passengerRepository.findById(passenger.getId())).thenReturn(Optional.of(passenger));
        when(this.bookingRepository.countActiveByFlightId(flight.getId())).thenReturn(1L);
        when(this.bookingRepository.existsActiveSeat(flight.getId(), "2")).thenReturn(false);
        when(this.bookingRepository.existsActivePassengerOnFlight(flight.getId(), passenger.getId()))
                .thenReturn(true);

        // when // then
        assertThrows(
                DomainInvariantViolationException.class,
                () -> this.bookingService.createBooking(flight.getId(), passenger.getId(), "2"));
    }

    @Test
    @DisplayName("confirmBooking transitions booking to CONFIRMED using injected clock")
    void confirmBooking_validCreatedBooking_savesConfirmedBooking() {
        // given
        var booking = new Booking(createFlight(5, DEPARTURE), createPassenger(), "1", FIXED_NOW.minusSeconds(300));
        when(this.bookingRepository.findDetailedById(booking.getId())).thenReturn(Optional.of(booking));
        when(this.bookingRepository.save(booking)).thenReturn(booking);

        // when
        var result = this.bookingService.confirmBooking(booking.getId());

        // then
        assertEquals(BookingStatus.CONFIRMED, result.getStatus());
        assertEquals(FIXED_NOW, result.getConfirmedAt());
    }

    @Test
    @DisplayName("checkInBooking transitions CONFIRMED booking within 24h window")
    void checkInBooking_within24Hours_savesCheckedInBooking() {
        // given
        var imminentDeparture = FIXED_NOW.plus(12, ChronoUnit.HOURS);
        var booking = new Booking(
                createFlight(5, imminentDeparture),
                createPassenger(),
                "1",
                FIXED_NOW.minus(24, ChronoUnit.HOURS));
        booking.confirm(FIXED_NOW.minus(12, ChronoUnit.HOURS));
        when(this.bookingRepository.findDetailedById(booking.getId())).thenReturn(Optional.of(booking));
        when(this.bookingRepository.save(booking)).thenReturn(booking);

        // when
        var result = this.bookingService.checkInBooking(booking.getId());

        // then
        assertEquals(BookingStatus.CHECKED_IN, result.getStatus());
        assertEquals(FIXED_NOW, result.getCheckedInAt());
    }

    @Test
    @DisplayName("cancelBooking transitions booking to CANCELLED when at least 24h remain")
    void cancelBooking_before24HourDeadline_savesCancelledBooking() {
        // given
        var booking = new Booking(createFlight(5, DEPARTURE), createPassenger(), "1", FIXED_NOW.minusSeconds(300));
        when(this.bookingRepository.findDetailedById(booking.getId())).thenReturn(Optional.of(booking));
        when(this.bookingRepository.save(booking)).thenReturn(booking);

        // when
        var result = this.bookingService.cancelBooking(booking.getId());

        // then
        assertEquals(BookingStatus.CANCELLED, result.getStatus());
        assertEquals(FIXED_NOW, result.getCancelledAt());
    }

    private Flight createFlight(int capacity, Instant departure) {
        return new Flight("PS101", "KBP", "WAW", departure, capacity, new BigDecimal("180.00"));
    }

    private Passenger createPassenger() {
        return new Passenger("Anna", "Koval", "AB123456", "anna@example.com");
    }
}
