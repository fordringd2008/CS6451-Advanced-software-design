package com.hotel.loyalty.redemption.service.impl;

import com.hotel.loyalty.redemption.client.IdentityClient;
import com.hotel.loyalty.redemption.client.IdentityUserDTO;
import com.hotel.loyalty.redemption.client.PointsAccountDTO;
import com.hotel.loyalty.redemption.client.PointsClient;
import com.hotel.loyalty.redemption.common.DownstreamServiceException;
import com.hotel.loyalty.redemption.domain.OrderDO;
import com.hotel.loyalty.redemption.dto.RedemptionRequest;
import com.hotel.loyalty.redemption.saga.RedemptionSaga;
import com.hotel.loyalty.redemption.service.OrderService;
import com.hotel.loyalty.redemption.vo.MyPointsVO;
import com.hotel.loyalty.redemption.vo.PointsHistoryVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link GuestPointsServiceImpl}: UC2 my points and orders (composed from identity,
 * points and local orders) and UC3 redeem (delegated to the saga). The account, points mall and
 * confirm-payment pages moved to identity-service and catalog-service and are tested there.
 */
class GuestPointsServiceImplTest {

    private IdentityClient identityClient;
    private PointsClient pointsClient;
    private OrderService orderService;
    private RedemptionSaga saga;
    private GuestPointsServiceImpl service;

    @BeforeEach
    void setUp() {
        identityClient = mock(IdentityClient.class);
        pointsClient = mock(PointsClient.class);
        orderService = mock(OrderService.class);
        saga = mock(RedemptionSaga.class);
        service = new GuestPointsServiceImpl(identityClient, pointsClient, orderService, saga);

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
    void testGetMyPoints_whenPointsServiceDown_shouldReport502Cause() {
        when(pointsClient.getAccount("guest")).thenThrow(new DownstreamServiceException("points-service is unavailable"));

        assertThatThrownBy(() -> service.getMyPoints("guest")).isInstanceOf(DownstreamServiceException.class);
    }

    @Test
    void testGetMyPoints_whenUserNotFound_shouldThrowWithoutReadingOrders() {
        when(identityClient.getUser("nobody")).thenThrow(new IllegalArgumentException("user not found: nobody"));

        assertThatThrownBy(() -> service.getMyPoints("nobody"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("not found");
        verify(orderService, never()).listByUid("nobody");
    }

    @Test
    void testRedeem_shouldDelegateToSaga() {
        RedemptionRequest request = new RedemptionRequest();
        when(saga.redeem(request)).thenReturn("O-9");

        assertThat(service.redeem(request)).isEqualTo("O-9");
        verify(saga).redeem(request);
    }
}
