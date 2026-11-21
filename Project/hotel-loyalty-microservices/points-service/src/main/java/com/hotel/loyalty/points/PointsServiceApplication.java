package com.hotel.loyalty.points;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Points service: owns points balances, points history and points rules.
 * Balance and history always change together in one local transaction
 * (the Consistency Constraint that defines this service).
 *
 * @since 2.0
 */
@SpringBootApplication
public class PointsServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(PointsServiceApplication.class, args);
    }
}
