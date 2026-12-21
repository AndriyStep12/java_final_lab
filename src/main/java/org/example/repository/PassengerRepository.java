package org.example.repository;

import java.util.List;
import java.util.Optional;
import org.example.entity.Passenger;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PassengerRepository extends JpaRepository<Passenger, String> {

    boolean existsByPassportNumber(String passportNumber);

    boolean existsByEmailIgnoreCase(String email);

    Optional<Passenger> findByPassportNumber(String passportNumber);

    Optional<Passenger> findByEmailIgnoreCase(String email);

    List<Passenger> findAllByOrderByLastNameAsc();
}
