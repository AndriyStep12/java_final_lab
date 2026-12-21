package org.example.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.example.exception.DomainInvariantViolationException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

@DisplayName("Passenger Domain Model Tests")
class PassengerTest {

    @Test
    @DisplayName("Constructor trims fields and exposes full name")
    void constructor_validInputs_normalizesFields() {
        // given // when
        var passenger = new Passenger(" Anna ", " Koval ", " AB123456 ", " anna@example.com ");

        // then
        assertEquals("Anna", passenger.getFirstName());
        assertEquals("Koval", passenger.getLastName());
        assertEquals("AB123456", passenger.getPassportNumber());
        assertEquals("anna@example.com", passenger.getEmail());
        assertEquals("Anna Koval", passenger.getFullName());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "not-an-email", "missing@domain", "@example.com"})
    @DisplayName("Constructor rejects blank or malformed email")
    void constructor_invalidEmail_throwsDomainException(String email) {
        // given // when // then
        assertThrows(
                DomainInvariantViolationException.class,
                () -> new Passenger("Anna", "Koval", "AB123456", email));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    @DisplayName("Constructor rejects blank passport number")
    void constructor_blankPassport_throwsDomainException(String passportNumber) {
        // given // when // then
        assertThrows(
                DomainInvariantViolationException.class,
                () -> new Passenger("Anna", "Koval", passportNumber, "anna@example.com"));
    }

    @Test
    @DisplayName("updateDetails modifies validated passenger attributes")
    void updateDetails_validInputs_updatesState() {
        // given
        var passenger = new Passenger("Anna", "Koval", "AB123456", "anna@example.com");

        // when
        passenger.updateDetails("Olena", "Shevchenko", "CD654321", "olena@example.com");

        // then
        assertEquals("Olena", passenger.getFirstName());
        assertEquals("Shevchenko", passenger.getLastName());
        assertEquals("CD654321", passenger.getPassportNumber());
        assertEquals("olena@example.com", passenger.getEmail());
    }
}
