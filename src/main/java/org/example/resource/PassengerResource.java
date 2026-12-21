package org.example.resource;

import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.example.constants.BookingConstants;
import org.example.dto.CreatePassengerRequest;
import org.example.dto.PassengerResponse;
import org.example.dto.UpdatePassengerRequest;
import org.example.entity.Passenger;
import org.example.mapper.PassengerMapper;
import org.example.service.PassengerService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(BookingConstants.PASSENGERS_PATH)
@RequiredArgsConstructor
public class PassengerResource {

    private final PassengerService passengerService;
    private final PassengerMapper passengerMapper;

    @PostMapping
    public ResponseEntity<PassengerResponse> createPassenger(@Valid @RequestBody CreatePassengerRequest request) {
        Passenger created = this.passengerService.createPassenger(this.passengerMapper.toEntity(request));
        PassengerResponse response = this.passengerMapper.toResponse(created);
        return ResponseEntity.status(HttpStatus.CREATED)
                .header(HttpHeaders.LOCATION, BookingConstants.PASSENGERS_PATH + "/" + response.id())
                .body(response);
    }

    @GetMapping("/{id}")
    public PassengerResponse getPassengerById(@PathVariable String id) {
        return this.passengerMapper.toResponse(this.passengerService.getPassengerById(id));
    }

    @GetMapping
    public List<PassengerResponse> getAllPassengers() {
        return this.passengerService.getAllPassengers().stream()
                .map(this.passengerMapper::toResponse)
                .toList();
    }

    @PutMapping("/{id}")
    public PassengerResponse updatePassenger(
            @PathVariable String id,
            @Valid @RequestBody UpdatePassengerRequest request) {
        Passenger updated = this.passengerService.updatePassenger(
                id,
                request.firstName(),
                request.lastName(),
                request.passportNumber(),
                request.email());
        return this.passengerMapper.toResponse(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deletePassenger(@PathVariable String id) {
        this.passengerService.deletePassenger(id);
        return ResponseEntity.noContent().build();
    }
}
