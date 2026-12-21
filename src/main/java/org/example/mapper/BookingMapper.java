package org.example.mapper;

import org.example.dto.BookingResponse;
import org.example.entity.Booking;
import org.springframework.stereotype.Component;

@Component
public class BookingMapper {

    public BookingResponse toResponse(Booking booking) {
        return BookingResponse.builder()
                .id(booking.getId())
                .flightId(booking.getFlight().getId())
                .flightNumber(booking.getFlight().getFlightNumber())
                .passengerId(booking.getPassenger().getId())
                .passengerFullName(booking.getPassenger().getFullName())
                .seatNumber(booking.getSeatNumber())
                .status(booking.getStatus())
                .price(booking.getPrice())
                .createdAt(booking.getCreatedAt())
                .confirmedAt(booking.getConfirmedAt())
                .checkedInAt(booking.getCheckedInAt())
                .cancelledAt(booking.getCancelledAt())
                .build();
    }
}
