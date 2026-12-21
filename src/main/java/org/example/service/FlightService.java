package org.example.service;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.example.entity.Flight;

public interface FlightService {

    Flight createFlight(Flight flight);

    Flight getFlightById(String id);

    List<Flight> getAllFlights(String origin, String destination);

    Flight updateFlight(
            String id,
            String flightNumber,
            String origin,
            String destination,
            Instant departureTime,
            int capacity,
            BigDecimal price);

    void deleteFlight(String id);

    List<String> getOccupiedSeats(String flightId);
}
