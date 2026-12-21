package org.example.resource;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.example.constants.BookingConstants;
import org.example.service.RateLimitService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@TestPropertySource(properties = "app.rate-limit.requests-per-minute=5")
@DisplayName("REST API Contract & Rate Limit Integration Tests")
class ResourceApiIT {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:17-alpine");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private RateLimitService rateLimitService;

    @BeforeEach
    void setUp() {
        this.jdbcTemplate.execute("TRUNCATE TABLE bookings, flights, passengers CASCADE");
        this.rateLimitService.resetBuckets();
    }

    @Test
    @DisplayName("POST /api/flights returns 201 Created with Location header")
    void createFlight_validRequest_returns201AndLocation() throws Exception {
        var departure = Instant.now().plus(48, ChronoUnit.HOURS).truncatedTo(ChronoUnit.SECONDS);
        var payload = """
                {
                  "flightNumber": "PS701",
                  "origin": "KBP",
                  "destination": "WAW",
                  "departureTime": "%s",
                  "capacity": 5,
                  "price": 199.50
                }
                """.formatted(departure);

        this.mockMvc.perform(post("/api/flights")
                        .header(BookingConstants.CLIENT_ID_HEADER, uniqueClientId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.flightNumber").value("PS701"))
                .andExpect(jsonPath("$.capacity").value(5));
    }

    @Test
    @DisplayName("POST /api/passengers returns 400 ProblemDetail with invalidFields")
    void createPassenger_invalidPayload_returns400ProblemDetail() throws Exception {
        var payload = """
                {
                  "firstName": "",
                  "lastName": "Koval",
                  "passportNumber": "CC100001",
                  "email": "invalid-email"
                }
                """;

        this.mockMvc.perform(post("/api/passengers")
                        .header(BookingConstants.CLIENT_ID_HEADER, uniqueClientId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.invalidFields.firstName").exists())
                .andExpect(jsonPath("$.invalidFields.email").exists());
    }

    @Test
    @DisplayName("Malformed JSON returns 400 ProblemDetail")
    void createFlight_malformedJson_returns400ProblemDetail() throws Exception {
        this.mockMvc.perform(post("/api/flights")
                        .header(BookingConstants.CLIENT_ID_HEADER, uniqueClientId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{broken-json"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.title").value("Malformed JSON Request"));
    }

    @Test
    @DisplayName("GET /api/bookings/{id} returns 404 ProblemDetail for missing booking")
    void getBooking_missingId_returns404ProblemDetail() throws Exception {
        this.mockMvc.perform(get("/api/bookings/non-existent-id")
                        .header(BookingConstants.CLIENT_ID_HEADER, uniqueClientId()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @DisplayName("Rate limiter allows N requests and rejects request N+1 with 429 ProblemDetail")
    void getFlights_exceedsRateLimit_returns429ProblemDetail() throws Exception {
        var clientId = "integration-rate-limit-" + UUID.randomUUID();
        for (int attempt = 0; attempt < 5; attempt++) {
            this.mockMvc.perform(get("/api/flights")
                            .header(BookingConstants.CLIENT_ID_HEADER, clientId))
                    .andExpect(status().isOk());
        }

        this.mockMvc.perform(get("/api/flights")
                        .header(BookingConstants.CLIENT_ID_HEADER, clientId))
                .andExpect(status().isTooManyRequests())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(header().exists(BookingConstants.RETRY_AFTER_HEADER))
                .andExpect(jsonPath("$.status").value(429))
                .andExpect(jsonPath("$.title").value("Too Many Requests"));
    }

    private String uniqueClientId() {
        return "it-client-" + UUID.randomUUID();
    }
}
