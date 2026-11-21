package com.hotel.loyalty.identity.vo;

import lombok.Data;

/**
 * Successful login: a bearer token plus who the user is.
 *
 * @since 2.0
 */
@Data
public class LoginResponse {

    private String accessToken;
    private String tokenType;
    /** Seconds until the token expires. */
    private Long expiresIn;
    private String uid;
    /** "GUEST" or "MANAGER". */
    private String role;
    /** First REST endpoint for this user (from the login chain). */
    private String landingPath;
}
