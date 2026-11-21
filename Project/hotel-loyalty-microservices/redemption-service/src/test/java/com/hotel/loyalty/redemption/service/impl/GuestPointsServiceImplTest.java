package com.hotel.loyalty.redemption.service.impl;

import com.hotel.loyalty.redemption.client.CatalogClient;
import com.hotel.loyalty.redemption.client.CatalogProductDTO;
import com.hotel.loyalty.redemption.client.IdentityClient;
import com.hotel.loyalty.redemption.client.IdentityUserDTO;
import com.hotel.loyalty.redemption.client.PointsAccountDTO;
import com.hotel.loyalty.redemption.client.PointsClient;
import com.hotel.loyalty.redemption.common.DownstreamServiceException;
import com.hotel.loyalty.redemption.domain.OrderDO;
import com.hotel.loyalty.redemption.domain.PaymentMethodDO;
import com.hotel.loyalty.redemption.dto.RedemptionRequest;
import com.hotel.loyalty.redemption.mapper.PaymentMethodMapper;
import com.hotel.loyalty.redemption.saga.RedemptionSaga;
import com.hotel.loyalty.redemption.service.OrderService;
import com.hotel.loyalty.redemption.vo.AccountVO;
import com.hotel.loyalty.redemption.vo.ConfirmPaymentVO;
import com.hotel.loyalty.redemption.vo.MyPointsVO;
import com.hotel.loyalty.redemption.vo.PointsHistoryVO;
import com.hotel.loyalty.redemption.vo.PointsMallVO;
import com.hotel.loyalty.redemption.vo.ProductVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link GuestPointsServiceImpl}, ported from the monolith's GuestPointsServiceImplTest.
 * The monolith joined user/order/product tables; here the same views are composed from the
 * identity, points and catalog services (API composition).
 */
class GuestPointsServiceImplTest {

    private IdentityClient identityClient;
    private PointsClient pointsClient;
    private CatalogClient catalogClient;
    private OrderService orderService;
    private PaymentMethodMapper paymentMethodMapper;
    private RedemptionSaga saga;
    private GuestPointsServiceImpl service;

    @BeforeEach
    void setUp() {
        identityClient = mock(IdentityClient.class);
        pointsClient = mock(PointsClient.class);
        catalogClient = mock(CatalogClient.class);
        orderService = mock(OrderService.class);
        paymentMethodMapper = mock(PaymentMethodMapper.class);
        saga = mock(RedemptionSaga.class);
        service = new GuestPointsServiceImpl(identityClient, pointsClient, catalogClient, orderService,
                paymentMethodMapper, saga);

        IdentityUserDTO user = new IdentityUserDTO();
        user.setUid("guest");
        user.setName("alice");
        user.setRole(0);
        user.setRoleLabel("Guest");
        user.setStatus(0);
        user.setStatusLabel("Normal");
        user.setRegisterTime(LocalDateTime.of(2026, 1, 2, 0, 0));
        when(identityClient.getUser("guest")).thenReturn(user);

        PointsAccountDTO account = new PointsAccountDTO();
        account.setUid("guest");
        account.setLevel(2);
        account.setLevelLabel("L2");
        account.setCurrentPoint(5000);
        when(pointsClient.getAccount("guest")).thenReturn(account);
    }

    @Test
    void testGetAccount_shouldCombineIdentityAndPointsData() {
        AccountVO vo = service.getAccount("guest");

        assertThat(vo.getName()).isEqualTo("alice");
        assertThat(vo.getStatusLabel()).isEqualTo("Normal");
        assertThat(vo.getLevelLabel()).isEqualTo("L2");
        assertThat(vo.getCurrentPoint()).isEqualTo(5000);
    }

    @Test
    void testGetPointsMall_whenUserExists_shouldReturnBalanceAndProducts() {
        ProductVO product = new ProductVO();
        product.setPid("P-001");
        when(catalogClient.listAvailable()).thenReturn(List.of(product));

        PointsMallVO vo = service.getPointsMall("guest");

        assertThat(vo.getCurrentPoint()).isEqualTo(5000);
        assertThat(vo.getProducts()).extracting(ProductVO::getPid).containsExactly("P-001");
    }

    @Test
    void testGetPointsMall_whenUserNotFound_shouldThrow() {
        when(pointsClient.getAccount("nobody"))
                .thenThrow(new IllegalArgumentException("points account not found: nobody"));

        assertThatThrownBy(() -> service.getPointsMall("nobody"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("not found");
    }

    @Test
    void testGetMyPoints_whenUserExists_shouldReturnPointsRedemptionsAndHistory() {
        OrderDO order = new OrderDO();
        order.setOid("O-1");
        order.setPid("P-001");
        order.setProductName("Breakfast Buffet Voucher");
        order.setPointsUsed(500);
        order.setStatus(2);
        when(orderService.listByUid("guest")).thenReturn(List.of(order));
        PointsHistoryVO history = new PointsHistoryVO();
        history.setType("REDEEM");
        history.setPointsChange(-500);
        when(pointsClient.getHistory("guest")).thenReturn(List.of(history));

        MyPointsVO vo = service.getMyPoints("guest");

        assertThat(vo.getName()).isEqualTo("alice");
        assertThat(vo.getCurrentPoint()).isEqualTo(5000);
        assertThat(vo.getRedemptions()).singleElement().satisfies(r -> {
            assertThat(r.getProductName()).isEqualTo("Breakfast Buffet Voucher");
            assertThat(r.getStatusLabel()).isEqualTo("Paid");
        });
        assertThat(vo.getHistory()).singleElement().extracting(PointsHistoryVO::getPointsChange).isEqualTo(-500);
    }

    @Test
    void testGetConfirmPayment_shouldListPaymentMethodsAndBalance() {
        CatalogProductDTO product = new CatalogProductDTO();
        product.setPid("P-004");
        product.setName("Spa Day Pass");
        product.setTotalPointsRequired(3000);
        product.setMinPointsRequired(1000);
        when(catalogClient.getProduct("P-004")).thenReturn(product);
        PaymentMethodDO pm = new PaymentMethodDO();
        pm.setPmid("PM-1");
        pm.setName("Points Only");
        when(paymentMethodMapper.selectAll()).thenReturn(List.of(pm));

        ConfirmPaymentVO vo = service.getConfirmPayment("guest", "P-004");

        assertThat(vo.getAvailableBalance()).isEqualTo(5000);
        assertThat(vo.getMinPointsRequired()).isEqualTo(1000);
        assertThat(vo.getPaymentMethods()).singleElement().satisfies(m -> assertThat(m.getPmid()).isEqualTo("PM-1"));
    }

    @Test
    void testGetConfirmPayment_whenProductNotFound_shouldThrow() {
        when(catalogClient.getProduct("P-404")).thenThrow(new IllegalArgumentException("product not found: P-404"));

        assertThatThrownBy(() -> service.getConfirmPayment("guest", "P-404"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("product not found");
    }

    @Test
    void testGetMyPoints_whenPointsServiceDown_shouldReport502Cause() {
        when(pointsClient.getAccount("guest")).thenThrow(new DownstreamServiceException("points-service is unavailable"));

        assertThatThrownBy(() -> service.getMyPoints("guest")).isInstanceOf(DownstreamServiceException.class);
    }

    @Test
    void testRedeem_shouldDelegateToSaga() {
        RedemptionRequest request = new RedemptionRequest();
        when(saga.redeem(request)).thenReturn("O-9");

        assertThat(service.redeem(request)).isEqualTo("O-9");
        verify(saga).redeem(request);
    }
}
