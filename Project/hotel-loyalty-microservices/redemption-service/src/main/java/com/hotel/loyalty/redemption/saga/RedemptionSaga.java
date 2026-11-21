package com.hotel.loyalty.redemption.saga;

import com.hotel.loyalty.redemption.client.CatalogClient;
import com.hotel.loyalty.redemption.client.CatalogProductDTO;
import com.hotel.loyalty.redemption.client.PointsAccountDTO;
import com.hotel.loyalty.redemption.client.PointsClient;
import com.hotel.loyalty.redemption.domain.PaymentMethodDO;
import com.hotel.loyalty.redemption.dto.RedemptionRequest;
import com.hotel.loyalty.redemption.enums.PaymentTypeEnum;
import com.hotel.loyalty.redemption.mapper.PaymentMethodMapper;
import com.hotel.loyalty.redemption.payment.PaymentGateway;
import com.hotel.loyalty.redemption.payment.PaymentGatewayResult;
import com.hotel.loyalty.redemption.payment.PaymentRequest;
import com.hotel.loyalty.redemption.payment.PaymentResult;
import com.hotel.loyalty.redemption.payment.PaymentStrategyFactory;
import com.hotel.loyalty.redemption.service.OrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Orchestrated saga for a redemption.
 * <p>
 * In the monolith, {@code GuestPointsServiceImpl.redeem()} changed points,
 * order, points history and stock in ONE database transaction. After the split
 * those rows live in three services, so the redemption becomes a sequence of
 * local transactions, each in its owning service:
 * <pre>
 *   T1 create order PENDING   (redemption)
 *   T2 reserve stock          (catalog)
 *   T3 deduct points + record (points)
 *   T4 charge cash / voucher  (payment gateway)
 *   T5 mark order PAID        (redemption)
 * </pre>
 * If any step fails, the steps already attempted are compensated in reverse:
 * refund points, release stock, cancel the order. Every remote step is
 * idempotent per order id, so a compensation may safely be called for a step
 * whose outcome is unknown (for example after a timeout).
 *
 * @since 2.0
 */
@Component
public class RedemptionSaga {

    private static final Logger log = LoggerFactory.getLogger(RedemptionSaga.class);
    private static final int SINGLE_ITEM_QUANTITY = 1;

    private final CatalogClient catalogClient;
    private final PointsClient pointsClient;
    private final OrderService orderService;
    private final PaymentMethodMapper paymentMethodMapper;
    private final PaymentStrategyFactory paymentStrategyFactory;
    private final PaymentGateway paymentGateway;

    public RedemptionSaga(CatalogClient catalogClient, PointsClient pointsClient, OrderService orderService,
                          PaymentMethodMapper paymentMethodMapper, PaymentStrategyFactory paymentStrategyFactory,
                          PaymentGateway paymentGateway) {
        this.catalogClient = catalogClient;
        this.pointsClient = pointsClient;
        this.orderService = orderService;
        this.paymentMethodMapper = paymentMethodMapper;
        this.paymentStrategyFactory = paymentStrategyFactory;
        this.paymentGateway = paymentGateway;
    }

    /**
     * Runs the saga.
     *
     * @return the new order id (status PAID)
     */
    public String redeem(RedemptionRequest request) {
        // ---- validation (no side effects yet) ----
        CatalogProductDTO product = catalogClient.getProduct(request.getPid());
        if (product.getRemainingStock() == null || product.getRemainingStock() < SINGLE_ITEM_QUANTITY) {
            throw new IllegalStateException("product is out of stock: " + product.getPid());
        }
        PaymentMethodDO method = paymentMethodMapper.selectByPmid(request.getPmid());
        if (method == null) {
            throw new IllegalArgumentException("payment method not found: " + request.getPmid());
        }
        PaymentTypeEnum paymentType = PaymentTypeEnum.fromPmid(request.getPmid());
        if (paymentType == null) {
            throw new IllegalArgumentException("unsupported payment method: " + request.getPmid());
        }
        PointsAccountDTO account = pointsClient.getAccount(request.getUid());
        PaymentRequest paymentRequest = new PaymentRequest(request.getUid(), request.getPid(),
                request.getPmid(), request.getPointsUsed(), request.getCashUsed(),
                request.getVoucherUsed(), product.getTotalPointsRequired(),
                product.getMinPointsRequired(), account.getCurrentPoint());
        PaymentResult validation = paymentStrategyFactory.getStrategy(paymentType).validate(paymentRequest);
        if (!validation.isSuccess()) {
            throw new IllegalArgumentException(validation.getMessage());
        }

        // ---- T1 ----
        String oid = orderService.createPending(request, product.getName());
        boolean stockAttempted = false;
        boolean pointsAttempted = false;
        try {
            stockAttempted = true;
            catalogClient.reserveStock(request.getPid(), oid, SINGLE_ITEM_QUANTITY);       // T2

            pointsAttempted = true;
            pointsClient.deduct(request.getUid(), oid, request.getPointsUsed());          // T3

            settleSupplement(paymentType, paymentRequest);                                // T4

            orderService.markPaid(oid);                                                   // T5
            log.info("redemption saga completed: order={}, uid={}, pid={}", oid, request.getUid(), request.getPid());
            return oid;
        } catch (RuntimeException e) {
            log.warn("redemption saga failed for order {}: {} — compensating", oid, e.getMessage());
            compensate(oid, request.getUid(), stockAttempted, pointsAttempted);
            throw e;
        }
    }

    /** Settles the non-points part through the payment gateway (stub: always accepts). */
    private void settleSupplement(PaymentTypeEnum paymentType, PaymentRequest paymentRequest) {
        if (paymentType == PaymentTypeEnum.POINTS_PLUS_CASH) {
            PaymentGatewayResult result = paymentGateway.chargeCash(paymentRequest);
            if (!result.isSuccess()) {
                throw new IllegalStateException("cash payment rejected: " + result.getMessage());
            }
        } else if (paymentType == PaymentTypeEnum.POINTS_PLUS_VOUCHER) {
            PaymentGatewayResult result = paymentGateway.redeemVoucher(paymentRequest);
            if (!result.isSuccess()) {
                throw new IllegalStateException("voucher rejected: " + result.getMessage());
            }
        }
    }

    /** Reverse order: points → stock → order. Each compensation runs even if an earlier one fails. */
    private void compensate(String oid, String uid, boolean stockAttempted, boolean pointsAttempted) {
        if (pointsAttempted) {
            runCompensation("refund points", oid, () -> pointsClient.refund(uid, oid));
        }
        if (stockAttempted) {
            runCompensation("release stock", oid, () -> catalogClient.releaseStock(oid));
        }
        runCompensation("cancel order", oid, () -> orderService.cancel(oid));
    }

    private void runCompensation(String step, String oid, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            // A real system would retry from a durable saga log / outbox; here we flag it loudly.
            log.error("COMPENSATION FAILED ({}) for order {} — needs manual follow-up: {}", step, oid, e.getMessage());
        }
    }
}
