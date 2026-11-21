package com.hotel.loyalty.catalog.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * Saga step "reserve stock for an order".
 *
 * @since 2.0
 */
@Data
public class StockReservationRequest {

    @NotBlank
    private String oid;

    @NotNull
    @Min(1)
    private Integer quantity;
}
