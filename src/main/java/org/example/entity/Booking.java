package org.example.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.example.exception.DomainInvariantViolationException;

@Entity
@Table(name = "bookings")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString(exclude = {"flight", "passenger"})
public class Booking {

    @Id
    @EqualsAndHashCode.Include
    @Column(length = 36)
    private String id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "flight_id", nullable = false)
    private Flight flight;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "passenger_id", nullable = false)
    private Passenger passenger;

    @Column(name = "seat_number", nullable = false, length = 10)
    private String seatNumber;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BookingStatus status = BookingStatus.CREATED;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "confirmed_at")
    private Instant confirmedAt;

    @Column(name = "checked_in_at")
    private Instant checkedInAt;

    @Column(name = "cancelled_at")
    private Instant cancelledAt;

    @Version
    @Column(nullable = false)
    private Integer version;

    public Booking(Flight flight, Passenger passenger, String seatNumber, Instant now) {
        if (flight == null) {
            throw new DomainInvariantViolationException("Flight must not be null");
        }
        if (passenger == null) {
            throw new DomainInvariantViolationException("Passenger must not be null");
        }
        if (now == null) {
            throw new DomainInvariantViolationException("Creation timestamp must not be null");
        }
        if (flight.hasDeparted(now)) {
            throw new DomainInvariantViolationException("Cannot book a flight that has already departed");
        }
        flight.validateSeatNumber(seatNumber);
        this.id = UUID.randomUUID().toString();
        this.flight = flight;
        this.passenger = passenger;
        this.seatNumber = seatNumber.trim();
        this.price = flight.getPrice();
        this.createdAt = now;
    }

    public void confirm(Instant now) {
        requireInstant(now);
        if (this.status != BookingStatus.CREATED) {
            throw new DomainInvariantViolationException(
                    "Booking can only be confirmed from CREATED status, current status: " + this.status);
        }
        if (this.flight.hasDeparted(now)) {
            throw new DomainInvariantViolationException("Cannot confirm a booking after flight departure");
        }
        this.status = BookingStatus.CONFIRMED;
        this.confirmedAt = now;
    }

    public void checkIn(Instant now) {
        requireInstant(now);
        if (this.status != BookingStatus.CONFIRMED) {
            throw new DomainInvariantViolationException(
                    "Booking can only be checked in from CONFIRMED status, current status: " + this.status);
        }
        if (!this.flight.canCheckInAt(now)) {
            throw new DomainInvariantViolationException(
                    "Check-in is only allowed within 24 hours before flight departure");
        }
        this.status = BookingStatus.CHECKED_IN;
        this.checkedInAt = now;
    }

    public void cancel(Instant now) {
        requireInstant(now);
        if (this.status != BookingStatus.CREATED && this.status != BookingStatus.CONFIRMED) {
            throw new DomainInvariantViolationException(
                    "Booking can only be cancelled from CREATED or CONFIRMED status, current status: " + this.status);
        }
        if (!this.flight.canCancelAt(now)) {
            throw new DomainInvariantViolationException(
                    "Booking cannot be cancelled less than 24 hours before flight departure");
        }
        this.status = BookingStatus.CANCELLED;
        this.cancelledAt = now;
    }

    private void requireInstant(Instant value) {
        if (value == null) {
            throw new DomainInvariantViolationException("Timestamp must not be null");
        }
    }
}
