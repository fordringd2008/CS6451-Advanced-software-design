package com.hotel.loyalty.identity.service.impl;

import com.hotel.loyalty.identity.client.PointsAccountDTO;
import com.hotel.loyalty.identity.client.PointsClient;
import com.hotel.loyalty.identity.common.DownstreamServiceException;
import com.hotel.loyalty.identity.service.UserService;
import com.hotel.loyalty.identity.vo.AccountVO;
import com.hotel.loyalty.identity.vo.MemberVO;
import com.hotel.loyalty.identity.vo.UserVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link AccountServiceImpl}: UC1 view account and UC5 verify member, moved from
 * redemption-service and points-service. User data is local; level and balance come from points-service.
 */
class AccountServiceImplTest {

    private UserService userService;
    private PointsClient pointsClient;
    private AccountServiceImpl service;

    @BeforeEach
    void setUp() {
        userService = mock(UserService.class);
        pointsClient = mock(PointsClient.class);
        service = new AccountServiceImpl(userService, pointsClient);

        UserVO user = new UserVO();
        user.setUid("guest");
        user.setName("alice");
        user.setRole(0);
        user.setRoleLabel("Guest");
        user.setStatus(0);
        user.setStatusLabel("Normal");
        user.setRegisterTime(LocalDateTime.of(2026, 1, 2, 9, 30));
        when(userService.getUser("guest")).thenReturn(user);

        PointsAccountDTO points = new PointsAccountDTO();
        points.setUid("guest");
        points.setLevel(2);
        points.setLevelLabel("L2");
        points.setCurrentPoint(5000);
        when(pointsClient.getAccount("guest")).thenReturn(points);
    }

    @Test
    void testGetAccount_shouldCombineLocalUserAndPointsData() {
        AccountVO vo = service.getAccount("guest");

        assertThat(vo.getUid()).isEqualTo("guest");
        assertThat(vo.getName()).isEqualTo("alice");
        assertThat(vo.getRoleLabel()).isEqualTo("Guest");
        assertThat(vo.getStatusLabel()).isEqualTo("Normal");
        assertThat(vo.getLevelLabel()).isEqualTo("L2");
        assertThat(vo.getCurrentPoint()).isEqualTo(5000);
        assertThat(vo.getRegisterTimeDisplay()).isEqualTo("02/01/2026 09:30");
    }

    @Test
    void testGetAccount_whenUserNotFound_shouldThrowWithoutCallingPoints() {
        when(userService.getUser("nobody")).thenThrow(new IllegalArgumentException("user not found: nobody"));

        assertThatThrownBy(() -> service.getAccount("nobody"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("not found");
        verify(pointsClient, never()).getAccount("nobody");
    }

    @Test
    void testGetAccount_whenPointsServiceDown_shouldReportDownstreamFailure() {
        when(pointsClient.getAccount("guest")).thenThrow(new DownstreamServiceException("points-service is unavailable"));

        assertThatThrownBy(() -> service.getAccount("guest")).isInstanceOf(DownstreamServiceException.class);
    }

    @Test
    void testVerifyMember_shouldReturnStatusLevelAndBalance() {
        MemberVO vo = service.verifyMember("guest");

        assertThat(vo.getUid()).isEqualTo("guest");
        assertThat(vo.getName()).isEqualTo("alice");
        assertThat(vo.getStatus()).isEqualTo(0);
        assertThat(vo.getLevel()).isEqualTo(2);
        assertThat(vo.getCurrentPoint()).isEqualTo(5000);
    }

    @Test
    void testVerifyMember_whenUserNotFound_shouldThrow() {
        when(userService.getUser("ghost")).thenThrow(new IllegalArgumentException("user not found: ghost"));

        assertThatThrownBy(() -> service.verifyMember("ghost"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("ghost");
    }
}
