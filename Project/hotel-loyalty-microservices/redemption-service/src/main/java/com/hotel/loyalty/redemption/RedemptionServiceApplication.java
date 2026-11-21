package com.hotel.loyalty.redemption;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Redemption service: orders, payment strategies, the order state machine,
 * and the saga that coordinates Catalog and Points for a redemption.
 * Also composes the guest views (API composition) from the other services.
 *
 * @since 2.0
 */
@SpringBootApplication
public class RedemptionServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(RedemptionServiceApplication.class, args);
    }
}
