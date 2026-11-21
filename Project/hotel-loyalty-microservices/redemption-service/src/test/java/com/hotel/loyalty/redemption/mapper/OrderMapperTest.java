package com.hotel.loyalty.redemption.mapper;

import com.hotel.loyalty.redemption.domain.OrderDO;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.TestPropertySource;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/** Slice tests for {@link OrderMapper} on an in-memory H2 (ported from the monolith's OrderMapperTest). */
@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:redemption-mapper-test;DB_CLOSE_DELAY=-1")
class OrderMapperTest {

    @Autowired
    private OrderMapper orderMapper;

    private final LocalDateTime now = LocalDateTime.of(2026, 10, 25, 0, 0, 0);

    private void insertOrder(String oid, String pid, int status) {
        OrderDO order = new OrderDO();
        order.setOid(oid);
        order.setUid("test_u");
        order.setPid(pid);
        order.setProductName("snapshot of " + pid);
        order.setPmid("PM-2");
        order.setPointsUsed(1000);
        order.setCashUsed(new BigDecimal("200.00"));
        order.setStatus(status);
        order.setGmtCreate(now);
        order.setGmtModified(now);
        orderMapper.insert(order);
    }

    @Test
    void testInsertAndSelectByOid_shouldRoundTripIncludingProductNameSnapshot() {
        insertOrder("test_o_1", "P-004", 1);

        OrderDO found = orderMapper.selectByOid("test_o_1");

        assertThat(found.getProductName()).isEqualTo("snapshot of P-004");
        assertThat(found.getCashUsed()).isEqualByComparingTo("200");
        assertThat(found.getStatus()).isEqualTo(1);
        assertThat(orderMapper.selectByUid("test_u")).extracting(OrderDO::getOid).contains("test_o_1");
    }

    @Test
    void testCompareAndUpdateStatus_whenCurrentStatusMatches_shouldReturnOneAndUpdate() {
        insertOrder("test_o_2", "P-004", 1);

        assertThat(orderMapper.compareAndUpdateStatus("test_o_2", 1, 2, now)).isEqualTo(1);
        assertThat(orderMapper.selectByOid("test_o_2").getStatus()).isEqualTo(2);
    }

    @Test
    void testCompareAndUpdateStatus_whenCurrentStatusMismatch_shouldReturnZeroAndNotUpdate() {
        insertOrder("test_o_3", "P-004", 2);

        assertThat(orderMapper.compareAndUpdateStatus("test_o_3", 1, 5, now)).isZero();
        assertThat(orderMapper.selectByOid("test_o_3").getStatus()).isEqualTo(2);
    }

    @Test
    void testCountActiveByPid_whenActiveOrdersExist_shouldReturnPositive() {
        insertOrder("test_o_4", "test_p_active", 1);
        insertOrder("test_o_5", "test_p_active", 2);

        assertThat(orderMapper.countActiveByPid("test_p_active")).isEqualTo(2);
    }

    @Test
    void testCountActiveByPid_whenOnlyFinalisedOrders_shouldReturnZero() {
        insertOrder("test_o_6", "test_p_done", 3);
        insertOrder("test_o_7", "test_p_done", 5);

        assertThat(orderMapper.countActiveByPid("test_p_done")).isZero();
    }
}
