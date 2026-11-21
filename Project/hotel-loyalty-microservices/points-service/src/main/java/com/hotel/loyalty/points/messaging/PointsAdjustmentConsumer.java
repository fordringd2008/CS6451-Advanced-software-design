package com.hotel.loyalty.points.messaging;

import com.hotel.loyalty.points.domain.PointsAccountDO;
import com.hotel.loyalty.points.domain.PointsTransactionDO;
import com.hotel.loyalty.points.mapper.PointsAccountMapper;
import com.hotel.loyalty.points.mapper.PointsTransactionMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * UC5 asynchronous part: credits points and records the transaction.
 * Same behaviour as the monolith, now against points_account.
 *
 * @since 2.0
 */
@Component
public class PointsAdjustmentConsumer {

    private static final Logger log = LoggerFactory.getLogger(PointsAdjustmentConsumer.class);

    private final PointsAccountMapper accountMapper;
    private final PointsTransactionMapper transactionMapper;

    public PointsAdjustmentConsumer(PointsAccountMapper accountMapper, PointsTransactionMapper transactionMapper) {
        this.accountMapper = accountMapper;
        this.transactionMapper = transactionMapper;
    }

    @Transactional
    @JmsListener(destination = PointsAdjustmentProducer.QUEUE)
    public void onMessage(PointsAdjustmentMessage message) {
        log.info("consuming points adjustment: {}", message);
        PointsAccountDO account = accountMapper.selectByUid(message.getUid());
        if (account == null) {
            throw new IllegalStateException("points account not found: " + message.getUid());
        }
        int newPoint = account.getCurrentPoint() + message.getPointsChange();
        if (newPoint < 0) {
            throw new IllegalStateException("points would go negative for user " + message.getUid());
        }
        LocalDateTime now = LocalDateTime.now();
        if (accountMapper.compareAndUpdatePoint(message.getUid(), account.getCurrentPoint(), newPoint, now) == 0) {
            // Concurrent modification: throw so the broker redelivers with a fresh balance.
            throw new IllegalStateException("optimistic lock conflict for user " + message.getUid());
        }
        PointsTransactionDO txn = new PointsTransactionDO();
        txn.setPtid("PT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        txn.setUid(message.getUid());
        txn.setRelatedOrderId(message.getRelatedOrderId());
        txn.setPointsChange(message.getPointsChange());
        txn.setType(message.getType());
        txn.setGmtCreate(now);
        txn.setGmtModified(now);
        transactionMapper.insert(txn);
        log.info("points adjusted: uid={}, change={}, newBalance={}",
                message.getUid(), message.getPointsChange(), newPoint);
    }
}
