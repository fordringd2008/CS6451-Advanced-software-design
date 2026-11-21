package com.hotel.loyalty.redemption;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Smoke test: the service starts with an in-memory database.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:redemption-test;DB_CLOSE_DELAY=-1")
class RedemptionServiceApplicationTests {

    @Test
    void contextLoads() {
    }
}
