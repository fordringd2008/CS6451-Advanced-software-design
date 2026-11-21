package com.hotel.loyalty.redemption.client;

import lombok.Data;

/**
 * Points balance as published by points-service (GET /api/points/{uid}/account).
 *
 * @since 2.0
 */
@Data
public class PointsAccountDTO {

    private String uid;
    private Integer level;
    private String levelLabel;
    private Integer currentPoint;
}
