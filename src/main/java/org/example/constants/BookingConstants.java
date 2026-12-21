package org.example.constants;

import java.util.regex.Pattern;

public final class BookingConstants {

    public static final long CHECK_IN_AND_CANCEL_WINDOW_HOURS = 24L;
    public static final int PRICE_SCALE = 2;
    public static final long NANOS_PER_SECOND = 1_000_000_000L;

    public static final String API_PATH_PREFIX = "/api/";
    public static final String FLIGHTS_PATH = "/api/flights";
    public static final String PASSENGERS_PATH = "/api/passengers";
    public static final String BOOKINGS_PATH = "/api/bookings";

    public static final String CLIENT_ID_HEADER = "X-Client-Id";
    public static final String RATE_LIMIT_REMAINING_HEADER = "X-Rate-Limit-Remaining";
    public static final String RATE_LIMIT_RETRY_AFTER_HEADER = "X-Rate-Limit-Retry-After-Seconds";
    public static final String RETRY_AFTER_HEADER = "Retry-After";

    public static final String PROBLEM_TYPE_VALIDATION_ERROR = "urn:problem-type:validation-error";
    public static final String PROBLEM_TYPE_MALFORMED_REQUEST = "urn:problem-type:malformed-request";
    public static final String PROBLEM_TYPE_INVALID_PARAMETER = "urn:problem-type:invalid-parameter";
    public static final String PROBLEM_TYPE_RESOURCE_NOT_FOUND = "urn:problem-type:resource-not-found";
    public static final String PROBLEM_TYPE_BUSINESS_RULE_VIOLATION = "urn:problem-type:business-rule-violation";
    public static final String PROBLEM_TYPE_DATA_INTEGRITY_CONFLICT = "urn:problem-type:data-integrity-conflict";
    public static final String PROBLEM_TYPE_OPTIMISTIC_LOCK_CONFLICT = "urn:problem-type:optimistic-lock-conflict";
    public static final String PROBLEM_TYPE_RATE_LIMIT_EXCEEDED = "urn:problem-type:rate-limit-exceeded";
    public static final String PROBLEM_TYPE_INTERNAL_ERROR = "urn:problem-type:internal-error";

    public static final Pattern SEAT_NUMBER_PATTERN = Pattern.compile("^[1-9]\\d{0,8}$");
    public static final Pattern EMAIL_PATTERN = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");

    private BookingConstants() {
    }
}
