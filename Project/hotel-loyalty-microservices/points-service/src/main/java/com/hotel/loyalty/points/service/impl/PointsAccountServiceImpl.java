package com.hotel.loyalty.points.service.impl;

import com.hotel.loyalty.points.domain.PointsAccountDO;
import com.hotel.loyalty.points.domain.PointsTransactionDO;
import com.hotel.loyalty.points.enums.UserLevelEnum;
import com.hotel.loyalty.points.mapper.PointsAccountMapper;
import com.hotel.loyalty.points.mapper.PointsTransactionMapper;
import com.hotel.loyalty.points.service.PointsAccountService;
import com.hotel.loyalty.points.vo.PointsAccountVO;
import com.hotel.loyalty.points.vo.PointsHistoryVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Points account implementation.
 *
 * @since 2.0
 */
@Service
public class PointsAccountServiceImpl implements PointsAccountService {

    private static final Logger log = LoggerFactory.getLogger(PointsAccountServiceImpl.class);

    public static final String TYPE_REDEEM = "REDEEM";
    public static final String TYPE_REFUND = "REFUND";
    /** Optimistic-lock retries before giving up with 409. */
    private static final int MAX_ATTEMPTS = 3;

    private final PointsAccountMapper accountMapper;
    private final PointsTransactionMapper transactionMapper;

    public PointsAccountServiceImpl(PointsAccountMapper accountMapper, PointsTransactionMapper transactionMapper) {
        this.accountMapper = accountMapper;
        this.transactionMapper = transactionMapper;
    }

    @Override
    public PointsAccountVO getAccount(String uid) {
        PointsAccountDO account = findAccount(uid);
        PointsAccountVO vo = new PointsAccountVO();
        vo.setUid(account.getUid());
        vo.setLevel(account.getLevel());
        UserLevelEnum level = UserLevelEnum.fromCode(account.getLevel());
        vo.setLevelLabel(level != null ? "L" + level.getCode() : "Unknown");
        vo.setCurrentPoint(account.getCurrentPoint());
        return vo;
    }

    @Override
    public List<PointsHistoryVO> getHistory(String uid) {
        return transactionMapper.selectByUid(uid).stream().map(this::toHistoryVO).toList();
    }

    @Transactional
    @Override
    public void deductForOrder(String uid, String oid, int points) {
        List<PointsTransactionDO> existing = transactionMapper.selectByRelatedOrderId(oid);
        if (existing.stream().anyMatch(t -> TYPE_REDEEM.equals(t.getType()))) {
            log.info("points already deducted for order {}, skipping", oid);
            return;
        }
        changeBalance(uid, -points);
        insertTransaction(uid, oid, -points, TYPE_REDEEM);
    }

    @Transactional
    @Override
    public void refundForOrder(String uid, String oid) {
        List<PointsTransactionDO> transactions = transactionMapper.selectByRelatedOrderId(oid);
        Optional<PointsTransactionDO> redeem = transactions.stream()
                .filter(t -> TYPE_REDEEM.equals(t.getType()))
                .findFirst();
        boolean alreadyRefunded = transactions.stream().anyMatch(t -> TYPE_REFUND.equals(t.getType()));
        if (redeem.isEmpty() || alreadyRefunded) {
            log.info("nothing to refund for order {}", oid);
            return;
        }
        if (!uid.equals(redeem.get().getUid())) {
            throw new IllegalArgumentException("order " + oid + " does not belong to user " + uid);
        }
        int amount = -redeem.get().getPointsChange();
        changeBalance(uid, amount);
        insertTransaction(uid, oid, amount, TYPE_REFUND);
    }

    /** Applies a signed change with compare-and-set, retrying on concurrent updates. */
    private void changeBalance(String uid, int change) {
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            PointsAccountDO account = findAccount(uid);
            int newPoint = account.getCurrentPoint() + change;
            if (newPoint < 0) {
                throw new IllegalStateException("insufficient points: have "
                        + account.getCurrentPoint() + ", need " + (-change));
            }
            if (accountMapper.compareAndUpdatePoint(uid, account.getCurrentPoint(), newPoint,
                    LocalDateTime.now()) == 1) {
                return;
            }
        }
        throw new IllegalStateException("points balance changed; please retry");
    }

    private void insertTransaction(String uid, String oid, int change, String type) {
        LocalDateTime now = LocalDateTime.now();
        PointsTransactionDO txn = new PointsTransactionDO();
        txn.setPtid("PT-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        txn.setUid(uid);
        txn.setRelatedOrderId(oid);
        txn.setPointsChange(change);
        txn.setType(type);
        txn.setGmtCreate(now);
        txn.setGmtModified(now);
        transactionMapper.insert(txn);
    }

    private PointsAccountDO findAccount(String uid) {
        PointsAccountDO account = accountMapper.selectByUid(uid);
        if (account == null) {
            throw new IllegalArgumentException("points account not found: " + uid);
        }
        return account;
    }

    private PointsHistoryVO toHistoryVO(PointsTransactionDO txn) {
        PointsHistoryVO vo = new PointsHistoryVO();
        vo.setPtid(txn.getPtid());
        vo.setType(txn.getType());
        vo.setPointsChange(txn.getPointsChange());
        vo.setRelatedOrderId(txn.getRelatedOrderId());
        vo.setGmtCreate(txn.getGmtCreate());
        return vo;
    }
}
