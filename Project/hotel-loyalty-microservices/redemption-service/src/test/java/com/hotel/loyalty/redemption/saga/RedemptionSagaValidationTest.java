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

import java.util.List;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The monolith's redeem() rejected these cases before touching any table
 * (GuestPointsServiceImplTest / IntegrationTest). The saga must reject them before T1 as well, so no
 * order, stock reservation or points deduction is ever made.
 */
class RedemptionSagaValidationTest {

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
        saga = new RedemptionSaga(catalogClient, pointsClient, orderService, paymentMethodMapper,
                new PaymentStrategyFactory(List.of(new PointsOnlyStrategy(), new PointsPlusCashStrategy(),
                        new PointsPlusVoucherStrategy())),
                mock(PaymentGateway.class));
        when(paymentMethodMapper.selectByPmid("PM-1")).thenReturn(new PaymentMethodDO());
        PointsAccountDTO account = new PointsAccountDTO();
        account.setCurrentPoint(5000);
        when(pointsClient.getAccount("guest")).thenReturn(account);
    }

    private CatalogProductDTO product(int remainingStock) {
        CatalogProductDTO p = new CatalogProductDTO();
        p.setPid("P-001");
        p.setName("Breakfast Buffet Voucher");
        p.setTotalPointsRequired(500);
        p.setMinPointsRequired(500);
        p.setRemainingStock(remainingStock);
        return p;
    }

    private RedemptionRequest request(String pid, String pmid) {
        RedemptionRequest r = new RedemptionRequest();
        r.setUid("guest");
        r.setPid(pid);
        r.setPmid(pmid);
        r.setPointsUsed(500);
        return r;
    }

    private void assertNothingHappened() {
        verify(orderService, never()).createPending(any(), any());
        verify(catalogClient, never()).reserveStock(anyString(), anyString(), anyInt());
        verify(pointsClient, never()).deduct(anyString(), anyString(), anyInt());
    }

    @Test
    void testRedeem_whenProductOutOfStock_shouldThrowBeforeAnyStep() {
        when(catalogClient.getProduct("P-001")).thenReturn(product(0));

        assertThatThrownBy(() -> saga.redeem(request("P-001", "PM-1")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("out of stock");
        assertNothingHappened();
    }

    @Test
    void testRedeem_whenPaymentMethodNotFound_shouldThrowBeforeAnyStep() {
        when(catalogClient.getProduct("P-001")).thenReturn(product(10));

        assertThatThrownBy(() -> saga.redeem(request("P-001", "PM-9")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("payment method not found");
        assertNothingHappened();
    }

    @Test
    void testRedeem_whenProductNotFound_shouldThrowBeforeAnyStep() {
        when(catalogClient.getProduct("P-404")).thenThrow(new IllegalArgumentException("product not found: P-404"));

        assertThatThrownBy(() -> saga.redeem(request("P-404", "PM-1")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("product not found");
        assertNothingHappened();
    }

    @Test
    void testRedeem_whenUserHasNoPointsAccount_shouldThrowBeforeAnyStep() {
        when(catalogClient.getProduct("P-001")).thenReturn(product(10));
        when(pointsClient.getAccount("nobody")).thenThrow(new IllegalArgumentException("points account not found: nobody"));
        RedemptionRequest r = request("P-001", "PM-1");
        r.setUid("nobody");

        assertThatThrownBy(() -> saga.redeem(r)).isInstanceOf(IllegalArgumentException.class);
        assertNothingHappened();
    }
}
