package com.hotel.loyalty.identity.client;

import lombok.Data;

/**
 * Points balance as published by points-service (GET /api/points/{uid}/account).
 *
 * @since 2.1
 */
@Data
public class PointsAccountDTO {

    private String uid;
    private Integer level;
    private String levelLabel;
    private Integer currentPoint;
}
