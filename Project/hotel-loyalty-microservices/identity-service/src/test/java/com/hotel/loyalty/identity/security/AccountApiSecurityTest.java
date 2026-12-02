package com.hotel.loyalty.identity.security;

import com.hotel.loyalty.identity.service.AccountService;
import com.hotel.loyalty.identity.vo.AccountVO;
import com.hotel.loyalty.identity.vo.MemberVO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Access rules of the endpoints moved to identity-service: only the owning guest may read
 * their account (UC1), and only a manager may verify a member (UC5 step 1).
 */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:identity-account-api-test;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class AccountApiSecurityTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private AccountService accountService;

    private static RequestPostProcessor as(String uid, String role) {
        return jwt().jwt(j -> j.subject(uid)).authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Test
    void testGuestAccount_whenOwner_shouldReturnData() throws Exception {
        AccountVO vo = new AccountVO();
        vo.setUid("guest");
        vo.setLevelLabel("L2");
        when(accountService.getAccount("guest")).thenReturn(vo);

        mvc.perform(get("/api/guest/guest/account").with(as("guest", "GUEST")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.uid").value("guest"))
                .andExpect(jsonPath("$.data.levelLabel").value("L2"));
    }

    @Test
    void testGuestAccount_whenOtherGuestManagerOrAnonymous_shouldBeRejected() throws Exception {
        mvc.perform(get("/api/guest/admin/account").with(as("guest", "GUEST"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/guest/guest/account").with(as("admin", "MANAGER"))).andExpect(status().isForbidden());
        mvc.perform(get("/api/guest/guest/account")).andExpect(status().isUnauthorized());
        verify(accountService, never()).getAccount(any());
    }

    @Test
    void testVerifyMember_whenManager_shouldReturnMember() throws Exception {
        MemberVO vo = new MemberVO();
        vo.setUid("guest");
        vo.setStatus(0);
        vo.setCurrentPoint(5000);
        when(accountService.verifyMember("guest")).thenReturn(vo);

        mvc.perform(get("/api/admin/members/guest").with(as("admin", "MANAGER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.currentPoint").value(5000));
    }

    @Test
    void testVerifyMember_whenGuest_shouldBeForbidden() throws Exception {
        mvc.perform(get("/api/admin/members/guest").with(as("guest", "GUEST"))).andExpect(status().isForbidden());
        verify(accountService, never()).verifyMember(any());
    }

    @Test
    void testVerifyMember_whenUserNotFound_shouldBe400() throws Exception {
        when(accountService.verifyMember("ghost")).thenThrow(new IllegalArgumentException("user not found: ghost"));

        mvc.perform(get("/api/admin/members/ghost").with(as("admin", "MANAGER")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("user not found: ghost"));
    }
}
