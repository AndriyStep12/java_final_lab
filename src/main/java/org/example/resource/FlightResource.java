package org.example.resource;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.example.constants.BookingConstants;
import org.example.dto.AvailableSeatsResponse;
import org.example.dto.CreateFlightRequest;
import org.example.dto.FlightResponse;
import org.example.dto.UpdateFlightRequest;
import org.example.entity.Flight;
import org.example.mapper.FlightMapper;
import org.example.service.FlightService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(BookingConstants.FLIGHTS_PATH)
@RequiredArgsConstructor
public class FlightResource {

    private final FlightService flightService;
    private final FlightMapper flightMapper;

    @PostMapping
    public ResponseEntity<FlightResponse> createFlight(@Valid @RequestBody CreateFlightRequest request) {
        Flight created = this.flightService.createFlight(this.flightMapper.toEntity(request));
        FlightResponse response = this.flightMapper.toResponse(created);
        return ResponseEntity.created(URI.create(BookingConstants.FLIGHTS_PATH + "/" + response.id()))
                .body(response);
    }

    @GetMapping("/{id}")
    public FlightResponse getFlightById(@PathVariable String id) {
        return this.flightMapper.toResponse(this.flightService.getFlightById(id));
    }

    @GetMapping
    public List<FlightResponse> getAllFlights(
            @RequestParam(required = false) String origin,
            @RequestParam(required = false) String destination) {
        return this.flightService.getAllFlights(origin, destination).stream()
                .map(this.flightMapper::toResponse)
                .toList();
    }

    @PutMapping("/{id}")
    public FlightResponse updateFlight(
            @PathVariable String id,
            @Valid @RequestBody UpdateFlightRequest request) {
        Flight updated = this.flightService.updateFlight(
                id,
                request.flightNumber(),
                request.origin(),
                request.destination(),
                request.departureTime(),
                request.capacity(),
                request.price());
        return this.flightMapper.toResponse(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteFlight(@PathVariable String id) {
        this.flightService.deleteFlight(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{id}/seats")
    public AvailableSeatsResponse getAvailableSeats(@PathVariable String id) {
        Flight flight = this.flightService.getFlightById(id);
        List<String> occupiedSeats = this.flightService.getOccupiedSeats(id);
        Set<String> occupiedSeatSet = Set.copyOf(occupiedSeats);
        List<String> availableSeats = flight.generateAllSeats().stream()
                .filter(seat -> !occupiedSeatSet.contains(seat))
                .toList();
        return this.flightMapper.toAvailableSeatsResponse(flight, occupiedSeats, availableSeats);
    }
}
