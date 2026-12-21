package org.example.dto;

import java.math.BigDecimal;
import java.time.Instant;
import lombok.Builder;
import org.example.entity.BookingStatus;

@Builder
public record BookingResponse(
        String id,
        String flightId,
        String flightNumber,
        String passengerId,
        String passengerFullName,
        String seatNumber,
        BookingStatus status,
        BigDecimal price,
        Instant createdAt,
        Instant confirmedAt,
        Instant checkedInAt,
        Instant cancelledAt) {
}
