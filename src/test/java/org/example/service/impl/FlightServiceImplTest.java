package org.example.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.example.entity.Flight;
import org.example.exception.DomainInvariantViolationException;
import org.example.exception.ResourceNotFoundException;
import org.example.repository.BookingRepository;
import org.example.repository.FlightRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("FlightServiceImpl Unit Tests")
class FlightServiceImplTest {

    private static final Instant DEPARTURE = Instant.parse("2027-06-15T12:00:00Z");

    @Mock
    private FlightRepository flightRepository;

    @Mock
    private BookingRepository bookingRepository;

    private FlightServiceImpl flightService;

    @BeforeEach
    void setUp() {
        this.flightService = new FlightServiceImpl(this.flightRepository, this.bookingRepository);
    }

    @Test
    @DisplayName("createFlight saves unique flight")
    void createFlight_uniqueFlightNumber_savesFlight() {
        // given
        var flight = createFlight("PS101", 10);
        when(this.flightRepository.existsByFlightNumber("PS101")).thenReturn(false);
        when(this.flightRepository.save(flight)).thenReturn(flight);

        // when
        var result = this.flightService.createFlight(flight);

        // then
        assertEquals(flight, result);
        verify(this.flightRepository).save(flight);
    }

    @Test
    @DisplayName("createFlight rejects duplicate flight number")
    void createFlight_duplicateFlightNumber_throwsDomainException() {
        // given
        var flight = createFlight("PS101", 10);
        when(this.flightRepository.existsByFlightNumber("PS101")).thenReturn(true);

        // when // then
        assertThrows(DomainInvariantViolationException.class, () -> this.flightService.createFlight(flight));
    }

    @Test
    @DisplayName("getFlightById throws ResourceNotFoundException when missing")
    void getFlightById_missingId_throwsNotFoundException() {
        // given
        when(this.flightRepository.findById("missing")).thenReturn(Optional.empty());

        // when // then
        assertThrows(ResourceNotFoundException.class, () -> this.flightService.getFlightById("missing"));
    }

    @Test
    @DisplayName("updateFlight rejects capacity smaller than active bookings")
    void updateFlight_capacityBelowActiveBookings_throwsDomainException() {
        // given
        var flight = createFlight("PS101", 10);
        when(this.flightRepository.findById(flight.getId())).thenReturn(Optional.of(flight));
        when(this.flightRepository.findByFlightNumber("PS101")).thenReturn(Optional.of(flight));
        when(this.bookingRepository.findActiveSeatNumbersByFlightId(flight.getId()))
                .thenReturn(List.of("1", "2", "3"));

        // when // then
        assertThrows(
                DomainInvariantViolationException.class,
                () -> this.flightService.updateFlight(
                        flight.getId(), "PS101", "KBP", "WAW", DEPARTURE, 2, new BigDecimal("120.00")));
    }

    @Test
    @DisplayName("updateFlight rejects capacity that invalidates existing higher seat number")
    void updateFlight_capacityBelowBookedSeatNumber_throwsDomainException() {
        // given
        var flight = createFlight("PS101", 10);
        when(this.flightRepository.findById(flight.getId())).thenReturn(Optional.of(flight));
        when(this.flightRepository.findByFlightNumber("PS101")).thenReturn(Optional.of(flight));
        when(this.bookingRepository.findActiveSeatNumbersByFlightId(flight.getId()))
                .thenReturn(List.of("5"));

        // when // then
        assertThrows(
                DomainInvariantViolationException.class,
                () -> this.flightService.updateFlight(
                        flight.getId(), "PS101", "KBP", "WAW", DEPARTURE, 4, new BigDecimal("120.00")));
    }

    @Test
    @DisplayName("deleteFlight rejects deletion when active bookings exist")
    void deleteFlight_hasActiveBookings_throwsDomainException() {
        // given
        var flight = createFlight("PS101", 10);
        when(this.flightRepository.findById(flight.getId())).thenReturn(Optional.of(flight));
        when(this.bookingRepository.countActiveByFlightId(flight.getId())).thenReturn(1L);

        // when // then
        assertThrows(DomainInvariantViolationException.class, () -> this.flightService.deleteFlight(flight.getId()));
    }

    @Test
    @DisplayName("deleteFlight removes fetched entity when no active bookings exist")
    void deleteFlight_noActiveBookings_deletesEntity() {
        // given
        var flight = createFlight("PS101", 10);
        when(this.flightRepository.findById(flight.getId())).thenReturn(Optional.of(flight));
        when(this.bookingRepository.countActiveByFlightId(flight.getId())).thenReturn(0L);

        // when
        this.flightService.deleteFlight(flight.getId());

        // then
        verify(this.flightRepository).delete(flight);
    }

    @Test
    @DisplayName("getOccupiedSeats sorts seat labels numerically")
    void getOccupiedSeats_unsortedSeats_returnsNumericallySortedSeats() {
        // given
        var flight = createFlight("PS101", 20);
        when(this.flightRepository.findById(flight.getId())).thenReturn(Optional.of(flight));
        when(this.bookingRepository.findActiveSeatNumbersByFlightId(flight.getId()))
                .thenReturn(List.of("10", "2", "1"));

        // when
        var result = this.flightService.getOccupiedSeats(flight.getId());

        // then
        assertEquals(List.of("1", "2", "10"), result);
    }

    private Flight createFlight(String flightNumber, int capacity) {
        return new Flight(flightNumber, "KBP", "WAW", DEPARTURE, capacity, new BigDecimal("120.00"));
    }
}
