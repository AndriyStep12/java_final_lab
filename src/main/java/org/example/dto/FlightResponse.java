package org.example.dto;

import java.math.BigDecimal;
import java.time.Instant;
import lombok.Builder;

@Builder
public record FlightResponse(
        String id,
        String flightNumber,
        String origin,
        String destination,
        Instant departureTime,
        int capacity,
        BigDecimal price) {
}
