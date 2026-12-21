package org.example.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.Instant;
import lombok.Builder;

@Builder
public record CreateFlightRequest(
        @NotBlank String flightNumber,
        @NotBlank String origin,
        @NotBlank String destination,
        @NotNull Instant departureTime,
        @Positive int capacity,
        @NotNull @DecimalMin("0.00") BigDecimal price) {
}
