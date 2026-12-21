package org.example.service.impl;

import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.example.entity.Flight;
import org.example.exception.DomainInvariantViolationException;
import org.example.exception.ResourceNotFoundException;
import org.example.repository.BookingRepository;
import org.example.repository.FlightRepository;
import org.example.service.FlightService;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Transactional
public class FlightServiceImpl implements FlightService {

    private final FlightRepository flightRepository;
    private final BookingRepository bookingRepository;

    @Override
    public Flight createFlight(Flight flight) {
        if (this.flightRepository.existsByFlightNumber(flight.getFlightNumber())) {
            throw new DomainInvariantViolationException(
                    "Flight with number " + flight.getFlightNumber() + " already exists");
        }
        return this.flightRepository.save(flight);
    }

    @Override
    public Flight getFlightById(String id) {
        return this.flightRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Flight not found with id: " + id));
    }

    @Override
    public List<Flight> getAllFlights(String origin, String destination) {
        String normalizedOrigin = normalizeFilter(origin);
        String normalizedDestination = normalizeFilter(destination);
        if (normalizedOrigin != null && normalizedDestination != null) {
            return this.flightRepository.findByRoute(normalizedOrigin, normalizedDestination);
        }
        if (normalizedOrigin != null) {
            return this.flightRepository.findByOriginIgnoreCaseOrderByDepartureTimeAsc(normalizedOrigin);
        }
        if (normalizedDestination != null) {
            return this.flightRepository.findByDestinationIgnoreCaseOrderByDepartureTimeAsc(normalizedDestination);
        }
        return this.flightRepository.findAllByOrderByDepartureTimeAsc();
    }

    @Override
    public Flight updateFlight(
            String id,
            String flightNumber,
            String origin,
            String destination,
            Instant departureTime,
            int capacity,
            BigDecimal price) {
        Flight existingFlight = getFlightById(id);
        validateFlightNumberUniqueness(id, flightNumber);
        validateCapacityAgainstActiveBookings(id, capacity);
        existingFlight.updateDetails(flightNumber, origin, destination, departureTime, capacity, price);
        return this.flightRepository.save(existingFlight);
    }

    @Override
    public void deleteFlight(String id) {
        Flight existingFlight = getFlightById(id);
        if (this.bookingRepository.countActiveByFlightId(id) > 0) {
            throw new DomainInvariantViolationException(
                    "Cannot delete flight with id " + id + " because it has active bookings");
        }
        this.flightRepository.delete(existingFlight);
    }

    @Override
    public List<String> getOccupiedSeats(String flightId) {
        getFlightById(flightId);
        return this.bookingRepository.findActiveSeatNumbersByFlightId(flightId).stream()
                .sorted(Comparator.comparingInt(Integer::parseInt))
                .toList();
    }

    private void validateFlightNumberUniqueness(String id, String flightNumber) {
        if (flightNumber == null || flightNumber.isBlank()) {
            return;
        }
        Optional<Flight> duplicate = this.flightRepository.findByFlightNumber(flightNumber.trim());
        if (duplicate.isPresent() && !duplicate.get().getId().equals(id)) {
            throw new DomainInvariantViolationException(
                    "Flight with number " + flightNumber.trim() + " already exists");
        }
    }

    private void validateCapacityAgainstActiveBookings(String flightId, int newCapacity) {
        List<String> occupiedSeats = this.bookingRepository.findActiveSeatNumbersByFlightId(flightId);
        if (newCapacity < occupiedSeats.size()) {
            throw new DomainInvariantViolationException(
                    "Flight capacity " + newCapacity + " cannot be less than active bookings count "
                            + occupiedSeats.size());
        }
        boolean hasOutOfRangeSeat = occupiedSeats.stream()
                .mapToInt(Integer::parseInt)
                .anyMatch(seatIndex -> seatIndex > newCapacity);
        if (hasOutOfRangeSeat) {
            throw new DomainInvariantViolationException(
                    "Flight capacity " + newCapacity + " cannot invalidate already booked seat numbers");
        }
    }

    private String normalizeFilter(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
