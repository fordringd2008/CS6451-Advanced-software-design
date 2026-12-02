package com.hotel.loyalty.catalog.service.impl;

import com.hotel.loyalty.catalog.client.PointsAccountDTO;
import com.hotel.loyalty.catalog.client.PointsClient;
import com.hotel.loyalty.catalog.client.RedemptionClient;
import com.hotel.loyalty.catalog.common.DownstreamServiceException;
import com.hotel.loyalty.catalog.domain.ProductDO;
import com.hotel.loyalty.catalog.mapper.ProductMapper;
import com.hotel.loyalty.catalog.vo.ConfirmPaymentVO;
import com.hotel.loyalty.catalog.vo.PaymentMethodVO;
import com.hotel.loyalty.catalog.vo.PointsMallVO;
import com.hotel.loyalty.catalog.vo.ProductVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link GuestCatalogServiceImpl}: the UC3 points mall and confirm-payment pages,
 * moved from redemption-service. Product data is local; balance and payment methods are remote.
 */
class GuestCatalogServiceImplTest {

    private ProductMapper productMapper;
    private PointsClient pointsClient;
    private RedemptionClient redemptionClient;
    private GuestCatalogServiceImpl service;

    @BeforeEach
    void setUp() {
        productMapper = mock(ProductMapper.class);
        pointsClient = mock(PointsClient.class);
        redemptionClient = mock(RedemptionClient.class);
        service = new GuestCatalogServiceImpl(productMapper, pointsClient, redemptionClient);

        PointsAccountDTO account = new PointsAccountDTO();
        account.setUid("guest");
        account.setCurrentPoint(5000);
        when(pointsClient.getAccount("guest")).thenReturn(account);
    }

    private static ProductDO product(String pid, String name, int total, int min) {
        ProductDO p = new ProductDO();
        p.setPid(pid);
        p.setName(name);
        p.setImageUrl("/img/" + pid + ".png");
        p.setTotalPointsRequired(total);
        p.setMinPointsRequired(min);
        p.setTotalStock(10);
        p.setRemainingStock(5);
        return p;
    }

    @Test
    void testGetPointsMall_shouldReturnLocalProductsAndRemoteBalance() {
        when(productMapper.selectAvailable()).thenReturn(List.of(product("P-001", "Breakfast Buffet Voucher", 800, 400)));

        PointsMallVO vo = service.getPointsMall("guest");

        assertThat(vo.getCurrentPoint()).isEqualTo(5000);
        assertThat(vo.getProducts()).singleElement().satisfies(p -> {
            assertThat(p.getPid()).isEqualTo("P-001");
            assertThat(p.getTotalPointsRequired()).isEqualTo(800);
        });
    }

    @Test
    void testGetPointsMall_whenNoPointsAccount_shouldThrow() {
        when(productMapper.selectAvailable()).thenReturn(List.of());
        when(pointsClient.getAccount("nobody")).thenThrow(new IllegalArgumentException("points account not found: nobody"));

        assertThatThrownBy(() -> service.getPointsMall("nobody"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("not found");
    }

    @Test
    void testGetConfirmPayment_shouldCombineProductBalanceAndPaymentMethods() {
        when(productMapper.selectByPid("P-004")).thenReturn(product("P-004", "Spa Day Pass", 3000, 1000));
        PaymentMethodVO pm = new PaymentMethodVO();
        pm.setPmid("PM-1");
        pm.setName("Points Only");
        when(redemptionClient.listPaymentMethods()).thenReturn(List.of(pm));

        ConfirmPaymentVO vo = service.getConfirmPayment("guest", "P-004");

        assertThat(vo.getName()).isEqualTo("Spa Day Pass");
        assertThat(vo.getMinPointsRequired()).isEqualTo(1000);
        assertThat(vo.getAvailableBalance()).isEqualTo(5000);
        assertThat(vo.getPaymentMethods()).extracting(PaymentMethodVO::getPmid).containsExactly("PM-1");
    }

    @Test
    void testGetConfirmPayment_whenProductNotFound_shouldThrowWithoutRemoteCalls() {
        when(productMapper.selectByPid("P-404")).thenReturn(null);

        assertThatThrownBy(() -> service.getConfirmPayment("guest", "P-404"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("product not found");
        verify(pointsClient, never()).getAccount("guest");
        verify(redemptionClient, never()).listPaymentMethods();
    }

    @Test
    void testGetConfirmPayment_whenRedemptionServiceDown_shouldReportDownstreamFailure() {
        when(productMapper.selectByPid("P-004")).thenReturn(product("P-004", "Spa Day Pass", 3000, 1000));
        when(redemptionClient.listPaymentMethods()).thenThrow(new DownstreamServiceException("redemption-service is unavailable"));

        assertThatThrownBy(() -> service.getConfirmPayment("guest", "P-004"))
                .isInstanceOf(DownstreamServiceException.class);
    }
}
