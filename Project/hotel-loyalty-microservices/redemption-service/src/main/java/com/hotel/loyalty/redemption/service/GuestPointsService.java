package com.hotel.loyalty.redemption.service;

import com.hotel.loyalty.redemption.dto.RedemptionRequest;
import com.hotel.loyalty.redemption.vo.MyPointsVO;

/**
 * Guest use cases owned by redemption-service: UC2 my points and orders (composed from
 * identity and points), and UC3 redeem a product (the saga).
 *
 * @since 2.0
 */
public interface GuestPointsService {

    MyPointsVO getMyPoints(String uid);

    String redeem(RedemptionRequest request);
}
