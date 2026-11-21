package com.hotel.loyalty.catalog.service.impl;

import com.hotel.loyalty.catalog.client.RedemptionClient;
import com.hotel.loyalty.catalog.common.DownstreamServiceException;
import com.hotel.loyalty.catalog.domain.ProductDO;
import com.hotel.loyalty.catalog.dto.ProductCreateDTO;
import com.hotel.loyalty.catalog.dto.ProductUpdateDTO;
import com.hotel.loyalty.catalog.mapper.ProductMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link ProductManagementServiceImpl} (UC6), ported from the monolith. The active-order
 * check that used to read the order table now goes to redemption-service through {@link RedemptionClient}.
 */
class ProductManagementServiceImplTest {

    private ProductMapper productMapper;
    private RedemptionClient redemptionClient;
    private ProductManagementServiceImpl service;

    @BeforeEach
    void setUp() {
        productMapper = mock(ProductMapper.class);
        redemptionClient = mock(RedemptionClient.class);
        service = new ProductManagementServiceImpl(productMapper, redemptionClient);
    }

    private ProductCreateDTO createDto(int total, int min, int stock) {
        ProductCreateDTO dto = new ProductCreateDTO();
        dto.setName("Mug");
        dto.setImageUrl("https://images.example.com/mug.jpg");
        dto.setTotalPointsRequired(total);
        dto.setMinPointsRequired(min);
        dto.setTotalStock(stock);
        return dto;
    }

    private ProductDO existing(String pid) {
        ProductDO p = new ProductDO();
        p.setPid(pid);
        p.setName("existing");
        return p;
    }

    @Test
    void testCreateProduct_whenValid_shouldSetRemainingStockEqualToTotalStock() {
        String pid = service.createProduct(createDto(300, 100, 7));

        ArgumentCaptor<ProductDO> captor = ArgumentCaptor.forClass(ProductDO.class);
        verify(productMapper).insert(captor.capture());
        assertThat(pid).startsWith("P-");
        assertThat(captor.getValue().getRemainingStock()).isEqualTo(7);
        assertThat(captor.getValue().getTotalStock()).isEqualTo(7);
    }

    @Test
    void testCreateProduct_whenMinPointsExceedsTotalPoints_shouldThrow() {
        assertThatThrownBy(() -> service.createProduct(createDto(100, 200, 5)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("cannot exceed total points required");
        verify(productMapper, never()).insert(any());
    }

    @Test
    void testUpdateProduct_whenRemainingStockExceedsTotalStock_shouldThrow() {
        ProductUpdateDTO dto = new ProductUpdateDTO();
        dto.setPid("P-001");
        dto.setName("x");
        dto.setImageUrl("https://x");
        dto.setTotalPointsRequired(100);
        dto.setMinPointsRequired(50);
        dto.setTotalStock(5);
        dto.setRemainingStock(6);

        assertThatThrownBy(() -> service.updateProduct(dto))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("cannot exceed total stock");
        verify(productMapper, never()).updateByPid(any());
    }

    @Test
    void testDeleteProduct_whenActiveOrdersExist_shouldThrow() {
        when(productMapper.selectByPid("P-001")).thenReturn(existing("P-001"));
        when(redemptionClient.countActiveOrders("P-001")).thenReturn(2);

        assertThatThrownBy(() -> service.deleteProduct("P-001"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("2 active order(s)");
        verify(productMapper, never()).deleteByPid(anyString());
    }

    @Test
    void testDeleteProduct_whenNoActiveOrders_shouldDelete() {
        when(productMapper.selectByPid("P-005")).thenReturn(existing("P-005"));
        when(redemptionClient.countActiveOrders("P-005")).thenReturn(0);

        service.deleteProduct("P-005");

        verify(productMapper).deleteByPid("P-005");
    }

    @Test
    void testDeleteProduct_whenRedemptionServiceDown_shouldNotDelete() {
        when(productMapper.selectByPid("P-005")).thenReturn(existing("P-005"));
        when(redemptionClient.countActiveOrders("P-005"))
                .thenThrow(new DownstreamServiceException("redemption-service is unavailable"));

        assertThatThrownBy(() -> service.deleteProduct("P-005")).isInstanceOf(DownstreamServiceException.class);
        verify(productMapper, never()).deleteByPid(anyString());
    }

    @Test
    void testGetProductByPid_whenNotFound_shouldThrow() {
        assertThatThrownBy(() -> service.getProductByPid("P-404"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("product not found");
    }
}
