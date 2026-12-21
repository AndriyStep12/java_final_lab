package org.example.e2e;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.sql.DriverManager;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.example.constants.BookingConstants;
import org.example.dto.AvailableSeatsResponse;
import org.example.dto.BookingResponse;
import org.example.dto.CreateBookingRequest;
import org.example.dto.CreateFlightRequest;
import org.example.dto.CreatePassengerRequest;
import org.example.dto.FlightResponse;
import org.example.dto.PassengerResponse;
import org.example.entity.BookingStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.test.web.servlet.client.RestTestClient;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@DisplayName("Airline Booking E2E HTTP Tests")
class AirlineBookingE2ETestIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @LocalServerPort
    private int port;

    private RestTestClient restClient;

    @BeforeEach
    void setUp() throws Exception {
        this.restClient = RestTestClient.bindToServer()
                .baseUrl("http://localhost:" + this.port)
                .build();
        try (var connection = DriverManager.getConnection(
                postgres.getJdbcUrl(),
                postgres.getUsername(),
                postgres.getPassword());
             var statement = connection.createStatement()) {
            statement.execute("TRUNCATE TABLE bookings, flights, passengers CASCADE");
        }
    }

    @Test
    @DisplayName("Full positive lifecycle: create flight, passenger, booking, confirm, and check-in")
    void bookingLifecycle_validFlow_reachesCheckedInStatus() {
        var clientId = uniqueClientId();
        var departure = Instant.now().plus(12, ChronoUnit.HOURS).truncatedTo(ChronoUnit.SECONDS);

        var flightResult = this.restClient.post()
                .uri("/api/flights")
                .header(BookingConstants.CLIENT_ID_HEADER, clientId)
                .body(new CreateFlightRequest("PS801", "KBP", "WAW", departure, 3, new BigDecimal("210.00")))
                .exchange()
                .expectStatus().isCreated()
                .expectHeader().exists("Location")
                .expectBody(FlightResponse.class)
                .returnResult();
        var flight = flightResult.getResponseBody();
        assertNotNull(flight);
        assertEquals("/api/flights/" + flight.id(), flightResult.getResponseHeaders().getLocation().toString());

        var passenger = createPassenger(clientId, "Anna", "Koval", "DD100001", "anna.e2e@example.com");

        var seatsBefore = this.restClient.get()
                .uri("/api/flights/{id}/seats", flight.id())
                .header(BookingConstants.CLIENT_ID_HEADER, clientId)
                .exchange()
                .expectStatus().isOk()
                .expectBody(AvailableSeatsResponse.class)
                .returnResult()
                .getResponseBody();
        assertNotNull(seatsBefore);
        assertEquals(List.of("1", "2", "3"), seatsBefore.availableSeats());

        var createdBooking = createBooking(clientId, flight.id(), passenger.id(), "2");
        assertEquals(BookingStatus.CREATED, createdBooking.status());

        var confirmed = this.restClient.post()
                .uri("/api/bookings/{id}/confirm", createdBooking.id())
                .header(BookingConstants.CLIENT_ID_HEADER, clientId)
                .exchange()
                .expectStatus().isOk()
                .expectBody(BookingResponse.class)
                .returnResult()
                .getResponseBody();
        assertNotNull(confirmed);
        assertEquals(BookingStatus.CONFIRMED, confirmed.status());

        var checkedIn = this.restClient.post()
                .uri("/api/bookings/{id}/check-in", createdBooking.id())
                .header(BookingConstants.CLIENT_ID_HEADER, clientId)
                .exchange()
                .expectStatus().isOk()
                .expectBody(BookingResponse.class)
                .returnResult()
                .getResponseBody();
        assertNotNull(checkedIn);
        assertEquals(BookingStatus.CHECKED_IN, checkedIn.status());

        var fetched = this.restClient.get()
                .uri("/api/bookings/{id}", createdBooking.id())
                .header(BookingConstants.CLIENT_ID_HEADER, clientId)
                .exchange()
                .expectStatus().isOk()
                .expectBody(BookingResponse.class)
                .returnResult()
                .getResponseBody();
        assertNotNull(fetched);
        assertEquals(BookingStatus.CHECKED_IN, fetched.status());
    }

    @Test
    @DisplayName("Booking an already-taken seat or full flight returns 409 Conflict ProblemDetail")
    void createBooking_takenSeatAndFullFlight_returns409Conflict() {
        var clientId = uniqueClientId();
        var departure = Instant.now().plus(48, ChronoUnit.HOURS).truncatedTo(ChronoUnit.SECONDS);
        var flight = createFlight(clientId, "PS802", departure, 1, new BigDecimal("150.00"));
        var firstPassenger = createPassenger(clientId, "Ivan", "Petrenko", "DD100002", "ivan.e2e@example.com");
        var secondPassenger = createPassenger(clientId, "Olena", "Shevchenko", "DD100003", "olena.e2e@example.com");

        createBooking(clientId, flight.id(), firstPassenger.id(), "1");

        var conflict = this.restClient.post()
                .uri("/api/bookings")
                .header(BookingConstants.CLIENT_ID_HEADER, clientId)
                .body(new CreateBookingRequest(flight.id(), secondPassenger.id(), "1"))
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.CONFLICT)
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody(ProblemDetail.class)
                .returnResult()
                .getResponseBody();
        assertNotNull(conflict);
        assertEquals(409, conflict.getStatus());
    }

    @Test
    @DisplayName("Cancelling within 24h and checking in from CREATED return 409; cancelling > 24h succeeds")
    void stateTransitions_timeAndStatusRules_enforce409AndAllowValidCancel() {
        var clientId = uniqueClientId();
        var soonDeparture = Instant.now().plus(12, ChronoUnit.HOURS).truncatedTo(ChronoUnit.SECONDS);
        var laterDeparture = Instant.now().plus(48, ChronoUnit.HOURS).truncatedTo(ChronoUnit.SECONDS);
        var passenger = createPassenger(clientId, "Taras", "Bondar", "DD100004", "taras.e2e@example.com");

        var soonFlight = createFlight(clientId, "PS803", soonDeparture, 2, new BigDecimal("110.00"));
        var soonBooking = createBooking(clientId, soonFlight.id(), passenger.id(), "1");

        var invalidCheckIn = this.restClient.post()
                .uri("/api/bookings/{id}/check-in", soonBooking.id())
                .header(BookingConstants.CLIENT_ID_HEADER, clientId)
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.CONFLICT)
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody(ProblemDetail.class)
                .returnResult()
                .getResponseBody();
        assertNotNull(invalidCheckIn);
        assertEquals(409, invalidCheckIn.getStatus());

        var lateCancel = this.restClient.post()
                .uri("/api/bookings/{id}/cancel", soonBooking.id())
                .header(BookingConstants.CLIENT_ID_HEADER, clientId)
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.CONFLICT)
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                .expectBody(ProblemDetail.class)
                .returnResult()
                .getResponseBody();
        assertNotNull(lateCancel);
        assertEquals(409, lateCancel.getStatus());

        var laterFlight = createFlight(clientId, "PS804", laterDeparture, 2, new BigDecimal("160.00"));
        var laterBooking = createBooking(clientId, laterFlight.id(), passenger.id(), "1");

        var cancelled = this.restClient.post()
                .uri("/api/bookings/{id}/cancel", laterBooking.id())
                .header(BookingConstants.CLIENT_ID_HEADER, clientId)
                .exchange()
                .expectStatus().isOk()
                .expectBody(BookingResponse.class)
                .returnResult()
                .getResponseBody();
        assertNotNull(cancelled);
        assertEquals(BookingStatus.CANCELLED, cancelled.status());
    }

    @Test
    @DisplayName("Exceeding configured requests-per-minute returns 429 Too Many Requests ProblemDetail")
    void getFlights_exceedingConfiguredRateLimit_returns429ProblemDetail() {
        var clientId = "e2e-bot-" + UUID.randomUUID();
        for (int attempt = 0; attempt < 10; attempt++) {
            this.restClient.get()
                    .uri("/api/flights")
                    .header(BookingConstants.CLIENT_ID_HEADER, clientId)
                    .exchange()
                    .expectStatus().isOk();
        }

        var response = this.restClient.get()
                .uri("/api/flights")
                .header(BookingConstants.CLIENT_ID_HEADER, clientId)
                .exchange()
                .expectStatus().isEqualTo(HttpStatus.TOO_MANY_REQUESTS)
                .expectHeader().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON)
                .expectHeader().exists(BookingConstants.RETRY_AFTER_HEADER)
                .expectBody(ProblemDetail.class)
                .returnResult()
                .getResponseBody();
        assertNotNull(response);
        assertEquals(429, response.getStatus());
        assertEquals("Too Many Requests", response.getTitle());
        assertTrue(response.getDetail().contains("Rate limit exceeded"));
    }

    private FlightResponse createFlight(
            String clientId,
            String flightNumber,
            Instant departure,
            int capacity,
            BigDecimal price) {
        var response = this.restClient.post()
                .uri("/api/flights")
                .header(BookingConstants.CLIENT_ID_HEADER, clientId)
                .body(new CreateFlightRequest(flightNumber, "KBP", "WAW", departure, capacity, price))
                .exchange()
                .expectStatus().isCreated()
                .expectBody(FlightResponse.class)
                .returnResult()
                .getResponseBody();
        assertNotNull(response);
        return response;
    }

    private PassengerResponse createPassenger(
            String clientId,
            String firstName,
            String lastName,
            String passportNumber,
            String email) {
        var response = this.restClient.post()
                .uri("/api/passengers")
                .header(BookingConstants.CLIENT_ID_HEADER, clientId)
                .body(new CreatePassengerRequest(firstName, lastName, passportNumber, email))
                .exchange()
                .expectStatus().isCreated()
                .expectBody(PassengerResponse.class)
                .returnResult()
                .getResponseBody();
        assertNotNull(response);
        return response;
    }

    private BookingResponse createBooking(
            String clientId,
            String flightId,
            String passengerId,
            String seatNumber) {
        var response = this.restClient.post()
                .uri("/api/bookings")
                .header(BookingConstants.CLIENT_ID_HEADER, clientId)
                .body(new CreateBookingRequest(flightId, passengerId, seatNumber))
                .exchange()
                .expectStatus().isCreated()
                .expectBody(BookingResponse.class)
                .returnResult()
                .getResponseBody();
        assertNotNull(response);
        return response;
    }

    private String uniqueClientId() {
        return "e2e-client-" + UUID.randomUUID();
    }
}
