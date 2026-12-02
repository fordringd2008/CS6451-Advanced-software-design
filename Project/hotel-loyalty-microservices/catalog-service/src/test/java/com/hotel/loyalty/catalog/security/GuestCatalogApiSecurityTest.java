package com.hotel.loyalty.catalog.security;

import com.hotel.loyalty.catalog.service.GuestCatalogService;
import com.hotel.loyalty.catalog.vo.ConfirmPaymentVO;
import com.hotel.loyalty.catalog.vo.PointsMallVO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Access rules of the UC3 guest pages moved to catalog-service: only the owning guest may load
 * them; managers and anonymous callers are rejected.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:catalog-guest-api-test;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class GuestCatalogApiSecurityTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private GuestCatalogService guestCatalogService;

    private static RequestPostProcessor as(String uid, String role) {
        return jwt().jwt(j -> j.subject(uid)).authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Test
    void testPointsMall_whenOwner_shouldReturnData() throws Exception {
        PointsMallVO vo = new PointsMallVO();
        vo.setCurrentPoint(5000);
        vo.setProducts(List.of());
        when(guestCatalogService.getPointsMall("guest")).thenReturn(vo);

        mvc.perform(get("/api/guest/guest/points-mall").with(as("guest", "GUEST")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.currentPoint").value(5000));
    }

    @Test
    void testConfirmPayment_whenOwner_shouldReturnData() throws Exception {
        ConfirmPaymentVO vo = new ConfirmPaymentVO();
        vo.setPid("P-004");
        vo.setAvailableBalance(5000);
        when(guestCatalogService.getConfirmPayment("guest", "P-004")).thenReturn(vo);

        mvc.perform(get("/api/guest/guest/confirm-payment/P-004").with(as("guest", "GUEST")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pid").value("P-004"))
                .andExpect(jsonPath("$.data.availableBalance").value(5000));
    }

    @Test
    void testGuestPages_whenOtherGuest_shouldBeForbidden() throws Exception {
        mvc.perform(get("/api/guest/admin/points-mall").with(as("guest", "GUEST"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/guest/admin/confirm-payment/P-004").with(as("guest", "GUEST"))).andExpect(status().isForbidden());
        verify(guestCatalogService, never()).getPointsMall(any());
        verify(guestCatalogService, never()).getConfirmPayment(any(), any());
    }

    @Test
    void testGuestPages_whenManagerOrAnonymous_shouldBeRejected() throws Exception {
        mvc.perform(get("/api/guest/admin/points-mall").with(as("admin", "MANAGER"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/guest/guest/points-mall")).andExpect(status().isUnauthorized());
    }

    @Test
    void testConfirmPayment_whenProductNotFound_shouldBe400() throws Exception {
        when(guestCatalogService.getConfirmPayment("guest", "P-404"))
                .thenThrow(new IllegalArgumentException("product not found: P-404"));

        mvc.perform(get("/api/guest/guest/confirm-payment/P-404").with(as("guest", "GUEST")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("product not found: P-404"));
    }
}
