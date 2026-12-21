package org.example.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Builder;

@Builder
public record CreateBookingRequest(
        @NotBlank String flightId,
        @NotBlank String passengerId,
        @NotBlank String seatNumber) {
}
