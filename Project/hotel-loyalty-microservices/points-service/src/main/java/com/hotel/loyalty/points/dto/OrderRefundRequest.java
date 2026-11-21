package com.hotel.loyalty.points.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * Saga compensation "refund the points of an order".
 *
 * @since 2.0
 */
@Data
public class OrderRefundRequest {

    @NotBlank
    private String oid;
}
