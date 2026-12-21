package org.example.mapper;

import java.util.List;
import org.example.dto.AvailableSeatsResponse;
import org.example.dto.CreateFlightRequest;
import org.example.dto.FlightResponse;
import org.example.entity.Flight;
import org.springframework.stereotype.Component;

@Component
public class FlightMapper {

    public Flight toEntity(CreateFlightRequest request) {
        return new Flight(
                request.flightNumber(),
                request.origin(),
                request.destination(),
                request.departureTime(),
                request.capacity(),
                request.price());
    }

    public FlightResponse toResponse(Flight flight) {
        return FlightResponse.builder()
                .id(flight.getId())
                .flightNumber(flight.getFlightNumber())
                .origin(flight.getOrigin())
                .destination(flight.getDestination())
                .departureTime(flight.getDepartureTime())
                .capacity(flight.getCapacity())
                .price(flight.getPrice())
                .build();
    }

    public AvailableSeatsResponse toAvailableSeatsResponse(
            Flight flight,
            List<String> occupiedSeats,
            List<String> availableSeats) {
        return AvailableSeatsResponse.builder()
                .flightId(flight.getId())
                .capacity(flight.getCapacity())
                .occupiedSeats(occupiedSeats)
                .availableSeats(availableSeats)
                .build();
    }
}
