package org.example.dto;

import lombok.Builder;

@Builder
public record PassengerResponse(
        String id,
        String firstName,
        String lastName,
        String passportNumber,
        String email) {
}
