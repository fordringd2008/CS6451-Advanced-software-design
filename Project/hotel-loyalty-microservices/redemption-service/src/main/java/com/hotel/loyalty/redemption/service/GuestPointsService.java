package com.hotel.loyalty.redemption.service;

import com.hotel.loyalty.redemption.dto.RedemptionRequest;
import com.hotel.loyalty.redemption.vo.AccountVO;
import com.hotel.loyalty.redemption.vo.ConfirmPaymentVO;
import com.hotel.loyalty.redemption.vo.MyPointsVO;
import com.hotel.loyalty.redemption.vo.PointsMallVO;

/**
 * Guest-facing operations. The views are composed from identity, points and
 * catalog (API composition); redemption runs the saga.
 *
 * @since 2.0
 */
public interface GuestPointsService {

    AccountVO getAccount(String uid);

    PointsMallVO getPointsMall(String uid);

    MyPointsVO getMyPoints(String uid);

    ConfirmPaymentVO getConfirmPayment(String uid, String pid);

    String redeem(RedemptionRequest request);
}
