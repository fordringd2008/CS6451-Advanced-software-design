package com.hotel.loyalty.identity.domain;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.ToString;

import java.time.LocalDateTime;

/**
 * User account data object, maps to table "user".
 * <p>
 * Split from the monolith's UserDO: level and current_point moved to the
 * Points service (points_account table), because they change with every
 * redemption while credentials change rarely (different lifecycles) and the
 * password needs its own security boundary.
 *
 * @since 2.0
 */
@Data
@EqualsAndHashCode(of = "id")
@ToString(exclude = "password")
public class UserDO {

    private Long id;
    /** Business key, also the login name and the JWT subject. */
    private String uid;
    private String name;
    /** BCrypt hash. */
    private String password;
    /** 0 normal / 1 inactive / 2 forbidden. */
    private Integer status;
    /** 0 guest / 1 manager. */
    private Integer role;
    private LocalDateTime registerTime;
    private LocalDateTime gmtCreate;
    private LocalDateTime gmtModified;
}
