package com.hotel.loyalty.points.messaging;

import com.hotel.loyalty.points.domain.PointsAccountDO;
import com.hotel.loyalty.points.domain.PointsTransactionDO;
import com.hotel.loyalty.points.mapper.PointsAccountMapper;
import com.hotel.loyalty.points.mapper.PointsTransactionMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Unit tests for {@link PointsAdjustmentConsumer} (UC5 step 5), ported from the monolith. */
class PointsAdjustmentConsumerTest {

    private PointsAccountMapper accountMapper;
    private PointsTransactionMapper transactionMapper;
    private PointsAdjustmentConsumer consumer;

    @BeforeEach
    void setUp() {
        accountMapper = mock(PointsAccountMapper.class);
        transactionMapper = mock(PointsTransactionMapper.class);
        consumer = new PointsAdjustmentConsumer(accountMapper, transactionMapper);
    }

    private PointsAccountDO account(int balance) {
        PointsAccountDO a = new PointsAccountDO();
        a.setUid("guest");
        a.setLevel(2);
        a.setCurrentPoint(balance);
        return a;
    }

    @Test
    @DisplayName("valid message: CAS update succeeds and a transaction record is inserted")
    void testOnMessage_whenValidMessage_shouldCreditPointsAndInsertTransaction() {
        when(accountMapper.selectByUid("guest")).thenReturn(account(5000));
        when(accountMapper.compareAndUpdatePoint(eq("guest"), eq(5000), eq(5200), any())).thenReturn(1);

        consumer.onMessage(new PointsAdjustmentMessage("guest", 200, "EARN", null));

        ArgumentCaptor<PointsTransactionDO> captor = ArgumentCaptor.forClass(PointsTransactionDO.class);
        verify(transactionMapper).insert(captor.capture());
        assertThat(captor.getValue().getPointsChange()).isEqualTo(200);
        assertThat(captor.getValue().getType()).isEqualTo("EARN");
        assertThat(captor.getValue().getPtid()).startsWith("PT-").hasSize(11);
    }

    @Test
    @DisplayName("unknown account: message processing fails (triggers Artemis redelivery)")
    void testOnMessage_whenUserNotFound_shouldThrowIllegalState() {
        assertThatThrownBy(() -> consumer.onMessage(new PointsAdjustmentMessage("nobody", 100, "EARN", null)))
                .isInstanceOf(IllegalStateException.class);
        verify(transactionMapper, never()).insert(any());
    }

    @Test
    @DisplayName("negative balance guard: a change below zero is rejected")
    void testOnMessage_whenPointsWouldGoNegative_shouldThrowIllegalState() {
        when(accountMapper.selectByUid("guest")).thenReturn(account(100));

        assertThatThrownBy(() -> consumer.onMessage(new PointsAdjustmentMessage("guest", -200, "REDEEM", "O-1")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("negative");
        verify(accountMapper, never()).compareAndUpdatePoint(anyString(), anyInt(), anyInt(), any());
    }

    @Test
    @DisplayName("optimistic-lock conflict: CAS returns 0, exception forces redelivery")
    void testOnMessage_whenOptimisticLockConflict_shouldThrowIllegalState() {
        when(accountMapper.selectByUid("guest")).thenReturn(account(5000));
        when(accountMapper.compareAndUpdatePoint(anyString(), anyInt(), anyInt(), any())).thenReturn(0);

        assertThatThrownBy(() -> consumer.onMessage(new PointsAdjustmentMessage("guest", 200, "EARN", null)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("optimistic lock");
        verify(transactionMapper, never()).insert(any());
    }
}
