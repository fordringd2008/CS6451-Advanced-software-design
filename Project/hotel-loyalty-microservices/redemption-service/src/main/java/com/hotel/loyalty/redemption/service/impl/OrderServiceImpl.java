package com.hotel.loyalty.redemption.service.impl;

import com.hotel.loyalty.redemption.domain.OrderDO;
import com.hotel.loyalty.redemption.dto.RedemptionRequest;
import com.hotel.loyalty.redemption.enums.OrderStatusEnum;
import com.hotel.loyalty.redemption.mapper.OrderMapper;
import com.hotel.loyalty.redemption.order.OrderContext;
import com.hotel.loyalty.redemption.service.OrderService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Order local transactions (State pattern + compare-and-set, as in the monolith).
 *
 * @since 2.0
 */
@Service
public class OrderServiceImpl implements OrderService {

    private static final String ORDER_ID_PREFIX = "O-";
    private static final int IDENTIFIER_SUFFIX_LENGTH = 8;

    private final OrderMapper orderMapper;

    public OrderServiceImpl(OrderMapper orderMapper) {
        this.orderMapper = orderMapper;
    }

    @Transactional
    @Override
    public String createPending(RedemptionRequest request, String productName) {
        String oid = ORDER_ID_PREFIX + UUID.randomUUID().toString()
                .substring(0, IDENTIFIER_SUFFIX_LENGTH).toUpperCase();
        LocalDateTime now = LocalDateTime.now();
        OrderDO order = new OrderDO();
        order.setOid(oid);
        order.setUid(request.getUid());
        order.setPid(request.getPid());
        order.setProductName(productName);
        order.setPmid(request.getPmid());
        order.setPointsUsed(request.getPointsUsed());
        order.setCashUsed(request.getCashUsed());
        order.setVoucherUsed(request.getVoucherUsed());
        order.setStatus(OrderStatusEnum.PENDING_PAYMENT.getCode());
        order.setGmtCreate(now);
        order.setGmtModified(now);
        orderMapper.insert(order);
        return oid;
    }

    @Transactional
    @Override
    public void markPaid(String oid) {
        OrderDO order = findOrder(oid);
        OrderContext ctx = OrderContext.fromDbStatus(oid, order.getStatus());
        ctx.pay();
        updateStatus(oid, order.getStatus(), ctx);
    }

    @Transactional
    @Override
    public void cancel(String oid) {
        OrderDO order = findOrder(oid);
        if (OrderStatusEnum.CANCELLED.getCode().equals(order.getStatus())) {
            return;
        }
        OrderContext ctx = OrderContext.fromDbStatus(oid, order.getStatus());
        ctx.cancel();
        updateStatus(oid, order.getStatus(), ctx);
    }

    @Override
    public List<OrderDO> listByUid(String uid) {
        return orderMapper.selectByUid(uid);
    }

    @Override
    public int countActiveByPid(String pid) {
        return orderMapper.countActiveByPid(pid);
    }

    private void updateStatus(String oid, Integer oldStatus, OrderContext ctx) {
        if (orderMapper.compareAndUpdateStatus(oid, oldStatus,
                ctx.getCurrentState().getStatus().getCode(), LocalDateTime.now()) != 1) {
            throw new IllegalStateException("concurrent modification on order status; please retry");
        }
    }

    private OrderDO findOrder(String oid) {
        OrderDO order = orderMapper.selectByOid(oid);
        if (order == null) {
            throw new IllegalArgumentException("order not found: " + oid);
        }
        return order;
    }
}
