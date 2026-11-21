package com.hotel.loyalty.redemption.security;

import com.hotel.loyalty.redemption.service.GuestPointsService;
import com.hotel.loyalty.redemption.vo.AccountVO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Guest API access rules (ported from the monolith's GuestJspControllerTest / SecurityIntegrationTest):
 * only the owning guest may read or redeem, managers are kept out of the guest API, and the
 * {@code /internal/**} order count is for catalog-service only.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:redemption-security-test;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class RedemptionSecurityTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private GuestPointsService guestPointsService;

    private static RequestPostProcessor as(String uid, String role) {
        return jwt().jwt(j -> j.subject(uid)).authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private static final String REDEEM_AS_ADMIN =
            "{\"uid\":\"admin\",\"pid\":\"P-001\",\"pmid\":\"PM-1\",\"pointsUsed\":500}";

    @Test
    void testAccount_whenOwnerMatches_shouldReturnData() throws Exception {
        AccountVO vo = new AccountVO();
        vo.setUid("guest");
        when(guestPointsService.getAccount("guest")).thenReturn(vo);

        mvc.perform(get("/api/guest/guest/account").with(as("guest", "GUEST")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.uid").value("guest"));
    }

    @Test
    void testGuestApi_whenUidMismatch_shouldBeForbidden() throws Exception {
        mvc.perform(get("/api/guest/admin/points-mall").with(as("guest", "GUEST"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/guest/admin/my-points").with(as("guest", "GUEST"))).andExpect(status().isForbidden());
        mvc.perform(post("/api/guest/redemptions").with(as("guest", "GUEST"))
                        .contentType(MediaType.APPLICATION_JSON).content(REDEEM_AS_ADMIN))
                .andExpect(status().isForbidden());
        verify(guestPointsService, never()).redeem(any());
    }

    @Test
    void testGuestApi_whenManagerOrAnonymous_shouldBeRejected() throws Exception {
        mvc.perform(get("/api/guest/admin/account").with(as("admin", "MANAGER"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/guest/guest/account")).andExpect(status().isUnauthorized());
    }

    @Test
    void testRedeem_whenFormValidationFails_shouldBe400() throws Exception {
        mvc.perform(post("/api/guest/redemptions").with(as("guest", "GUEST"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"uid\":\"guest\",\"pid\":\"P-001\",\"pmid\":\"PM-1\"}"))
                .andExpect(status().isBadRequest());
        verify(guestPointsService, never()).redeem(any());
    }

    @Test
    void testInternalActiveCount_whenUserToken_shouldBeForbidden_serviceTokenAllowed() throws Exception {
        mvc.perform(get("/internal/orders/active-count").param("pid", "P-001").with(as("admin", "MANAGER")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/internal/orders/active-count").param("pid", "P-001").with(as("catalog-service", "SERVICE")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").value(0));
    }
}
