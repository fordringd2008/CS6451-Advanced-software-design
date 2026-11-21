package com.hotel.loyalty.catalog.security;

import com.hotel.loyalty.catalog.client.RedemptionClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * RBAC of catalog-service, in the spirit of the monolith's SecurityIntegrationTest: admin APIs need a
 * manager, saga endpoints ({@code /internal/**}) are for other services only, and the browser UI's
 * origin is allowed through CORS.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:catalog-security-test;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class CatalogSecurityTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private RedemptionClient redemptionClient;

    private static RequestPostProcessor as(String uid, String role) {
        return jwt().jwt(j -> j.subject(uid)).authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private static final String RESERVE = "{\"oid\":\"FAKE-1\",\"quantity\":1}";

    @Test
    void testAccess_whenUnauthenticated_shouldBe401() throws Exception {
        mvc.perform(get("/api/products")).andExpect(status().isUnauthorized());
    }

    @Test
    void testAccess_whenGuestToAdminApi_shouldBe403() throws Exception {
        mvc.perform(get("/api/admin/products").with(as("guest", "GUEST"))).andExpect(status().isForbidden());
        mvc.perform(delete("/api/admin/products/P-005").with(as("guest", "GUEST"))).andExpect(status().isForbidden());
    }

    @Test
    void testAccess_whenManagerToAdminApi_shouldSucceed() throws Exception {
        mvc.perform(get("/api/admin/products").with(as("admin", "MANAGER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
    }

    @Test
    void testInternalReserve_whenCalledWithAUserToken_shouldBe403AndNotTouchStock() throws Exception {
        mvc.perform(post("/internal/products/P-006/reserve").with(as("guest", "GUEST"))
                        .contentType(MediaType.APPLICATION_JSON).content(RESERVE))
                .andExpect(status().isForbidden());
        mvc.perform(post("/internal/stock-reservations/FAKE-1/release").with(as("admin", "MANAGER")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/products/P-006").with(as("guest", "GUEST")))
                .andExpect(jsonPath("$.data.remainingStock").value(10));
    }

    @Test
    void testInternalReserve_whenCalledWithAServiceToken_shouldReserve() throws Exception {
        mvc.perform(post("/internal/products/P-005/reserve").with(as("redemption-service", "SERVICE"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"oid\":\"O-SEC-1\",\"quantity\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
        mvc.perform(post("/internal/stock-reservations/O-SEC-1/release").with(as("redemption-service", "SERVICE")))
                .andExpect(status().isOk());
    }

    @Test
    void testCors_whenPreflightFromLoginPageOrigin_shouldBeAllowed() throws Exception {
        mvc.perform(options("/api/admin/products")
                        .header("Origin", "http://localhost:8081")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:8081"));
        mvc.perform(options("/api/admin/products")
                        .header("Origin", "http://evil.example")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden());
    }
}
