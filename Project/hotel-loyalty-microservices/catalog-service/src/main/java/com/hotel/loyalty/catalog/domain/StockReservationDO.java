package com.hotel.loyalty.catalog.domain;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * Stock held for one order, maps to table stock_reservation.
 * Makes the saga steps "reserve" and "release" idempotent per order.
 *
 * @since 2.0
 */
@Data
@EqualsAndHashCode(of = "id")
public class StockReservationDO {

    public static final String RESERVED = "RESERVED";
    public static final String RELEASED = "RELEASED";

    private Long id;
    private String oid;
    private String pid;
    private Integer quantity;
    /** RESERVED or RELEASED. */
    private String status;
    private LocalDateTime gmtCreate;
    private LocalDateTime gmtModified;
}
