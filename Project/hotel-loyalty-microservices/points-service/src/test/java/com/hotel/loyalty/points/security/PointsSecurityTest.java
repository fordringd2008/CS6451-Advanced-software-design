package com.hotel.loyalty.points.security;

import com.hotel.loyalty.points.client.IdentityClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * RBAC of points-service. Regression test for the saga endpoints: with only the end user's token a guest
 * could previously call {@code /internal/points/{uid}/refund} for a PAID order and get the points back.
 */
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:points-security-test;DB_CLOSE_DELAY=-1",
        "spring.artemis.embedded.persistent=false"
})
@AutoConfigureMockMvc
@DirtiesContext
class PointsSecurityTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private IdentityClient identityClient;

    private static RequestPostProcessor as(String uid, String role) {
        return jwt().jwt(j -> j.subject(uid)).authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Test
    void testAccount_whenOwnerOrManager_shouldSucceed_otherGuestForbidden() throws Exception {
        mvc.perform(get("/api/points/guest/account").with(as("guest", "GUEST"))).andExpect(status().isOk());
        mvc.perform(get("/api/points/guest/account").with(as("admin", "MANAGER"))).andExpect(status().isOk());
        mvc.perform(get("/api/points/admin/account").with(as("guest", "GUEST"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/points/guest/account")).andExpect(status().isUnauthorized());
    }

    @Test
    void testAdminApis_whenGuest_shouldBeForbidden() throws Exception {
        mvc.perform(get("/api/admin/rules").with(as("guest", "GUEST"))).andExpect(status().isForbidden());
        mvc.perform(post("/api/admin/points/adjustment").with(as("guest", "GUEST"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"uid\":\"guest\",\"points\":100}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void testInternalDeductAndRefund_whenUserToken_shouldBeForbidden() throws Exception {
        mvc.perform(post("/internal/points/guest/refund").with(as("guest", "GUEST"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"oid\":\"O-PAID\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(post("/internal/points/guest/deduct").with(as("admin", "MANAGER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"oid\":\"O-X\",\"points\":10}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void testInternalDeductThenRefund_whenServiceToken_shouldMovePointsBothWays() throws Exception {
        RequestPostProcessor service = as("redemption-service", "SERVICE");
        mvc.perform(post("/internal/points/guest/deduct").with(service)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"oid\":\"O-SVC-1\",\"points\":500}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/points/guest/account").with(as("guest", "GUEST")))
                .andExpect(jsonPath("$.data.currentPoint").value(4500));
        mvc.perform(post("/internal/points/guest/refund").with(service)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"oid\":\"O-SVC-1\"}"))
                .andExpect(status().isOk());
        mvc.perform(get("/api/points/guest/account").with(as("guest", "GUEST")))
                .andExpect(jsonPath("$.data.currentPoint").value(5000));
    }
}
