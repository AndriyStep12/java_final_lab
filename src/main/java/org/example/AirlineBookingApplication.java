package org.example;

import org.example.config.RateLimitProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(RateLimitProperties.class)
public class AirlineBookingApplication {

    public static void main(String[] args) {
        SpringApplication.run(AirlineBookingApplication.class, args);
    }
}
