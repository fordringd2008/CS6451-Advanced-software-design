package com.hotel.loyalty.catalog.mapper;

import com.hotel.loyalty.catalog.domain.StockReservationDO;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.TestPropertySource;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Slice tests for {@link StockReservationMapper}: the per-order reservation row is what makes the saga's
 * reserve/release steps idempotent.
 */
@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:catalog-reservation-test;DB_CLOSE_DELAY=-1")
class StockReservationMapperTest {

    @Autowired
    private StockReservationMapper reservationMapper;

    private final LocalDateTime now = LocalDateTime.of(2026, 10, 25, 0, 0, 0);

    private void reserve(String oid) {
        StockReservationDO r = new StockReservationDO();
        r.setOid(oid);
        r.setPid("P-001");
        r.setQuantity(1);
        r.setStatus(StockReservationDO.RESERVED);
        r.setGmtCreate(now);
        r.setGmtModified(now);
        reservationMapper.insert(r);
    }

    @Test
    void testInsertAndSelectByOid_shouldRoundTrip() {
        reserve("test_o_1");

        StockReservationDO found = reservationMapper.selectByOid("test_o_1");

        assertThat(found).isNotNull();
        assertThat(found.getPid()).isEqualTo("P-001");
        assertThat(found.getStatus()).isEqualTo(StockReservationDO.RESERVED);
    }

    @Test
    void testMarkReleased_shouldSucceedOnlyOnce() {
        reserve("test_o_2");

        assertThat(reservationMapper.markReleased("test_o_2", now)).isEqualTo(1);
        assertThat(reservationMapper.markReleased("test_o_2", now)).isZero();
        assertThat(reservationMapper.selectByOid("test_o_2").getStatus()).isEqualTo("RELEASED");
    }
}
