package org.example.service.impl;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import org.example.config.RateLimitProperties;
import org.example.service.RateLimitService;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RateLimitServiceImpl implements RateLimitService {

    private final RateLimitProperties rateLimitProperties;
    private final ConcurrentHashMap<String, Bucket> buckets = new ConcurrentHashMap<>();

    @Override
    public ConsumptionProbe tryConsume(String clientId) {
        Bucket bucket = this.buckets.computeIfAbsent(clientId, this::createBucket);
        return bucket.tryConsumeAndReturnRemaining(1);
    }

    @Override
    public void resetBuckets() {
        this.buckets.clear();
    }

    private Bucket createBucket(String clientId) {
        long limit = Math.max(1L, this.rateLimitProperties.requestsPerMinute());
        Bandwidth bandwidth = Bandwidth.builder()
                .capacity(limit)
                .refillGreedy(limit, Duration.ofMinutes(1))
                .build();
        return Bucket.builder()
                .addLimit(bandwidth)
                .build();
    }
}
