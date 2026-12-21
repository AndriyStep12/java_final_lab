package org.example.ratelimit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import jakarta.servlet.FilterChain;
import org.example.config.RateLimitProperties;
import org.example.constants.BookingConstants;
import org.example.service.impl.RateLimitServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import tools.jackson.databind.json.JsonMapper;

@DisplayName("RateLimitingFilter Unit Tests")
class RateLimitingFilterTest {

    private RateLimitServiceImpl rateLimitService;
    private RateLimitingFilter filter;
    private JsonMapper jsonMapper;

    @BeforeEach
    void setUp() {
        var properties = new RateLimitProperties(true, 2L);
        this.rateLimitService = new RateLimitServiceImpl(properties);
        this.jsonMapper = JsonMapper.builder().build();
        this.filter = new RateLimitingFilter(properties, this.rateLimitService, this.jsonMapper);
    }

    @Test
    @DisplayName("doFilter allows requests within limit and sets remaining header")
    void doFilter_withinLimit_allowsRequestWithRemainingHeader() throws Exception {
        // given
        var request = new MockHttpServletRequest("GET", "/api/flights");
        request.addHeader(BookingConstants.CLIENT_ID_HEADER, "client-a");
        var response = new MockHttpServletResponse();
        var chain = mock(FilterChain.class);

        // when
        this.filter.doFilter(request, response, chain);

        // then
        assertEquals(200, response.getStatus());
        assertEquals("1", response.getHeader(BookingConstants.RATE_LIMIT_REMAINING_HEADER));
        verify(chain).doFilter(request, response);
    }

    @Test
    @DisplayName("doFilter returns 429 ProblemDetail when client bucket is exhausted")
    void doFilter_limitExceeded_returns429ProblemDetail() throws Exception {
        // given
        consumeTokens("bot-client", 2);
        var blockedRequest = new MockHttpServletRequest("GET", "/api/flights");
        blockedRequest.addHeader(BookingConstants.CLIENT_ID_HEADER, "bot-client");
        var response = new MockHttpServletResponse();
        var chain = mock(FilterChain.class);

        // when
        this.filter.doFilter(blockedRequest, response, chain);

        // then
        assertEquals(429, response.getStatus());
        assertEquals(MediaType.APPLICATION_PROBLEM_JSON_VALUE, response.getContentType());
        assertNotNull(response.getHeader(BookingConstants.RETRY_AFTER_HEADER));
        var body = this.jsonMapper.readTree(response.getContentAsString());
        assertEquals(429, body.get("status").asInt());
        assertEquals("Too Many Requests", body.get("title").asString());
        assertTrue(body.get("detail").asString().contains("Rate limit exceeded"));
        verify(chain, never()).doFilter(blockedRequest, response);
    }

    @Test
    @DisplayName("doFilter isolates buckets per X-Client-Id header")
    void doFilter_differentClients_usesSeparateBuckets() throws Exception {
        // given
        consumeTokens("client-one", 2);
        var request = new MockHttpServletRequest("GET", "/api/flights");
        request.addHeader(BookingConstants.CLIENT_ID_HEADER, "client-two");
        var response = new MockHttpServletResponse();
        var chain = mock(FilterChain.class);

        // when
        this.filter.doFilter(request, response, chain);

        // then
        assertEquals(200, response.getStatus());
        assertEquals("1", response.getHeader(BookingConstants.RATE_LIMIT_REMAINING_HEADER));
        verify(chain).doFilter(request, response);
    }

    @Test
    @DisplayName("doFilter falls back to remote IP when X-Client-Id is absent")
    void doFilter_missingClientHeader_fallsBackToRemoteAddr() throws Exception {
        // given
        this.rateLimitService.tryConsume("10.0.0.5");
        this.rateLimitService.tryConsume("10.0.0.5");
        var request = new MockHttpServletRequest("GET", "/api/bookings");
        request.setRemoteAddr("10.0.0.5");
        var response = new MockHttpServletResponse();
        var chain = mock(FilterChain.class);

        // when
        this.filter.doFilter(request, response, chain);

        // then
        assertEquals(429, response.getStatus());
        verify(chain, never()).doFilter(request, response);
    }

    @Test
    @DisplayName("doFilter skips non-API paths")
    void doFilter_nonApiPath_bypassesRateLimiter() throws Exception {
        // given
        consumeTokens("client-a", 2);
        var request = new MockHttpServletRequest("GET", "/actuator/health");
        request.addHeader(BookingConstants.CLIENT_ID_HEADER, "client-a");
        var response = new MockHttpServletResponse();
        var chain = mock(FilterChain.class);

        // when
        this.filter.doFilter(request, response, chain);

        // then
        assertEquals(200, response.getStatus());
        verify(chain).doFilter(request, response);
    }

    private void consumeTokens(String clientId, int count) {
        for (int index = 0; index < count; index++) {
            this.rateLimitService.tryConsume(clientId);
        }
    }
}
