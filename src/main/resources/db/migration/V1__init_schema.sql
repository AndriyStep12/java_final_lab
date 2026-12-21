CREATE TABLE IF NOT EXISTS flights (
    id VARCHAR(36) PRIMARY KEY,
    flight_number VARCHAR(20) NOT NULL UNIQUE,
    origin VARCHAR(100) NOT NULL,
    destination VARCHAR(100) NOT NULL,
    departure_time TIMESTAMPTZ NOT NULL,
    capacity INTEGER NOT NULL CHECK (capacity > 0),
    price NUMERIC(12, 2) NOT NULL CHECK (price >= 0),
    CONSTRAINT chk_flights_origin_destination CHECK (LOWER(origin) <> LOWER(destination))
);

CREATE TABLE IF NOT EXISTS passengers (
    id VARCHAR(36) PRIMARY KEY,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    passport_number VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(255) NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS bookings (
    id VARCHAR(36) PRIMARY KEY,
    flight_id VARCHAR(36) NOT NULL REFERENCES flights (id),
    passenger_id VARCHAR(36) NOT NULL REFERENCES passengers (id),
    seat_number VARCHAR(10) NOT NULL,
    status VARCHAR(20) NOT NULL,
    price NUMERIC(12, 2) NOT NULL CHECK (price >= 0),
    created_at TIMESTAMPTZ NOT NULL,
    confirmed_at TIMESTAMPTZ,
    checked_in_at TIMESTAMPTZ,
    cancelled_at TIMESTAMPTZ,
    version INTEGER NOT NULL DEFAULT 0,
    CONSTRAINT chk_bookings_status CHECK (status IN ('CREATED', 'CONFIRMED', 'CHECKED_IN', 'CANCELLED'))
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_bookings_active_flight_seat
    ON bookings (flight_id, seat_number)
    WHERE status <> 'CANCELLED';

CREATE UNIQUE INDEX IF NOT EXISTS uq_bookings_active_flight_passenger
    ON bookings (flight_id, passenger_id)
    WHERE status <> 'CANCELLED';

CREATE INDEX IF NOT EXISTS idx_bookings_flight_id
    ON bookings (flight_id);

CREATE INDEX IF NOT EXISTS idx_bookings_passenger_id
    ON bookings (passenger_id);

CREATE INDEX IF NOT EXISTS idx_bookings_status
    ON bookings (status);
