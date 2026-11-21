package com.hotel.loyalty.catalog.service.impl;

import com.hotel.loyalty.catalog.domain.ProductDO;
import com.hotel.loyalty.catalog.domain.StockReservationDO;
import com.hotel.loyalty.catalog.mapper.ProductMapper;
import com.hotel.loyalty.catalog.mapper.StockReservationMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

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
 * Unit tests for the stock saga steps in {@link StockServiceImpl}.
 */
class StockServiceImplTest {

    private ProductMapper productMapper;
    private StockReservationMapper reservationMapper;
    private StockServiceImpl service;

    @BeforeEach
    void setUp() {
        productMapper = mock(ProductMapper.class);
        reservationMapper = mock(StockReservationMapper.class);
        service = new StockServiceImpl(productMapper, reservationMapper);
    }

    private StockReservationDO reservation(String status) {
        StockReservationDO r = new StockReservationDO();
        r.setOid("O-1");
        r.setPid("P-001");
        r.setQuantity(1);
        r.setStatus(status);
        return r;
    }

    @Test
    void testReserve_whenInStock_shouldDeductAndRecordReservation() {
        when(productMapper.selectByPid("P-001")).thenReturn(new ProductDO());
        when(productMapper.deductStock(eq("P-001"), eq(1), any())).thenReturn(1);

        service.reserve("P-001", "O-1", 1);

        verify(reservationMapper).insert(any(StockReservationDO.class));
    }

    @Test
    void testReserve_whenSoldOut_shouldThrowConflict() {
        when(productMapper.selectByPid("P-001")).thenReturn(new ProductDO());
        when(productMapper.deductStock(eq("P-001"), eq(1), any())).thenReturn(0);

        assertThatThrownBy(() -> service.reserve("P-001", "O-1", 1))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("out of stock");
        verify(reservationMapper, never()).insert(any());
    }

    @Test
    void testReserve_whenAlreadyReserved_shouldDoNothing() {
        when(reservationMapper.selectByOid("O-1")).thenReturn(reservation(StockReservationDO.RESERVED));

        service.reserve("P-001", "O-1", 1);

        verify(productMapper, never()).deductStock(anyString(), anyInt(), any());
    }

    @Test
    void testRelease_whenReserved_shouldRestoreStock() {
        when(reservationMapper.selectByOid("O-1")).thenReturn(reservation(StockReservationDO.RESERVED));
        when(reservationMapper.markReleased(eq("O-1"), any())).thenReturn(1);

        service.release("O-1");

        verify(productMapper).restoreStock(eq("P-001"), eq(1), any());
    }

    @Test
    void testRelease_whenAlreadyReleased_shouldNotRestoreTwice() {
        when(reservationMapper.selectByOid("O-1")).thenReturn(reservation(StockReservationDO.RELEASED));
        when(reservationMapper.markReleased(eq("O-1"), any())).thenReturn(0);

        service.release("O-1");

        verify(productMapper, never()).restoreStock(anyString(), anyInt(), any());
    }
}
