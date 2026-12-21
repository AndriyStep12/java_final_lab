package org.example.dto;

import java.util.List;
import lombok.Builder;

@Builder
public record AvailableSeatsResponse(
        String flightId,
        int capacity,
        List<String> occupiedSeats,
        List<String> availableSeats) {
}
