package org.example.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.example.entity.Passenger;
import org.example.exception.DomainInvariantViolationException;
import org.example.exception.ResourceNotFoundException;
import org.example.repository.BookingRepository;
import org.example.repository.PassengerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
@DisplayName("PassengerServiceImpl Unit Tests")
class PassengerServiceImplTest {

    @Mock
    private PassengerRepository passengerRepository;

    @Mock
    private BookingRepository bookingRepository;

    private PassengerServiceImpl passengerService;

    @BeforeEach
    void setUp() {
        this.passengerService = new PassengerServiceImpl(this.passengerRepository, this.bookingRepository);
    }

    @Test
    @DisplayName("createPassenger saves unique passenger")
    void createPassenger_uniquePassportAndEmail_savesPassenger() {
        // given
        var passenger = new Passenger("Anna", "Koval", "AB123456", "anna@example.com");
        when(this.passengerRepository.existsByPassportNumber("AB123456")).thenReturn(false);
        when(this.passengerRepository.existsByEmailIgnoreCase("anna@example.com")).thenReturn(false);
        when(this.passengerRepository.save(passenger)).thenReturn(passenger);

        // when
        var result = this.passengerService.createPassenger(passenger);

        // then
        assertEquals(passenger, result);
        verify(this.passengerRepository).save(passenger);
    }

    @Test
    @DisplayName("createPassenger rejects duplicate passport number")
    void createPassenger_duplicatePassport_throwsDomainException() {
        // given
        var passenger = new Passenger("Anna", "Koval", "AB123456", "anna@example.com");
        when(this.passengerRepository.existsByPassportNumber("AB123456")).thenReturn(true);

        // when // then
        assertThrows(DomainInvariantViolationException.class, () -> this.passengerService.createPassenger(passenger));
    }

    @Test
    @DisplayName("createPassenger rejects duplicate email")
    void createPassenger_duplicateEmail_throwsDomainException() {
        // given
        var passenger = new Passenger("Anna", "Koval", "AB123456", "anna@example.com");
        when(this.passengerRepository.existsByPassportNumber("AB123456")).thenReturn(false);
        when(this.passengerRepository.existsByEmailIgnoreCase("anna@example.com")).thenReturn(true);

        // when // then
        assertThrows(DomainInvariantViolationException.class, () -> this.passengerService.createPassenger(passenger));
    }

    @Test
    @DisplayName("getPassengerById throws ResourceNotFoundException when missing")
    void getPassengerById_missingId_throwsNotFoundException() {
        // given
        when(this.passengerRepository.findById("missing")).thenReturn(Optional.empty());

        // when // then
        assertThrows(ResourceNotFoundException.class, () -> this.passengerService.getPassengerById("missing"));
    }

    @Test
    @DisplayName("updatePassenger rejects passport belonging to another passenger")
    void updatePassenger_conflictingPassport_throwsDomainException() {
        // given
        var existing = new Passenger("Anna", "Koval", "AB123456", "anna@example.com");
        var other = new Passenger("Ivan", "Petrenko", "CD654321", "ivan@example.com");
        when(this.passengerRepository.findById(existing.getId())).thenReturn(Optional.of(existing));
        when(this.passengerRepository.findByPassportNumber("CD654321")).thenReturn(Optional.of(other));

        // when // then
        assertThrows(
                DomainInvariantViolationException.class,
                () -> this.passengerService.updatePassenger(
                        existing.getId(), "Anna", "Koval", "CD654321", "anna@example.com"));
    }

    @Test
    @DisplayName("deletePassenger rejects deletion when active bookings exist")
    void deletePassenger_hasActiveBookings_throwsDomainException() {
        // given
        var existing = new Passenger("Anna", "Koval", "AB123456", "anna@example.com");
        when(this.passengerRepository.findById(existing.getId())).thenReturn(Optional.of(existing));
        when(this.bookingRepository.existsActiveByPassengerId(existing.getId())).thenReturn(true);

        // when // then
        assertThrows(
                DomainInvariantViolationException.class,
                () -> this.passengerService.deletePassenger(existing.getId()));
    }

    @Test
    @DisplayName("deletePassenger removes fetched entity when no active bookings exist")
    void deletePassenger_noActiveBookings_deletesEntity() {
        // given
        var existing = new Passenger("Anna", "Koval", "AB123456", "anna@example.com");
        when(this.passengerRepository.findById(existing.getId())).thenReturn(Optional.of(existing));
        when(this.bookingRepository.existsActiveByPassengerId(existing.getId())).thenReturn(false);

        // when
        this.passengerService.deletePassenger(existing.getId());

        // then
        verify(this.passengerRepository).delete(existing);
    }
}
