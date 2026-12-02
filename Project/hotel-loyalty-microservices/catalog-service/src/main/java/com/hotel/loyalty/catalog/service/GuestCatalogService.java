package com.hotel.loyalty.catalog.service;

import com.hotel.loyalty.catalog.vo.ConfirmPaymentVO;
import com.hotel.loyalty.catalog.vo.PointsMallVO;

/**
 * Guest pages built around the product catalog (UC3 browse points mall, UC3 confirm payment).
 * Service Cutter assigns both use cases to Catalog because most of the data they read is product data.
 *
 * @since 2.1
 */
public interface GuestCatalogService {

    /**
     * UC3: products in stock plus the guest's balance.
     *
     * @param uid guest business key
     * @return points mall page payload
     */
    PointsMallVO getPointsMall(String uid);

    /**
     * UC3: product price, the guest's balance and the payment methods for checkout.
     *
     * @param uid guest business key
     * @param pid product business key
     * @return confirm-payment page payload
     * @throws IllegalArgumentException if the product does not exist
     */
    ConfirmPaymentVO getConfirmPayment(String uid, String pid);
}
