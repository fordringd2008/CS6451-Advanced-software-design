package com.hotel.loyalty.points;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Smoke test: the service starts with an in-memory database and a non-persistent broker.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:points-test;DB_CLOSE_DELAY=-1",
        "spring.artemis.embedded.persistent=false"
})
class PointsServiceApplicationTests {

    @Test
    void contextLoads() {
    }
}
