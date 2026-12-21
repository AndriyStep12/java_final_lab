package org.example.service.impl;

import jakarta.transaction.Transactional;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.example.entity.Passenger;
import org.example.exception.DomainInvariantViolationException;
import org.example.exception.ResourceNotFoundException;
import org.example.repository.BookingRepository;
import org.example.repository.PassengerRepository;
import org.example.service.PassengerService;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Transactional
public class PassengerServiceImpl implements PassengerService {

    private final PassengerRepository passengerRepository;
    private final BookingRepository bookingRepository;

    @Override
    public Passenger createPassenger(Passenger passenger) {
        if (this.passengerRepository.existsByPassportNumber(passenger.getPassportNumber())) {
            throw new DomainInvariantViolationException(
                    "Passenger with passport number " + passenger.getPassportNumber() + " already exists");
        }
        if (this.passengerRepository.existsByEmailIgnoreCase(passenger.getEmail())) {
            throw new DomainInvariantViolationException(
                    "Passenger with email " + passenger.getEmail() + " already exists");
        }
        return this.passengerRepository.save(passenger);
    }

    @Override
    public Passenger getPassengerById(String id) {
        return this.passengerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Passenger not found with id: " + id));
    }

    @Override
    public List<Passenger> getAllPassengers() {
        return this.passengerRepository.findAllByOrderByLastNameAsc();
    }

    @Override
    public Passenger updatePassenger(
            String id,
            String firstName,
            String lastName,
            String passportNumber,
            String email) {
        Passenger existingPassenger = getPassengerById(id);
        validatePassportUniqueness(id, passportNumber);
        validateEmailUniqueness(id, email);
        existingPassenger.updateDetails(firstName, lastName, passportNumber, email);
        return this.passengerRepository.save(existingPassenger);
    }

    @Override
    public void deletePassenger(String id) {
        Passenger existingPassenger = getPassengerById(id);
        if (this.bookingRepository.existsActiveByPassengerId(id)) {
            throw new DomainInvariantViolationException(
                    "Cannot delete passenger with id " + id + " because they have active bookings");
        }
        this.passengerRepository.delete(existingPassenger);
    }

    private void validatePassportUniqueness(String id, String passportNumber) {
        if (passportNumber == null || passportNumber.isBlank()) {
            return;
        }
        String normalizedPassport = passportNumber.trim();
        Optional<Passenger> duplicate = this.passengerRepository.findByPassportNumber(normalizedPassport);
        if (duplicate.isPresent() && !duplicate.get().getId().equals(id)) {
            throw new DomainInvariantViolationException(
                    "Passenger with passport number " + normalizedPassport + " already exists");
        }
    }

    private void validateEmailUniqueness(String id, String email) {
        if (email == null || email.isBlank()) {
            return;
        }
        String normalizedEmail = email.trim();
        Optional<Passenger> duplicate = this.passengerRepository.findByEmailIgnoreCase(normalizedEmail);
        if (duplicate.isPresent() && !duplicate.get().getId().equals(id)) {
            throw new DomainInvariantViolationException(
                    "Passenger with email " + normalizedEmail + " already exists");
        }
    }
}
