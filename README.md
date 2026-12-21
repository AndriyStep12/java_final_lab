# Airline Ticket Booking & Rate Limiting API (D2 + I5)

REST API built with **Java 25 LTS**, **Spring Boot 4.0.11**, **PostgreSQL 17**, **Flyway**, **Lombok**, and **Bucket4j** (`8.23.0`).

## Architectural Decisions & Justifications

1. **Rich Domain Model (`Flight`, `Passenger`, `Booking`)**  
   Business invariants (non-blank fields, `origin != destination`, positive capacity, non-negative `BigDecimal` price rounded `HALF_UP`, seat range validation) and the `Booking` state machine (`confirm`, `checkIn`, `cancel`) live directly inside entities. `Booking` exposes no public `setStatus(...)` setter, preventing invalid transitions from bypassing domain rules. Services orchestrate persistence, cross-entity checks (capacity, duplicate seat/passenger), injected `Clock` timestamps, and `@Transactional` boundaries.

2. **`409 Conflict` for Business Rule & State Conflicts**  
   Domain invariant violations, forbidden state transitions (e.g., check-in from `CREATED`), time-window violations (cancel `< 24h`, check-in `> 24h`), DB uniqueness violations (including PostgreSQL partial unique indexes that free seats on `CANCELLED`), and `@Version` optimistic-locking conflicts return RFC 9457 `ProblemDetail` (`application/problem+json`) with HTTP `409 Conflict`. This distinguishes valid-syntax state conflicts from `400 Bad Request` input validation errors.

3. **Token Bucket Rate Limiting with Bucket4j (`I5`)**  
   A custom `OncePerRequestFilter` (`RateLimitingFilter`) protects `/api/**` endpoints against scraping and seat-hoarding floods using an in-memory per-client `ConcurrentHashMap<String, Bucket>`.
   - **Client ID:** `X-Client-Id` HTTP header, falling back to `request.getRemoteAddr()`.
   - **Limit:** `app.rate-limit.requests-per-minute` (default `10`, greedy refill per minute).
   - **Allowed response:** sets `X-Rate-Limit-Remaining`.
   - **Exceeded response:** HTTP `429 Too Many Requests` as RFC 9457 `ProblemDetail` with `Retry-After` and `X-Rate-Limit-Retry-After-Seconds` headers.

## Local Setup & Commands

### Prerequisites
- JDK 25 LTS
- Maven 3.9+
- Docker Desktop (running)

### 1. Start PostgreSQL 17
```bash
docker compose up -d
```

### 2. Run the application
```bash
mvn spring-boot:run
```
API runs at `http://localhost:8080`. Flyway automatically executes `src/main/resources/db/migration/V1__init_schema.sql`. Use [requests.http](requests.http) in IntelliJ IDEA to exercise all endpoints.

### 3. Run unit tests (no Docker required)
```bash
mvn test
```

### 4. Run full verification (unit + PostgreSQL 17 Testcontainers integration + E2E)
```bash
mvn verify
```

### 5. Stop PostgreSQL
```bash
docker compose down
```
