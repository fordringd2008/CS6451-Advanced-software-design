package com.hotel.loyalty.redemption.client;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * User account as published by identity-service (GET /api/users/{uid}).
 *
 * @since 2.0
 */
@Data
public class IdentityUserDTO {

    private String uid;
    private String name;
    private Integer role;
    private String roleLabel;
    private Integer status;
    private String statusLabel;
    private LocalDateTime registerTime;
}
