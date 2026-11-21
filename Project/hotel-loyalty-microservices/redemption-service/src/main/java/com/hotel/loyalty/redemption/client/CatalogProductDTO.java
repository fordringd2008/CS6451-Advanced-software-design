package com.hotel.loyalty.redemption.client;

import lombok.Data;

/**
 * Product detail as published by catalog-service (GET /api/products/{pid}).
 *
 * @since 2.0
 */
@Data
public class CatalogProductDTO {

    private String pid;
    private String name;
    private String imageUrl;
    private Integer totalPointsRequired;
    private Integer minPointsRequired;
    private Integer remainingStock;
    private Integer totalStock;
}
