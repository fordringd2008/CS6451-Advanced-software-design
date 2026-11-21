package com.hotel.loyalty.points.service.impl;

import com.hotel.loyalty.points.client.IdentityClient;
import com.hotel.loyalty.points.client.IdentityUserDTO;
import com.hotel.loyalty.points.common.DownstreamServiceException;
import com.hotel.loyalty.points.domain.PointsAccountDO;
import com.hotel.loyalty.points.dto.PointsAdjustmentDTO;
import com.hotel.loyalty.points.mapper.PointsAccountMapper;
import com.hotel.loyalty.points.messaging.PointsAdjustmentProducer;
import com.hotel.loyalty.points.vo.UserPointsVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Unit tests for {@link PointsAdjustmentServiceImpl}: UC5 preconditions before anything is enqueued. */
class PointsAdjustmentServiceImplTest {

    private IdentityClient identityClient;
    private PointsAccountMapper accountMapper;
    private PointsAdjustmentProducer producer;
    private PointsAdjustmentServiceImpl service;

    @BeforeEach
    void setUp() {
        identityClient = mock(IdentityClient.class);
        accountMapper = mock(PointsAccountMapper.class);
        producer = mock(PointsAdjustmentProducer.class);
        service = new PointsAdjustmentServiceImpl(identityClient, accountMapper, producer);
    }

    private IdentityUserDTO user(int status) {
        IdentityUserDTO u = new IdentityUserDTO();
        u.setUid("guest");
        u.setName("alice");
        u.setStatus(status);
        return u;
    }

    private PointsAccountDO account() {
        PointsAccountDO a = new PointsAccountDO();
        a.setUid("guest");
        a.setLevel(2);
        a.setCurrentPoint(5000);
        return a;
    }

    private PointsAdjustmentDTO dto(int points) {
        PointsAdjustmentDTO d = new PointsAdjustmentDTO();
        d.setUid("guest");
        d.setPoints(points);
        return d;
    }

    @Test
    void testGetUserByUid_shouldComposeIdentityAndPointsData() {
        when(identityClient.getUser("guest")).thenReturn(user(0));
        when(accountMapper.selectByUid("guest")).thenReturn(account());

        UserPointsVO vo = service.getUserByUid("guest");

        assertThat(vo.getName()).isEqualTo("alice");
        assertThat(vo.getLevel()).isEqualTo(2);
        assertThat(vo.getCurrentPoint()).isEqualTo(5000);
    }

    @Test
    void testAdjustPoints_whenAccountNormal_shouldEnqueueEarn() {
        when(identityClient.getUser("guest")).thenReturn(user(0));
        when(accountMapper.selectByUid("guest")).thenReturn(account());

        assertThat(service.adjustPoints(dto(100))).isEqualTo("Accepted, entered processing queue");
        verify(producer).send("guest", 100, "EARN", null);
    }

    @Test
    void testAdjustPoints_whenAccountNotNormal_shouldRejectWithoutEnqueue() {
        when(identityClient.getUser("guest")).thenReturn(user(1));

        assertThatThrownBy(() -> service.adjustPoints(dto(100)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("account status is");
        verify(producer, never()).send(anyString(), anyInt(), anyString(), any());
    }

    @Test
    void testAdjustPoints_whenIdentityUnavailable_shouldFailWithoutEnqueue() {
        when(identityClient.getUser("guest")).thenThrow(new DownstreamServiceException("identity-service is unavailable"));

        assertThatThrownBy(() -> service.adjustPoints(dto(100))).isInstanceOf(DownstreamServiceException.class);
        verify(producer, never()).send(anyString(), anyInt(), anyString(), any());
    }
}
