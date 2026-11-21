package com.hotel.loyalty.points.vo;

import lombok.Data;

/**
 * Points balance and level of one user (published language for other services).
 *
 * @since 2.0
 */
@Data
public class PointsAccountVO {

    private String uid;
    private Integer level;
    private String levelLabel;
    private Integer currentPoint;
}
