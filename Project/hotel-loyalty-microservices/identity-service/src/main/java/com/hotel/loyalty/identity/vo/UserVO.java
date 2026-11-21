package com.hotel.loyalty.identity.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * Public view of a user account (never includes the password).
 * This is the "published language" other services read from Identity.
 *
 * @since 2.0
 */
@Data
public class UserVO {

    private String uid;
    private String name;
    private Integer role;
    private String roleLabel;
    private Integer status;
    private String statusLabel;
    private LocalDateTime registerTime;
}
