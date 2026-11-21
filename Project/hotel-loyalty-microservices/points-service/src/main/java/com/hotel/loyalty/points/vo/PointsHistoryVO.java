package com.hotel.loyalty.points.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * One points transaction (EARN, REDEEM or REFUND).
 *
 * @since 2.0
 */
@Data
public class PointsHistoryVO {

    private String ptid;
    private String type;
    private Integer pointsChange;
    private String relatedOrderId;
    private LocalDateTime gmtCreate;
}
