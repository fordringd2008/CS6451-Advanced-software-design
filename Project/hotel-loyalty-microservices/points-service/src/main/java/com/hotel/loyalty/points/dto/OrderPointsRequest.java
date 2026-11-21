package com.hotel.loyalty.points.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * Saga step "deduct points for an order".
 *
 * @since 2.0
 */
@Data
public class OrderPointsRequest {

    /** Order id; makes the step idempotent. */
    @NotBlank
    private String oid;

    @NotNull
    @Min(1)
    private Integer points;
}
