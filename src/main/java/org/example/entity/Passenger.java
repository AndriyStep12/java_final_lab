package org.example.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;
import org.example.constants.BookingConstants;
import org.example.exception.DomainInvariantViolationException;

@Entity
@Table(name = "passengers")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@ToString
public class Passenger {

    @Id
    @EqualsAndHashCode.Include
    @Column(length = 36)
    private String id;

    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 100)
    private String lastName;

    @Column(name = "passport_number", nullable = false, unique = true, length = 50)
    private String passportNumber;

    @Column(nullable = false, unique = true, length = 255)
    private String email;

    public Passenger(String firstName, String lastName, String passportNumber, String email) {
        this.id = UUID.randomUUID().toString();
        assignValidatedFields(firstName, lastName, passportNumber, email);
    }

    public void updateDetails(String firstName, String lastName, String passportNumber, String email) {
        assignValidatedFields(firstName, lastName, passportNumber, email);
    }

    public String getFullName() {
        return this.firstName + " " + this.lastName;
    }

    private void assignValidatedFields(
            String firstName,
            String lastName,
            String passportNumber,
            String email) {
        String normalizedFirstName = requireNonBlank(firstName, "First name must not be blank");
        String normalizedLastName = requireNonBlank(lastName, "Last name must not be blank");
        String normalizedPassportNumber = requireNonBlank(passportNumber, "Passport number must not be blank");
        String normalizedEmail = requireNonBlank(email, "Email must not be blank");
        if (!BookingConstants.EMAIL_PATTERN.matcher(normalizedEmail).matches()) {
            throw new DomainInvariantViolationException("Email must have a valid format");
        }
        this.firstName = normalizedFirstName;
        this.lastName = normalizedLastName;
        this.passportNumber = normalizedPassportNumber;
        this.email = normalizedEmail;
    }

    private String requireNonBlank(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new DomainInvariantViolationException(message);
        }
        return value.trim();
    }
}
