package com.hotel.loyalty.identity;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Smoke test: the service starts with an in-memory database.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:identity-test;DB_CLOSE_DELAY=-1")
class IdentityServiceApplicationTests {

    @Test
    void contextLoads() {
    }
}
