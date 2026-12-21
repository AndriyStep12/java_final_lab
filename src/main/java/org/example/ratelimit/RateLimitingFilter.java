package org.example.ratelimit;

import io.github.bucket4j.ConsumptionProbe;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URI;
import lombok.RequiredArgsConstructor;
import org.example.config.RateLimitProperties;
import org.example.constants.BookingConstants;
import org.example.service.RateLimitService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
public class RateLimitingFilter extends OncePerRequestFilter {

    private final RateLimitProperties rateLimitProperties;
    private final RateLimitService rateLimitService;
    private final JsonMapper jsonMapper;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !this.rateLimitProperties.enabled()
                || !request.getRequestURI().startsWith(BookingConstants.API_PATH_PREFIX);
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String clientId = resolveClientId(request);
        ConsumptionProbe probe = this.rateLimitService.tryConsume(clientId);
        if (probe.isConsumed()) {
            response.setHeader(
                    BookingConstants.RATE_LIMIT_REMAINING_HEADER,
                    String.valueOf(probe.getRemainingTokens()));
            filterChain.doFilter(request, response);
            return;
        }
        writeRateLimitExceededResponse(request, response, probe);
    }

    private String resolveClientId(HttpServletRequest request) {
        String headerValue = request.getHeader(BookingConstants.CLIENT_ID_HEADER);
        if (headerValue != null && !headerValue.isBlank()) {
            return headerValue.trim();
        }
        return request.getRemoteAddr();
    }

    private void writeRateLimitExceededResponse(
            HttpServletRequest request,
            HttpServletResponse response,
            ConsumptionProbe probe) throws IOException {
        long retryAfterSeconds = Math.max(
                1L,
                (probe.getNanosToWaitForRefill() + BookingConstants.NANOS_PER_SECOND - 1L)
                        / BookingConstants.NANOS_PER_SECOND);
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.TOO_MANY_REQUESTS,
                "Rate limit exceeded. Try again later.");
        problem.setType(URI.create(BookingConstants.PROBLEM_TYPE_RATE_LIMIT_EXCEEDED));
        problem.setTitle("Too Many Requests");
        problem.setInstance(URI.create(request.getRequestURI()));
        problem.setProperty("retryAfterSeconds", retryAfterSeconds);

        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setHeader(BookingConstants.RETRY_AFTER_HEADER, String.valueOf(retryAfterSeconds));
        response.setHeader(
                BookingConstants.RATE_LIMIT_RETRY_AFTER_HEADER,
                String.valueOf(retryAfterSeconds));
        this.jsonMapper.writeValue(response.getOutputStream(), problem);
    }
}
