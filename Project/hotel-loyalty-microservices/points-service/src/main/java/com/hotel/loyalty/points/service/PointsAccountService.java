package com.hotel.loyalty.points.service;

import com.hotel.loyalty.points.vo.PointsAccountVO;
import com.hotel.loyalty.points.vo.PointsHistoryVO;

import java.util.List;

/**
 * Points balance, history and the two redemption-saga steps.
 *
 * @since 2.0
 */
public interface PointsAccountService {

    PointsAccountVO getAccount(String uid);

    List<PointsHistoryVO> getHistory(String uid);

    /**
     * Saga step: deducts points and records a REDEEM transaction, in one local
     * transaction. Idempotent per order: a repeated call for the same oid does nothing.
     */
    void deductForOrder(String uid, String oid, int points);

    /**
     * Saga compensation: gives back the points of an order and records a REFUND.
     * Idempotent, and a no-op if nothing was deducted for the order.
     */
    void refundForOrder(String uid, String oid);
}
