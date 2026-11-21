package com.hotel.loyalty.redemption.client;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Component;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Issues this service's own short-lived JWT (role {@code SERVICE}) for calls to other services'
 * {@code /internal/**} endpoints.
 * <p>
 * Internal endpoints (saga steps, compensations, cross-service counts) must not be reachable with an
 * end user's token: a guest could otherwise refund the points of a paid order or reserve stock for
 * made-up orders. Public {@code /api/**} calls keep relaying the user's token so the callee still
 * authorises the real user.
 *
 * @since 2.1
 */
@Component
public class ServiceTokenProvider {

    /** Role the receiving services require on {@code /internal/**}. */
    public static final String SERVICE_ROLE = "SERVICE";

    private static final Duration TTL = Duration.ofMinutes(5);
    private static final Duration REFRESH_MARGIN = Duration.ofSeconds(60);

    private final JwtEncoder encoder;
    private final String serviceName;
    private String cachedToken;
    private Instant cachedExpiry = Instant.EPOCH;

    public ServiceTokenProvider(@Value("${loyalty.jwt.secret}") String secret,
                                @Value("${spring.application.name}") String serviceName) {
        SecretKeySpec key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        this.encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        this.serviceName = serviceName;
    }

    /** Returns a valid service token, minting a new one shortly before the cached one expires. */
    public synchronized String token() {
        Instant now = Instant.now();
        if (cachedToken == null || now.isAfter(cachedExpiry.minus(REFRESH_MARGIN))) {
            Instant expiry = now.plus(TTL);
            JwtClaimsSet claims = JwtClaimsSet.builder()
                    .issuer(serviceName)
                    .subject(serviceName)
                    .issuedAt(now)
                    .expiresAt(expiry)
                    .claim("roles", List.of(SERVICE_ROLE))
                    .build();
            JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
            cachedToken = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
            cachedExpiry = expiry;
        }
        return cachedToken;
    }
}
