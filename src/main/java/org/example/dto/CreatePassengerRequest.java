package org.example.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.Builder;

@Builder
public record CreatePassengerRequest(
        @NotBlank String firstName,
        @NotBlank String lastName,
        @NotBlank String passportNumber,
        @NotBlank @Email String email) {
}
