package org.example.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.example.constants.BookingConstants;
import org.example.exception.DomainInvariantViolationException;

@Entity
@Table(name = "flights")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString
public class Flight {

    @Id
    @EqualsAndHashCode.Include
    @Column(length = 36)
    private String id;

    @Column(name = "flight_number", nullable = false, unique = true, length = 20)
    private String flightNumber;

    @Column(nullable = false, length = 100)
    private String origin;

    @Column(nullable = false, length = 100)
    private String destination;

    @Column(name = "departure_time", nullable = false)
    private Instant departureTime;

    @Column(nullable = false)
    private int capacity;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    public Flight(
            String flightNumber,
            String origin,
            String destination,
            Instant departureTime,
            int capacity,
            BigDecimal price) {
        this.id = UUID.randomUUID().toString();
        assignValidatedFields(flightNumber, origin, destination, departureTime, capacity, price);
    }

    public void updateDetails(
            String flightNumber,
            String origin,
            String destination,
            Instant departureTime,
            int capacity,
            BigDecimal price) {
        assignValidatedFields(flightNumber, origin, destination, departureTime, capacity, price);
    }

    public boolean hasDeparted(Instant now) {
        requireInstant(now);
        return !this.departureTime.isAfter(now);
    }

    public boolean isWithin24Hours(Instant now) {
        requireInstant(now);
        Instant windowStart = this.departureTime.minus(
                BookingConstants.CHECK_IN_AND_CANCEL_WINDOW_HOURS,
                ChronoUnit.HOURS);
        return !now.isBefore(windowStart) && now.isBefore(this.departureTime);
    }

    public boolean canCheckInAt(Instant now) {
        return isWithin24Hours(now);
    }

    public boolean canCancelAt(Instant now) {
        requireInstant(now);
        Instant cancelDeadline = this.departureTime.minus(
                BookingConstants.CHECK_IN_AND_CANCEL_WINDOW_HOURS,
                ChronoUnit.HOURS);
        return !now.isAfter(cancelDeadline);
    }

    public void validateSeatNumber(String seatNumber) {
        String normalizedSeat = requireNonBlank(seatNumber, "Seat number must not be blank");
        if (!BookingConstants.SEAT_NUMBER_PATTERN.matcher(normalizedSeat).matches()) {
            throw new DomainInvariantViolationException(
                    "Seat number must be a positive integer between 1 and " + this.capacity);
        }
        int seatIndex = Integer.parseInt(normalizedSeat);
        if (seatIndex < 1 || seatIndex > this.capacity) {
            throw new DomainInvariantViolationException(
                    "Seat number " + normalizedSeat + " is out of range for flight capacity " + this.capacity);
        }
    }

    public List<String> generateAllSeats() {
        return IntStream.rangeClosed(1, this.capacity)
                .mapToObj(String::valueOf)
                .toList();
    }

    private void assignValidatedFields(
            String flightNumber,
            String origin,
            String destination,
            Instant departureTime,
            int capacity,
            BigDecimal price) {
        String normalizedFlightNumber = requireNonBlank(flightNumber, "Flight number must not be blank");
        String normalizedOrigin = requireNonBlank(origin, "Origin must not be blank");
        String normalizedDestination = requireNonBlank(destination, "Destination must not be blank");
        if (normalizedOrigin.equalsIgnoreCase(normalizedDestination)) {
            throw new DomainInvariantViolationException("Origin and destination must differ");
        }
        if (departureTime == null) {
            throw new DomainInvariantViolationException("Departure time must not be null");
        }
        if (capacity <= 0) {
            throw new DomainInvariantViolationException("Capacity must be greater than zero");
        }
        if (price == null || price.compareTo(BigDecimal.ZERO) < 0) {
            throw new DomainInvariantViolationException("Price must be zero or positive");
        }
        this.flightNumber = normalizedFlightNumber;
        this.origin = normalizedOrigin;
        this.destination = normalizedDestination;
        this.departureTime = departureTime;
        this.capacity = capacity;
        this.price = price.setScale(BookingConstants.PRICE_SCALE, RoundingMode.HALF_UP);
    }

    private String requireNonBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new DomainInvariantViolationException(message);
        }
        return value.trim();
    }

    private void requireInstant(Instant value) {
        if (value == null) {
            throw new DomainInvariantViolationException("Timestamp must not be null");
        }
    }
}
