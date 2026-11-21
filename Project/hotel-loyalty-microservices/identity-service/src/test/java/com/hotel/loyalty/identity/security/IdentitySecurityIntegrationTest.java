package com.hotel.loyalty.identity.security;

import com.hotel.loyalty.identity.mapper.UserMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Ported from the monolith's SecurityIntegrationTest. The monolith redirected between JSP pages; here the
 * same chain of responsibility answers {@code POST /api/auth/login} with a JWT and a landing path, and the
 * RBAC rules answer 401/403 instead of redirecting to a login page.
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:identity-security-test;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
@Transactional
class IdentitySecurityIntegrationTest {

    private static final String LOGIN_URL = "/api/auth/login";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserMapper userMapper;

    private static String body(String uid, String password, String portal) {
        return "{\"uid\":\"" + uid + "\",\"password\":\"" + password + "\""
                + (portal == null ? "" : ",\"portal\":\"" + portal + "\"") + "}";
    }

    private String token(String uid, String password, String portal) throws Exception {
        String json = mvc.perform(post(LOGIN_URL).contentType(MediaType.APPLICATION_JSON).content(body(uid, password, portal)))
                .andReturn().getResponse().getContentAsString();
        return json.replaceAll(".*\"accessToken\":\"([^\"]+)\".*", "$1");
    }

    @Test
    @DisplayName("manager logs in via admin portal → token with MANAGER role, landing /api/admin/products")
    void testLogin_whenManagerOnAdminPortal_shouldLandOnAdminProducts() throws Exception {
        mvc.perform(post(LOGIN_URL).contentType(MediaType.APPLICATION_JSON).content(body("admin", "admin123", "admin")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("MANAGER"))
                .andExpect(jsonPath("$.data.landingPath").value("/api/admin/products"))
                .andExpect(jsonPath("$.data.accessToken").isNotEmpty());
    }

    @Test
    @DisplayName("guest logs in via guest portal → landing /api/guest/{uid}/my-points")
    void testLogin_whenGuestOnGuestPortal_shouldLandOnMyPoints() throws Exception {
        mvc.perform(post(LOGIN_URL).contentType(MediaType.APPLICATION_JSON).content(body("guest", "guest123", null)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.role").value("GUEST"))
                .andExpect(jsonPath("$.data.landingPath").value("/api/guest/guest/my-points"));
    }

    @Test
    @DisplayName("guest on admin portal → PortalMatch rejects with the unified error message")
    void testLogin_whenGuestOnAdminPortal_shouldRejectWithUnifiedError() throws Exception {
        mvc.perform(post(LOGIN_URL).contentType(MediaType.APPLICATION_JSON).content(body("guest", "guest123", "admin")))
                .andExpect(jsonPath("$.code").value(401))
                .andExpect(jsonPath("$.message").value("Invalid account or password"))
                .andExpect(content().string(not(containsString("accessToken"))));
    }

    @Test
    @DisplayName("manager on guest portal → PortalMatch rejects with the unified error message")
    void testLogin_whenManagerOnGuestPortal_shouldRejectWithUnifiedError() throws Exception {
        mvc.perform(post(LOGIN_URL).contentType(MediaType.APPLICATION_JSON).content(body("admin", "admin123", null)))
                .andExpect(jsonPath("$.code").value(401))
                .andExpect(jsonPath("$.message").value("Invalid account or password"));
    }

    @Test
    @DisplayName("wrong password → unified error (does not reveal whether the account exists)")
    void testLogin_whenWrongPassword_shouldShowUnifiedError() throws Exception {
        mvc.perform(post(LOGIN_URL).contentType(MediaType.APPLICATION_JSON).content(body("guest", "wrong", null)))
                .andExpect(jsonPath("$.code").value(401))
                .andExpect(jsonPath("$.message").value("Invalid account or password"));
        mvc.perform(post(LOGIN_URL).contentType(MediaType.APPLICATION_JSON).content(body("nobody", "x", null)))
                .andExpect(jsonPath("$.message").value("Invalid account or password"));
    }

    @Test
    @DisplayName("disabled user logs in → StatusCheck rejects with status error")
    void testLogin_whenAccountDisabled_shouldRejectWithStatusError() throws Exception {
        userMapper.updateStatus("guest", 1, LocalDateTime.now());

        mvc.perform(post(LOGIN_URL).contentType(MediaType.APPLICATION_JSON).content(body("guest", "guest123", null)))
                .andExpect(jsonPath("$.code").value(401))
                .andExpect(jsonPath("$.message").value("Account is not active"));
    }

    @Test
    @DisplayName("unauthenticated request → 401 (the monolith redirected to its login page)")
    void testAccess_whenUnauthenticated_shouldBe401() throws Exception {
        mvc.perform(get("/api/users/guest")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/users")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("manager token → admin API returns data")
    void testAccess_whenManagerToAdmin_shouldSucceed() throws Exception {
        String admin = token("admin", "admin123", "admin");
        mvc.perform(get("/api/admin/users").header("Authorization", "Bearer " + admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));
    }

    @Test
    @DisplayName("guest token → admin API denied by RBAC URL rule (403), other users' data denied")
    void testAccess_whenGuestToAdmin_shouldBeForbidden() throws Exception {
        String guest = token("guest", "guest123", null);
        mvc.perform(get("/api/admin/users").header("Authorization", "Bearer " + guest)).andExpect(status().isForbidden());
        mvc.perform(get("/api/users/admin").header("Authorization", "Bearer " + guest)).andExpect(status().isForbidden());
        mvc.perform(get("/api/users/guest").header("Authorization", "Bearer " + guest)).andExpect(status().isOk());
    }

    @Test
    @DisplayName("login page and its assets are public; a forged token is rejected")
    void testPublicPageAndForgedToken() throws Exception {
        mvc.perform(get("/index.html")).andExpect(status().isOk());
        mvc.perform(get("/app.js")).andExpect(status().isOk());
        mvc.perform(get("/api/users/guest").header("Authorization", "Bearer not.a.jwt")).andExpect(status().isUnauthorized());
    }
}
