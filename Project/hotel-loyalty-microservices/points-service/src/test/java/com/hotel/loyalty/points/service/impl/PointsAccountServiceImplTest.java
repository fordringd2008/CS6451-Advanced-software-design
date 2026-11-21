package com.hotel.loyalty.points.service.impl;

import com.hotel.loyalty.points.domain.PointsAccountDO;
import com.hotel.loyalty.points.domain.PointsTransactionDO;
import com.hotel.loyalty.points.mapper.PointsAccountMapper;
import com.hotel.loyalty.points.mapper.PointsTransactionMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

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

/**
 * Unit tests for the redemption saga steps in {@link PointsAccountServiceImpl}.
 */
class PointsAccountServiceImplTest {

    private PointsAccountMapper accountMapper;
    private PointsTransactionMapper transactionMapper;
    private PointsAccountServiceImpl service;

    @BeforeEach
    void setUp() {
        accountMapper = mock(PointsAccountMapper.class);
        transactionMapper = mock(PointsTransactionMapper.class);
        service = new PointsAccountServiceImpl(accountMapper, transactionMapper);
    }

    private PointsAccountDO account(int balance) {
        PointsAccountDO a = new PointsAccountDO();
        a.setUid("guest");
        a.setLevel(2);
        a.setCurrentPoint(balance);
        return a;
    }

    private PointsTransactionDO txn(String type, int change) {
        PointsTransactionDO t = new PointsTransactionDO();
        t.setUid("guest");
        t.setRelatedOrderId("O-1");
        t.setType(type);
        t.setPointsChange(change);
        return t;
    }

    @Test
    void testDeduct_whenBalanceEnough_shouldUpdateBalanceAndRecordRedeem() {
        when(transactionMapper.selectByRelatedOrderId("O-1")).thenReturn(List.of());
        when(accountMapper.selectByUid("guest")).thenReturn(account(5000));
        when(accountMapper.compareAndUpdatePoint(eq("guest"), eq(5000), eq(4500), any())).thenReturn(1);

        service.deductForOrder("guest", "O-1", 500);

        ArgumentCaptor<PointsTransactionDO> captor = ArgumentCaptor.forClass(PointsTransactionDO.class);
        verify(transactionMapper).insert(captor.capture());
        assertThat(captor.getValue().getType()).isEqualTo("REDEEM");
        assertThat(captor.getValue().getPointsChange()).isEqualTo(-500);
    }

    @Test
    void testDeduct_whenAlreadyDeductedForOrder_shouldDoNothing() {
        when(transactionMapper.selectByRelatedOrderId("O-1")).thenReturn(List.of(txn("REDEEM", -500)));

        service.deductForOrder("guest", "O-1", 500);

        verify(accountMapper, never()).compareAndUpdatePoint(anyString(), anyInt(), anyInt(), any());
        verify(transactionMapper, never()).insert(any());
    }

    @Test
    void testDeduct_whenInsufficientBalance_shouldThrowConflict() {
        when(transactionMapper.selectByRelatedOrderId("O-1")).thenReturn(List.of());
        when(accountMapper.selectByUid("guest")).thenReturn(account(100));

        assertThatThrownBy(() -> service.deductForOrder("guest", "O-1", 500))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("insufficient points");
    }

    @Test
    void testRefund_whenRedeemExists_shouldGiveBackPoints() {
        when(transactionMapper.selectByRelatedOrderId("O-1")).thenReturn(List.of(txn("REDEEM", -500)));
        when(accountMapper.selectByUid("guest")).thenReturn(account(4500));
        when(accountMapper.compareAndUpdatePoint(eq("guest"), eq(4500), eq(5000), any())).thenReturn(1);

        service.refundForOrder("guest", "O-1");

        ArgumentCaptor<PointsTransactionDO> captor = ArgumentCaptor.forClass(PointsTransactionDO.class);
        verify(transactionMapper).insert(captor.capture());
        assertThat(captor.getValue().getType()).isEqualTo("REFUND");
        assertThat(captor.getValue().getPointsChange()).isEqualTo(500);
    }

    @Test
    void testRefund_whenNothingWasDeducted_shouldDoNothing() {
        when(transactionMapper.selectByRelatedOrderId("O-1")).thenReturn(List.of());

        service.refundForOrder("guest", "O-1");

        verify(transactionMapper, never()).insert(any());
    }

    @Test
    void testRefund_whenAlreadyRefunded_shouldDoNothing() {
        when(transactionMapper.selectByRelatedOrderId("O-1"))
                .thenReturn(List.of(txn("REDEEM", -500), txn("REFUND", 500)));

        service.refundForOrder("guest", "O-1");

        verify(transactionMapper, never()).insert(any());
    }
}
