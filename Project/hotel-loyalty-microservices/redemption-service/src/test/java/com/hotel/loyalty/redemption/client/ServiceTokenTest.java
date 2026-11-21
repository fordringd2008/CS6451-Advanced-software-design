package com.hotel.loyalty.redemption.client;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The service token must be a valid HS256 JWT with role SERVICE, and the token-relay interceptor must not
 * replace it with the end user's token on {@code /internal/**} calls.
 */
class ServiceTokenTest {

    private static final String SECRET = "hotel-loyalty-demo-secret-change-me-0123456789";

    @AfterEach
    void clear() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void testToken_shouldBeSignedWithSharedSecretAndCarryServiceRole() {
        ServiceTokenProvider provider = new ServiceTokenProvider(SECRET, "redemption-service");

        String token = provider.token();
        Jwt jwt = NimbusJwtDecoder.withSecretKey(new SecretKeySpec(SECRET.getBytes(StandardCharsets.UTF_8), "HmacSHA256"))
                .macAlgorithm(MacAlgorithm.HS256).build().decode(token);

        assertThat(jwt.getSubject()).isEqualTo("redemption-service");
        assertThat(jwt.getClaimAsStringList("roles")).containsExactly("SERVICE");
        assertThat(jwt.getExpiresAt()).isAfter(Instant.now());
        assertThat(provider.token()).isEqualTo(token);
    }

    @Test
    void testRelayInterceptor_shouldKeepExplicitTokenAndRelayUserTokenOtherwise() throws Exception {
        Jwt userJwt = Jwt.withTokenValue("user-token").header("alg", "HS256").subject("guest").build();
        SecurityContextHolder.getContext().setAuthentication(new JwtAuthenticationToken(userJwt));
        BearerTokenRelayInterceptor interceptor = new BearerTokenRelayInterceptor();

        MockClientHttpRequest internal = new MockClientHttpRequest(HttpMethod.POST, URI.create("http://points/internal/x"));
        internal.getHeaders().setBearerAuth("service-token");
        interceptor.intercept(internal, new byte[0], (req, body) -> null);
        assertThat(internal.getHeaders().getFirst(HttpHeaders.AUTHORIZATION)).isEqualTo("Bearer service-token");

        MockClientHttpRequest publicApi = new MockClientHttpRequest(HttpMethod.GET, URI.create("http://points/api/x"));
        interceptor.intercept(publicApi, new byte[0], (req, body) -> null);
        assertThat(publicApi.getHeaders().getFirst(HttpHeaders.AUTHORIZATION)).isEqualTo("Bearer user-token");
    }
}
