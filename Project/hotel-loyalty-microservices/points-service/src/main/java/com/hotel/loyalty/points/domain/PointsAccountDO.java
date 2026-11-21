package com.hotel.loyalty.points.domain;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * Points account, maps to table points_account.
 * <p>
 * Holds the two columns split out of the monolith's "user" table
 * (level, current_point); the user is referenced by uid only.
 *
 * @since 2.0
 */
@Data
@EqualsAndHashCode(of = "id")
public class PointsAccountDO {

    private Long id;
    /** Owner's uid (business key in identity-service, no foreign key). */
    private String uid;
    /** Membership level 1..5. */
    private Integer level;
    private Integer currentPoint;
    private LocalDateTime gmtCreate;
    private LocalDateTime gmtModified;
}
