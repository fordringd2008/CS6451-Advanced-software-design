package com.hotel.loyalty.identity.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * Login request body.
 *
 * @since 2.0
 */
@Data
public class LoginRequest {

    @NotBlank(message = "uid must not be blank")
    private String uid;

    @NotBlank(message = "password must not be blank")
    private String password;

    /** "admin" for the manager portal; anything else (or empty) is the guest portal. */
    private String portal;
}
