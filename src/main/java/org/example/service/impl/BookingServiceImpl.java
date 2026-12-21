package org.example.service.impl;

import jakarta.transaction.Transactional;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.example.entity.Booking;
import org.example.entity.BookingStatus;
import org.example.entity.Flight;
import org.example.entity.Passenger;
import org.example.exception.DomainInvariantViolationException;
import org.example.exception.ResourceNotFoundException;
import org.example.repository.BookingRepository;
import org.example.repository.FlightRepository;
import org.example.repository.PassengerRepository;
import org.example.service.BookingService;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Transactional
public class BookingServiceImpl implements BookingService {

    private final BookingRepository bookingRepository;
    private final FlightRepository flightRepository;
    private final PassengerRepository passengerRepository;
    private final Clock clock;

    @Override
    public Booking createBooking(String flightId, String passengerId, String seatNumber) {
        Flight flight = this.flightRepository.findById(flightId)
                .orElseThrow(() -> new ResourceNotFoundException("Flight not found with id: " + flightId));
        Passenger passenger = this.passengerRepository.findById(passengerId)
                .orElseThrow(() -> new ResourceNotFoundException("Passenger not found with id: " + passengerId));

        Instant now = Instant.now(this.clock);
        if (flight.hasDeparted(now)) {
            throw new DomainInvariantViolationException("Cannot book a flight that has already departed");
        }
        flight.validateSeatNumber(seatNumber);
        String normalizedSeat = seatNumber.trim();

        long activeBookings = this.bookingRepository.countActiveByFlightId(flightId);
        if (activeBookings >= flight.getCapacity()) {
            throw new DomainInvariantViolationException("Flight " + flight.getFlightNumber() + " is fully booked");
        }
        if (this.bookingRepository.existsActiveSeat(flightId, normalizedSeat)) {
            throw new DomainInvariantViolationException(
                    "Seat " + normalizedSeat + " is already booked on flight " + flight.getFlightNumber());
        }
        if (this.bookingRepository.existsActivePassengerOnFlight(flightId, passengerId)) {
            throw new DomainInvariantViolationException(
                    "Passenger already has an active booking on flight " + flight.getFlightNumber());
        }

        Booking booking = new Booking(flight, passenger, normalizedSeat, now);
        return this.bookingRepository.save(booking);
    }

    @Override
    public Booking getBookingById(String id) {
        return this.bookingRepository.findDetailedById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found with id: " + id));
    }

    @Override
    public List<Booking> getBookings(String flightId, BookingStatus status) {
        String normalizedFlightId = normalizeFilter(flightId);
        if (normalizedFlightId != null && status != null) {
            return this.bookingRepository.findDetailedByFlightStatus(normalizedFlightId, status);
        }
        if (normalizedFlightId != null) {
            return this.bookingRepository.findDetailedByFlightId(normalizedFlightId);
        }
        if (status != null) {
            return this.bookingRepository.findDetailedByStatus(status);
        }
        return this.bookingRepository.findAllDetailed();
    }

    @Override
    public Booking confirmBooking(String id) {
        Booking booking = getBookingById(id);
        booking.confirm(Instant.now(this.clock));
        return this.bookingRepository.save(booking);
    }

    @Override
    public Booking checkInBooking(String id) {
        Booking booking = getBookingById(id);
        booking.checkIn(Instant.now(this.clock));
        return this.bookingRepository.save(booking);
    }

    @Override
    public Booking cancelBooking(String id) {
        Booking booking = getBookingById(id);
        booking.cancel(Instant.now(this.clock));
        return this.bookingRepository.save(booking);
    }

    private String normalizeFilter(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
