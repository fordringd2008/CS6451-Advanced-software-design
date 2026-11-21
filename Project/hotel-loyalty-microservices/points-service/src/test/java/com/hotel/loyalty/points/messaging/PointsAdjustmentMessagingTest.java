package com.hotel.loyalty.points.messaging;

import com.hotel.loyalty.points.client.IdentityClient;
import com.hotel.loyalty.points.client.IdentityUserDTO;
import com.hotel.loyalty.points.domain.PointsTransactionDO;
import com.hotel.loyalty.points.dto.PointsAdjustmentDTO;
import com.hotel.loyalty.points.mapper.PointsAccountMapper;
import com.hotel.loyalty.points.mapper.PointsTransactionMapper;
import com.hotel.loyalty.points.service.PointsAdjustmentService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.Mockito.when;

/**
 * End-to-end UC5 over the real embedded Artemis queue (ported from the monolith's
 * PointsAdjustmentMessagingTest). identity-service is replaced by a mock; everything else is real.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:points-messaging-test;DB_CLOSE_DELAY=-1",
        "spring.artemis.embedded.persistent=false"
})
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class PointsAdjustmentMessagingTest {

    private static final int GUEST_SEED_POINTS = 5000;

    @Autowired
    private PointsAdjustmentProducer producer;
    @Autowired
    private PointsAdjustmentService pointsAdjustmentService;
    @Autowired
    private PointsAccountMapper accountMapper;
    @Autowired
    private PointsTransactionMapper transactionMapper;

    @MockitoBean
    private IdentityClient identityClient;

    @Test
    @DisplayName("producer.send → consumer credits points and all message fields are preserved")
    void testSend_whenValidMessage_shouldCreditPointsAndPreserveFields() {
        producer.send("guest", 200, "EARN", "O-TEST01");

        await().atMost(Duration.ofSeconds(5)).untilAsserted(() ->
                assertThat(accountMapper.selectByUid("guest").getCurrentPoint()).isEqualTo(GUEST_SEED_POINTS + 200));
        PointsTransactionDO txn = transactionMapper.selectByUid("guest").get(0);
        assertThat(txn.getPointsChange()).isEqualTo(200);
        assertThat(txn.getType()).isEqualTo("EARN");
        assertThat(txn.getRelatedOrderId()).isEqualTo("O-TEST01");
    }

    @Test
    @DisplayName("PointsAdjustmentService.adjustPoints → status check at identity → enqueue → consumer credits")
    void testAdjustPoints_whenValidDto_shouldEnqueueAndCreditAsynchronously() {
        IdentityUserDTO guest = new IdentityUserDTO();
        guest.setUid("guest");
        guest.setStatus(0);
        when(identityClient.getUser("guest")).thenReturn(guest);
        PointsAdjustmentDTO dto = new PointsAdjustmentDTO();
        dto.setUid("guest");
        dto.setPoints(300);
        dto.setReason("loyalty bonus");

        String result = pointsAdjustmentService.adjustPoints(dto);

        assertThat(result).isEqualTo("Accepted, entered processing queue");
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() ->
                assertThat(accountMapper.selectByUid("guest").getCurrentPoint()).isEqualTo(GUEST_SEED_POINTS + 300));
    }
}
