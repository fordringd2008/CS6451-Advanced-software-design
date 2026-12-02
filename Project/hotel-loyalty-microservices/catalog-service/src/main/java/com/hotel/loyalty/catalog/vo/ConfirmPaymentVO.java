package com.hotel.loyalty.catalog.vo;

import lombok.Data;

import java.util.List;

/**
 * Confirm-payment page payload (GUI: product + payment info + method radios).
 *
 * @since 2.1
 */
@Data
public class ConfirmPaymentVO {

    /** Product being redeemed. */
    private String pid;

    /** Product display name. */
    private String name;

    /** Product image URL. */
    private String imageUrl;

    /** Full points price (GUI: "Total Points Required: 800 pts"). */
    private Integer totalPointsRequired;

    /** Minimum points (GUI: "Min Points Required: 400 pts"). */
    private Integer minPointsRequired;

    /** Guest's available balance, from points-service. */
    private Integer availableBalance;

    /** Selectable payment methods, from redemption-service. */
    private List<PaymentMethodVO> paymentMethods;
}
