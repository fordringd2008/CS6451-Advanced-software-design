package com.hotel.loyalty.points.mapper;

import com.hotel.loyalty.points.domain.PointsAccountDO;
import com.hotel.loyalty.points.domain.PointsRuleDO;
import com.hotel.loyalty.points.domain.PointsTransactionDO;
import org.junit.jupiter.api.Test;
import org.mybatis.spring.boot.test.autoconfigure.MybatisTest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.test.context.TestPropertySource;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Slice tests for the points-service mappers on an in-memory H2. The compare-and-set balance update is the
 * monolith's UserMapper.compareAndUpdatePoint, now on the points_account table.
 */
@MybatisTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:points-mapper-test;DB_CLOSE_DELAY=-1",
        "spring.artemis.embedded.enabled=false"
})
class PointsMapperTest {

    @Autowired
    private PointsAccountMapper accountMapper;
    @Autowired
    private PointsTransactionMapper transactionMapper;
    @Autowired
    private PointsRuleMapper ruleMapper;

    private final LocalDateTime now = LocalDateTime.of(2026, 10, 25, 0, 0, 0);

    @Test
    void testSelectByUid_whenSeedGuest_shouldReturnLevelAndBalance() {
        PointsAccountDO account = accountMapper.selectByUid("guest");

        assertThat(account.getLevel()).isEqualTo(2);
        assertThat(account.getCurrentPoint()).isEqualTo(5000);
    }

    @Test
    void testCompareAndUpdatePoint_whenExpectedOldPointMatches_shouldReturnOneAndUpdate() {
        int rows = accountMapper.compareAndUpdatePoint("guest", 5000, 4500, now);

        assertThat(rows).isEqualTo(1);
        assertThat(accountMapper.selectByUid("guest").getCurrentPoint()).isEqualTo(4500);
    }

    @Test
    void testCompareAndUpdatePoint_whenExpectedOldPointMismatch_shouldReturnZeroAndNotUpdate() {
        int rows = accountMapper.compareAndUpdatePoint("guest", 1234, 0, now);

        assertThat(rows).isZero();
        assertThat(accountMapper.selectByUid("guest").getCurrentPoint()).isEqualTo(5000);
    }

    @Test
    void testTransactions_shouldBeQueryableByUserAndByOrder() {
        PointsTransactionDO txn = new PointsTransactionDO();
        txn.setPtid("PT-TEST0001");
        txn.setUid("guest");
        txn.setRelatedOrderId("O-TEST0001");
        txn.setPointsChange(-500);
        txn.setType("REDEEM");
        txn.setGmtCreate(now);
        txn.setGmtModified(now);
        transactionMapper.insert(txn);

        assertThat(transactionMapper.selectByUid("guest")).extracting(PointsTransactionDO::getPtid).contains("PT-TEST0001");
        List<PointsTransactionDO> byOrder = transactionMapper.selectByRelatedOrderId("O-TEST0001");
        assertThat(byOrder).hasSize(1);
        assertThat(byOrder.get(0).getPointsChange()).isEqualTo(-500);
    }

    @Test
    void testRuleInsertAndUpdate_shouldRoundTrip() {
        PointsRuleDO rule = new PointsRuleDO();
        rule.setPrid("PR-TEST0001");
        rule.setName("Test rule");
        rule.setType(2);
        rule.setThreshold(100);
        rule.setPointsRatio(150);
        rule.setStartTime(now);
        rule.setEndTime(now.plusDays(30));
        rule.setGmtCreate(now);
        rule.setGmtModified(now);
        ruleMapper.insert(rule);

        rule.setPointsRatio(175);
        ruleMapper.updateByPrid(rule);

        PointsRuleDO found = ruleMapper.selectByPrid("PR-TEST0001");
        assertThat(found.getPointsRatio()).isEqualTo(175);
        assertThat(ruleMapper.selectByTypeAndThreshold(2, 100).getPrid()).isEqualTo("PR-TEST0001");
    }
}
