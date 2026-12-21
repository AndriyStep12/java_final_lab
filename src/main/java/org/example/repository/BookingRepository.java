package org.example.repository;

import java.util.List;
import java.util.Optional;
import org.example.entity.Booking;
import org.example.entity.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface BookingRepository extends JpaRepository<Booking, String> {

    @Query("SELECT COUNT(b) FROM Booking b WHERE b.flight.id = :flightId "
            + "AND b.status <> org.example.entity.BookingStatus.CANCELLED")
    long countActiveByFlightId(@Param("flightId") String flightId);

    @Query("SELECT b.seatNumber FROM Booking b WHERE b.flight.id = :flightId "
            + "AND b.status <> org.example.entity.BookingStatus.CANCELLED")
    List<String> findActiveSeatNumbersByFlightId(@Param("flightId") String flightId);

    @Query("SELECT CASE WHEN COUNT(b) > 0 THEN true ELSE false END FROM Booking b "
            + "WHERE b.flight.id = :flightId AND b.seatNumber = :seatNumber "
            + "AND b.status <> org.example.entity.BookingStatus.CANCELLED")
    boolean existsActiveSeat(@Param("flightId") String flightId, @Param("seatNumber") String seatNumber);

    @Query("SELECT CASE WHEN COUNT(b) > 0 THEN true ELSE false END FROM Booking b "
            + "WHERE b.flight.id = :flightId AND b.passenger.id = :passengerId "
            + "AND b.status <> org.example.entity.BookingStatus.CANCELLED")
    boolean existsActivePassengerOnFlight(
            @Param("flightId") String flightId,
            @Param("passengerId") String passengerId);

    @Query("SELECT CASE WHEN COUNT(b) > 0 THEN true ELSE false END FROM Booking b "
            + "WHERE b.passenger.id = :passengerId "
            + "AND b.status <> org.example.entity.BookingStatus.CANCELLED")
    boolean existsActiveByPassengerId(@Param("passengerId") String passengerId);

    @Query("SELECT b FROM Booking b JOIN FETCH b.flight JOIN FETCH b.passenger WHERE b.id = :id")
    Optional<Booking> findDetailedById(@Param("id") String id);

    @Query("SELECT b FROM Booking b JOIN FETCH b.flight JOIN FETCH b.passenger ORDER BY b.createdAt DESC")
    List<Booking> findAllDetailed();

    @Query("SELECT b FROM Booking b JOIN FETCH b.flight JOIN FETCH b.passenger "
            + "WHERE b.flight.id = :flightId ORDER BY b.createdAt DESC")
    List<Booking> findDetailedByFlightId(@Param("flightId") String flightId);

    @Query("SELECT b FROM Booking b JOIN FETCH b.flight JOIN FETCH b.passenger "
            + "WHERE b.status = :status ORDER BY b.createdAt DESC")
    List<Booking> findDetailedByStatus(@Param("status") BookingStatus status);

    @Query("SELECT b FROM Booking b JOIN FETCH b.flight JOIN FETCH b.passenger "
            + "WHERE b.flight.id = :flightId AND b.status = :status ORDER BY b.createdAt DESC")
    List<Booking> findDetailedByFlightStatus(
            @Param("flightId") String flightId,
            @Param("status") BookingStatus status);
}
