package org.example.service;

import java.util.List;
import org.example.entity.Passenger;

public interface PassengerService {

    Passenger createPassenger(Passenger passenger);

    Passenger getPassengerById(String id);

    List<Passenger> getAllPassengers();

    Passenger updatePassenger(
            String id,
            String firstName,
            String lastName,
            String passportNumber,
            String email);

    void deletePassenger(String id);
}
