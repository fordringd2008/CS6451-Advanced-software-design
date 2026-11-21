package com.hotel.loyalty.identity.service.impl;

import com.hotel.loyalty.identity.domain.UserDO;
import com.hotel.loyalty.identity.dto.LoginRequest;
import com.hotel.loyalty.identity.enums.UserRoleEnum;
import com.hotel.loyalty.identity.mapper.UserMapper;
import com.hotel.loyalty.identity.security.LandingPathHandler;
import com.hotel.loyalty.identity.security.LoginContext;
import com.hotel.loyalty.identity.security.LoginLogHandler;
import com.hotel.loyalty.identity.security.LoginPostHandler;
import com.hotel.loyalty.identity.security.PortalMatchHandler;
import com.hotel.loyalty.identity.security.StatusCheckHandler;
import com.hotel.loyalty.identity.service.AuthService;
import com.hotel.loyalty.identity.vo.LoginResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Login implementation.
 * <p>
 * Credentials are checked first; then the same chain of responsibility as the
 * monolith runs (status check → portal match → login log → landing path).
 * On success a signed HS256 JWT is issued; the other three services validate
 * it with the shared secret, so no session is shared between services.
 *
 * @since 2.0
 */
@Service
public class AuthServiceImpl implements AuthService {

    /** Same message for unknown user and wrong password (no account enumeration). */
    private static final String INVALID_CREDENTIALS = "Invalid account or password";
    private static final String TOKEN_TYPE = "Bearer";
    private static final String ISSUER = "hotel-loyalty-identity";

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final long ttlMinutes;

    public AuthServiceImpl(UserMapper userMapper, PasswordEncoder passwordEncoder, JwtEncoder jwtEncoder,
                           @Value("${loyalty.jwt.ttl-minutes:120}") long ttlMinutes) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtEncoder = jwtEncoder;
        this.ttlMinutes = ttlMinutes;
    }

    @Override
    public LoginResponse login(LoginRequest request) {
        UserDO user = userMapper.selectByUid(request.getUid());
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BadCredentialsException(INVALID_CREDENTIALS);
        }

        LoginContext ctx = new LoginContext(user.getUid(), user.getRole(), user.getStatus(), request.getPortal());
        if (!buildChain().handle(ctx)) {
            throw new BadCredentialsException(ctx.getErrorMessage());
        }

        String roleName = UserRoleEnum.MANAGER.getCode().equals(user.getRole()) ? "MANAGER" : "GUEST";
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(ISSUER)
                .subject(user.getUid())
                .issuedAt(now)
                .expiresAt(now.plus(ttlMinutes, ChronoUnit.MINUTES))
                .claim("roles", List.of(roleName))
                .claim("name", user.getName())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();

        LoginResponse response = new LoginResponse();
        response.setAccessToken(token);
        response.setTokenType(TOKEN_TYPE);
        response.setExpiresIn(ttlMinutes * 60);
        response.setUid(user.getUid());
        response.setRole(roleName);
        response.setLandingPath(ctx.getRedirectUrl());
        return response;
    }

    /** Builds the login chain: status → portal → log → landing path. */
    private LoginPostHandler buildChain() {
        StatusCheckHandler head = new StatusCheckHandler();
        head.linkWith(new PortalMatchHandler())
            .linkWith(new LoginLogHandler())
            .linkWith(new LandingPathHandler());
        return head;
    }
}
