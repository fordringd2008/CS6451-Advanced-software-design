package com.hotel.loyalty.identity.service.impl;

import com.hotel.loyalty.identity.domain.UserDO;
import com.hotel.loyalty.identity.dto.LoginRequest;
import com.hotel.loyalty.identity.mapper.UserMapper;
import com.hotel.loyalty.identity.vo.LoginResponse;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link AuthServiceImpl}: credentials, login chain and the issued token.
 */
class AuthServiceImplTest {

    private static final SecretKey KEY = new SecretKeySpec(
            "unit-test-secret-unit-test-secret-0123456789".getBytes(StandardCharsets.UTF_8), "HmacSHA256");

    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    private UserMapper userMapper;
    private AuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        userMapper = mock(UserMapper.class);
        authService = new AuthServiceImpl(userMapper, encoder,
                new NimbusJwtEncoder(new ImmutableSecret<>(KEY)), 60);
    }

    private UserDO user(String uid, int role, int status) {
        UserDO u = new UserDO();
        u.setUid(uid);
        u.setName(uid);
        u.setPassword(encoder.encode("pw"));
        u.setRole(role);
        u.setStatus(status);
        u.setRegisterTime(LocalDateTime.now());
        return u;
    }

    private LoginRequest request(String uid, String password, String portal) {
        LoginRequest r = new LoginRequest();
        r.setUid(uid);
        r.setPassword(password);
        r.setPortal(portal);
        return r;
    }

    @Test
    void testLogin_whenGuestCredentialsValid_shouldIssueTokenWithGuestRole() {
        when(userMapper.selectByUid("guest")).thenReturn(user("guest", 0, 0));

        LoginResponse response = authService.login(request("guest", "pw", null));

        Jwt jwt = NimbusJwtDecoder.withSecretKey(KEY).macAlgorithm(MacAlgorithm.HS256).build()
                .decode(response.getAccessToken());
        assertThat(jwt.getSubject()).isEqualTo("guest");
        assertThat(jwt.getClaimAsStringList("roles")).containsExactly("GUEST");
        assertThat(response.getLandingPath()).isEqualTo("/api/guest/guest/my-points");
    }

    @Test
    void testLogin_whenWrongPassword_shouldThrowBadCredentials() {
        when(userMapper.selectByUid("guest")).thenReturn(user("guest", 0, 0));

        assertThatThrownBy(() -> authService.login(request("guest", "wrong", null)))
                .isInstanceOf(BadCredentialsException.class);
    }

    @Test
    void testLogin_whenAccountInactive_shouldBeStoppedByStatusCheck() {
        when(userMapper.selectByUid("guest")).thenReturn(user("guest", 0, 1));

        assertThatThrownBy(() -> authService.login(request("guest", "pw", null)))
                .isInstanceOf(BadCredentialsException.class)
                .hasMessageContaining("not active");
    }

    @Test
    void testLogin_whenGuestUsesAdminPortal_shouldBeStoppedByPortalMatch() {
        when(userMapper.selectByUid("guest")).thenReturn(user("guest", 0, 0));

        assertThatThrownBy(() -> authService.login(request("guest", "pw", "admin")))
                .isInstanceOf(BadCredentialsException.class);
    }
}
