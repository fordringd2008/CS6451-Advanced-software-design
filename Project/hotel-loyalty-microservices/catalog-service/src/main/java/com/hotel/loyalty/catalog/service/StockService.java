package com.hotel.loyalty.catalog.service;

/**
 * Stock steps of the redemption saga.
 *
 * @since 2.0
 */
public interface StockService {

    /** Takes stock for an order. Idempotent per order. Throws 409 when sold out. */
    void reserve(String pid, String oid, int quantity);

    /** Compensation: gives the order's stock back. Idempotent; no-op if nothing was reserved. */
    void release(String oid);
}
