package com.hotel.loyalty.redemption.domain;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Redemption order, maps to table "order" (one order = one product).
 * <p>
 * New in 2.0: {@code productName} is a snapshot taken when the order is
 * created, so order history no longer has to read the product table
 * (which now belongs to catalog-service).
 *
 * @since 1.0
 */
@Data
@EqualsAndHashCode(of = "id")
public class OrderDO {

    private Long id;
    private String oid;
    private String uid;
    private String pid;
    /** Product name at the time of redemption (snapshot). */
    private String productName;
    private String pmid;
    private Integer pointsUsed;
    private BigDecimal cashUsed;
    private BigDecimal voucherUsed;
    /** 1 pending / 2 paid / 3 completed / 5 cancelled. */
    private Integer status;
    private LocalDateTime gmtCreate;
    private LocalDateTime gmtModified;
}
