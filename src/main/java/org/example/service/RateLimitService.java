package org.example.service;

import io.github.bucket4j.ConsumptionProbe;

public interface RateLimitService {

    ConsumptionProbe tryConsume(String clientId);

    void resetBuckets();
}
