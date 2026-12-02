package com.hotel.loyalty.redemption.service.impl;

import com.hotel.loyalty.redemption.client.IdentityClient;
import com.hotel.loyalty.redemption.client.IdentityUserDTO;
import com.hotel.loyalty.redemption.client.PointsAccountDTO;
import com.hotel.loyalty.redemption.client.PointsClient;
import com.hotel.loyalty.redemption.domain.OrderDO;
import com.hotel.loyalty.redemption.dto.RedemptionRequest;
import com.hotel.loyalty.redemption.enums.OrderStatusEnum;
import com.hotel.loyalty.redemption.saga.RedemptionSaga;
import com.hotel.loyalty.redemption.service.GuestPointsService;
import com.hotel.loyalty.redemption.service.OrderService;
import com.hotel.loyalty.redemption.vo.MyPointsVO;
import com.hotel.loyalty.redemption.vo.RedemptionRecordVO;
import org.springframework.stereotype.Service;

/**
 * UC2 my points and orders (API composition: user from identity, balance and history from
 * points, orders from this service) and UC3 redeem (delegated to the saga).
 *
 * @since 2.0
 */
@Service
public class GuestPointsServiceImpl implements GuestPointsService {

    private final IdentityClient identityClient;
    private final PointsClient pointsClient;
    private final OrderService orderService;
    private final RedemptionSaga redemptionSaga;

    public GuestPointsServiceImpl(IdentityClient identityClient, PointsClient pointsClient,
                                  OrderService orderService, RedemptionSaga redemptionSaga) {
        this.identityClient = identityClient;
        this.pointsClient = pointsClient;
        this.orderService = orderService;
        this.redemptionSaga = redemptionSaga;
    }



    @Override
    public MyPointsVO getMyPoints(String uid) {
        IdentityUserDTO user = identityClient.getUser(uid);
        PointsAccountDTO account = pointsClient.getAccount(uid);
        MyPointsVO vo = new MyPointsVO();
        vo.setName(user.getName());
        vo.setLevelLabel(account.getLevelLabel());
        vo.setCurrentPoint(account.getCurrentPoint());
        vo.setRegisterTime(user.getRegisterTime());
        vo.setRedemptions(orderService.listByUid(uid).stream().map(this::toRedemptionVO).toList());
        vo.setHistory(pointsClient.getHistory(uid));
        return vo;
    }


    @Override
    public String redeem(RedemptionRequest request) {
        return redemptionSaga.redeem(request);
    }

    private RedemptionRecordVO toRedemptionVO(OrderDO order) {
        RedemptionRecordVO vo = new RedemptionRecordVO();
        vo.setOid(order.getOid());
        vo.setPid(order.getPid());
        vo.setProductName(order.getProductName());
        vo.setPointsUsed(order.getPointsUsed());
        vo.setCashUsed(order.getCashUsed());
        vo.setVoucherUsed(order.getVoucherUsed());
        vo.setStatus(order.getStatus());
        OrderStatusEnum status = OrderStatusEnum.fromCode(order.getStatus());
        vo.setStatusLabel(status != null ? status.getDescription() : "Unknown");
        vo.setGmtCreate(order.getGmtCreate());
        return vo;
    }

}
