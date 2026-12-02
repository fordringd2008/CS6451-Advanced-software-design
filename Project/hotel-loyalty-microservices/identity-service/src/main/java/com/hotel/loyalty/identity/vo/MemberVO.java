package com.hotel.loyalty.identity.vo;

import lombok.Data;

/**
 * Member summary for the admin points-adjustment page (UC5 step 1, verify member).
 * Never includes the password.
 *
 * @since 2.1
 */
@Data
public class MemberVO {

    /** User business key. */
    private String uid;

    /** User display name. */
    private String name;

    /** Account status: 0 Normal, 1 Inactive, 2 Forbidden. */
    private Integer status;

    /** Membership level: 1-5 (L1..L5), from points-service. */
    private Integer level;

    /** Current points balance, from points-service. */
    private Integer currentPoint;
}
