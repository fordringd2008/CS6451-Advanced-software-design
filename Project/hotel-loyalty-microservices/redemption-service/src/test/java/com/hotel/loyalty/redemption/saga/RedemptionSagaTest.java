package com.hotel.loyalty.redemption.saga;

import com.hotel.loyalty.redemption.client.CatalogClient;
import com.hotel.loyalty.redemption.client.CatalogProductDTO;
import com.hotel.loyalty.redemption.client.PointsAccountDTO;
import com.hotel.loyalty.redemption.client.PointsClient;
import com.hotel.loyalty.redemption.domain.PaymentMethodDO;
import com.hotel.loyalty.redemption.dto.RedemptionRequest;
import com.hotel.loyalty.redemption.mapper.PaymentMethodMapper;
import com.hotel.loyalty.redemption.payment.PaymentGateway;
import com.hotel.loyalty.redemption.payment.PaymentStrategyFactory;
import com.hotel.loyalty.redemption.payment.PointsOnlyStrategy;
import com.hotel.loyalty.redemption.payment.PointsPlusCashStrategy;
import com.hotel.loyalty.redemption.payment.PointsPlusVoucherStrategy;
import com.hotel.loyalty.redemption.service.OrderService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link RedemptionSaga}: happy path order and compensations.
 */
class RedemptionSagaTest {

    private CatalogClient catalogClient;
    private PointsClient pointsClient;
    private OrderService orderService;
    private PaymentMethodMapper paymentMethodMapper;
    private RedemptionSaga saga;

    @BeforeEach
    void setUp() {
        catalogClient = mock(CatalogClient.class);
        pointsClient = mock(PointsClient.class);
        orderService = mock(OrderService.class);
        paymentMethodMapper = mock(PaymentMethodMapper.class);
        PaymentStrategyFactory factory = new PaymentStrategyFactory(List.of(
                new PointsOnlyStrategy(), new PointsPlusCashStrategy(), new PointsPlusVoucherStrategy()));
        saga = new RedemptionSaga(catalogClient, pointsClient, orderService, paymentMethodMapper,
                factory, mock(PaymentGateway.class));

        CatalogProductDTO product = new CatalogProductDTO();
        product.setPid("P-001");
        product.setName("Breakfast Buffet Voucher");
        product.setTotalPointsRequired(500);
        product.setMinPointsRequired(500);
        product.setRemainingStock(10);
        when(catalogClient.getProduct("P-001")).thenReturn(product);

        PointsAccountDTO account = new PointsAccountDTO();
        account.setUid("guest");
        account.setCurrentPoint(5000);
        when(pointsClient.getAccount("guest")).thenReturn(account);

        when(paymentMethodMapper.selectByPmid("PM-1")).thenReturn(new PaymentMethodDO());
        when(orderService.createPending(any(), anyString())).thenReturn("O-1");
    }

    private RedemptionRequest pointsOnly(int points) {
        RedemptionRequest r = new RedemptionRequest();
        r.setUid("guest");
        r.setPid("P-001");
        r.setPmid("PM-1");
        r.setPointsUsed(points);
        return r;
    }

    @Test
    void testRedeem_whenAllStepsSucceed_shouldRunStepsInOrderWithoutCompensation() {
        String oid = saga.redeem(pointsOnly(500));

        assertThat(oid).isEqualTo("O-1");
        InOrder order = inOrder(orderService, catalogClient, pointsClient);
        order.verify(orderService).createPending(any(), anyString());
        order.verify(catalogClient).reserveStock("P-001", "O-1", 1);
        order.verify(pointsClient).deduct("guest", "O-1", 500);
        order.verify(orderService).markPaid("O-1");
        verify(pointsClient, never()).refund(anyString(), anyString());
        verify(catalogClient, never()).releaseStock(anyString());
        verify(orderService, never()).cancel(anyString());
    }

    @Test
    void testRedeem_whenPointsDeductFails_shouldRefundReleaseAndCancel() {
        doThrow(new IllegalStateException("insufficient points"))
                .when(pointsClient).deduct("guest", "O-1", 500);

        assertThatThrownBy(() -> saga.redeem(pointsOnly(500)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("insufficient points");

        InOrder order = inOrder(pointsClient, catalogClient, orderService);
        order.verify(pointsClient).refund("guest", "O-1");
        order.verify(catalogClient).releaseStock("O-1");
        order.verify(orderService).cancel("O-1");
        verify(orderService, never()).markPaid(anyString());
    }

    @Test
    void testRedeem_whenStockReserveFails_shouldReleaseAndCancelButNotRefund() {
        doThrow(new IllegalStateException("product is out of stock"))
                .when(catalogClient).reserveStock("P-001", "O-1", 1);

        assertThatThrownBy(() -> saga.redeem(pointsOnly(500)))
                .isInstanceOf(IllegalStateException.class);

        verify(pointsClient, never()).deduct(anyString(), anyString(), anyInt());
        verify(pointsClient, never()).refund(anyString(), anyString());
        verify(catalogClient).releaseStock("O-1");
        verify(orderService).cancel("O-1");
    }

    @Test
    void testRedeem_whenCompensationItselfFails_shouldStillRunTheOtherCompensations() {
        doThrow(new IllegalStateException("boom")).when(pointsClient).deduct("guest", "O-1", 500);
        doThrow(new IllegalStateException("points-service down")).when(pointsClient).refund("guest", "O-1");

        assertThatThrownBy(() -> saga.redeem(pointsOnly(500))).hasMessageContaining("boom");

        verify(catalogClient).releaseStock("O-1");
        verify(orderService).cancel("O-1");
    }

    @Test
    void testRedeem_whenPaymentInvalid_shouldFailBeforeCreatingAnOrder() {
        assertThatThrownBy(() -> saga.redeem(pointsOnly(300)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("full product price");

        verify(orderService, never()).createPending(any(), any());
    }
}
