package org.example.mapper;

import org.example.dto.CreatePassengerRequest;
import org.example.dto.PassengerResponse;
import org.example.entity.Passenger;
import org.springframework.stereotype.Component;

@Component
public class PassengerMapper {

    public Passenger toEntity(CreatePassengerRequest request) {
        return new Passenger(
                request.firstName(),
                request.lastName(),
                request.passportNumber(),
                request.email());
    }

    public PassengerResponse toResponse(Passenger passenger) {
        return PassengerResponse.builder()
                .id(passenger.getId())
                .firstName(passenger.getFirstName())
                .lastName(passenger.getLastName())
                .passportNumber(passenger.getPassportNumber())
                .email(passenger.getEmail())
                .build();
    }
}
