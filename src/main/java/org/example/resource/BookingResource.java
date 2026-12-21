package org.example.resource;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.example.constants.BookingConstants;
import org.example.dto.BookingResponse;
import org.example.dto.CreateBookingRequest;
import org.example.entity.Booking;
import org.example.entity.BookingStatus;
import org.example.mapper.BookingMapper;
import org.example.service.BookingService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(BookingConstants.BOOKINGS_PATH)
@RequiredArgsConstructor
public class BookingResource {

    private final BookingService bookingService;
    private final BookingMapper bookingMapper;

    @PostMapping
    public ResponseEntity<BookingResponse> createBooking(@Valid @RequestBody CreateBookingRequest request) {
        Booking created = this.bookingService.createBooking(
                request.flightId(),
                request.passengerId(),
                request.seatNumber());
        BookingResponse response = this.bookingMapper.toResponse(created);
        return ResponseEntity.created(URI.create("/api/bookings/" + response.id()))
                .body(response);
    }

    @GetMapping("/{id}")
    public BookingResponse getBookingById(@PathVariable String id) {
        return this.bookingMapper.toResponse(this.bookingService.getBookingById(id));
    }

    @GetMapping
    public List<BookingResponse> getBookings(
            @RequestParam(required = false) String flightId,
            @RequestParam(required = false) BookingStatus status) {
        return this.bookingService.getBookings(flightId, status).stream()
                .map(this.bookingMapper::toResponse)
                .toList();
    }

    @PostMapping("/{id}/confirm")
    public BookingResponse confirmBooking(@PathVariable String id) {
        return this.bookingMapper.toResponse(this.bookingService.confirmBooking(id));
    }

    @PostMapping("/{id}/check-in")
    public BookingResponse checkInBooking(@PathVariable String id) {
        return this.bookingMapper.toResponse(this.bookingService.checkInBooking(id));
    }

    @PostMapping("/{id}/cancel")
    public BookingResponse cancelBooking(@PathVariable String id) {
        return this.bookingMapper.toResponse(this.bookingService.cancelBooking(id));
    }
}
