package com.hotel.loyalty.catalog.vo;

import lombok.Data;

import java.util.List;

/**
 * Points mall page payload (GUI: header balance + product grid).
 *
 * @since 2.1
 */
@Data
public class PointsMallVO {

    /** Guest's current points balance, from points-service. */
    private Integer currentPoint;

    /** Products available for redemption. */
    private List<ProductVO> products;
}
