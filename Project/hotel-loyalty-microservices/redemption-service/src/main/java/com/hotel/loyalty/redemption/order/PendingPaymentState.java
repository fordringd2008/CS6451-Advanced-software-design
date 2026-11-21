package com.hotel.loyalty.redemption.order;

import com.hotel.loyalty.redemption.enums.OrderStatusEnum;

/**
 * Initial order state — awaiting payment (status code 1).
 *
 * @author wukewei
 * @since 1.0
 */
public class PendingPaymentState implements OrderState {

    public static final PendingPaymentState INSTANCE = new PendingPaymentState();

    private PendingPaymentState() {
    }

    @Override
    public OrderStatusEnum getStatus() {
        return OrderStatusEnum.PENDING_PAYMENT;
    }

    @Override
    public void pay(OrderContext context) {
        context.setState(PaidState.INSTANCE);
    }

    @Override
    public void complete(OrderContext context) {
        throw new IllegalStateException("cannot complete an unpaid order");
    }

    @Override
    public void cancel(OrderContext context) {
        context.setState(CancelledState.INSTANCE);
    }
}