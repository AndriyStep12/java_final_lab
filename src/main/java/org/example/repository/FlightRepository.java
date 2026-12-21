package org.example.repository;

import java.util.List;
import java.util.Optional;
import org.example.entity.Flight;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface FlightRepository extends JpaRepository<Flight, String> {

    boolean existsByFlightNumber(String flightNumber);

    Optional<Flight> findByFlightNumber(String flightNumber);

    List<Flight> findAllByOrderByDepartureTimeAsc();

    List<Flight> findByOriginIgnoreCaseOrderByDepartureTimeAsc(String origin);

    List<Flight> findByDestinationIgnoreCaseOrderByDepartureTimeAsc(String destination);

    @Query("SELECT f FROM Flight f WHERE LOWER(f.origin) = LOWER(:origin) "
            + "AND LOWER(f.destination) = LOWER(:destination) ORDER BY f.departureTime ASC")
    List<Flight> findByRoute(@Param("origin") String origin, @Param("destination") String destination);
}
