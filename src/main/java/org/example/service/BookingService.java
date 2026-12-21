package org.example.service;

import java.util.List;
import org.example.entity.Booking;
import org.example.entity.BookingStatus;

public interface BookingService {

    Booking createBooking(String flightId, String passengerId, String seatNumber);

    Booking getBookingById(String id);

    List<Booking> getBookings(String flightId, BookingStatus status);

    Booking confirmBooking(String id);

    Booking checkInBooking(String id);

    Booking cancelBooking(String id);
}
