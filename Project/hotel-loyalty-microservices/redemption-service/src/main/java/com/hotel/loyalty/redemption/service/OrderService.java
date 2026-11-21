package com.hotel.loyalty.redemption.service;

import com.hotel.loyalty.redemption.domain.OrderDO;
import com.hotel.loyalty.redemption.dto.RedemptionRequest;

import java.util.List;

/**
 * Local transactions on the order table. Each method is one saga step owned by
 * this service; state changes go through the {@code OrderContext} state machine.
 *
 * @since 2.0
 */
public interface OrderService {

    /** T1: creates the order in PENDING_PAYMENT and returns its oid. */
    String createPending(RedemptionRequest request, String productName);

    /** Last step: PENDING_PAYMENT → PAID. */
    void markPaid(String oid);

    /** Compensation: → CANCELLED. No-op if already cancelled. */
    void cancel(String oid);

    List<OrderDO> listByUid(String uid);

    int countActiveByPid(String pid);
}
