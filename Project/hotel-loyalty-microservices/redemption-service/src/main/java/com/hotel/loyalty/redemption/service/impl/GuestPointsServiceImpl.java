package com.hotel.loyalty.redemption.service.impl;

import com.hotel.loyalty.redemption.client.CatalogClient;
import com.hotel.loyalty.redemption.client.CatalogProductDTO;
import com.hotel.loyalty.redemption.client.IdentityClient;
import com.hotel.loyalty.redemption.client.IdentityUserDTO;
import com.hotel.loyalty.redemption.client.PointsAccountDTO;
import com.hotel.loyalty.redemption.client.PointsClient;
import com.hotel.loyalty.redemption.domain.OrderDO;
import com.hotel.loyalty.redemption.domain.PaymentMethodDO;
import com.hotel.loyalty.redemption.dto.RedemptionRequest;
import com.hotel.loyalty.redemption.enums.OrderStatusEnum;
import com.hotel.loyalty.redemption.mapper.PaymentMethodMapper;
import com.hotel.loyalty.redemption.saga.RedemptionSaga;
import com.hotel.loyalty.redemption.service.GuestPointsService;
import com.hotel.loyalty.redemption.service.OrderService;
import com.hotel.loyalty.redemption.vo.AccountVO;
import com.hotel.loyalty.redemption.vo.ConfirmPaymentVO;
import com.hotel.loyalty.redemption.vo.MyPointsVO;
import com.hotel.loyalty.redemption.vo.PaymentMethodVO;
import com.hotel.loyalty.redemption.vo.PointsMallVO;
import com.hotel.loyalty.redemption.vo.RedemptionRecordVO;
import org.springframework.stereotype.Service;

/**
 * Guest operations. Same response shapes as the monolith's GuestPointsServiceImpl,
 * but each piece of data now comes from the service that owns it.
 *
 * @since 2.0
 */
@Service
public class GuestPointsServiceImpl implements GuestPointsService {

    private final IdentityClient identityClient;
    private final PointsClient pointsClient;
    private final CatalogClient catalogClient;
    private final OrderService orderService;
    private final PaymentMethodMapper paymentMethodMapper;
    private final RedemptionSaga redemptionSaga;

    public GuestPointsServiceImpl(IdentityClient identityClient, PointsClient pointsClient,
                                  CatalogClient catalogClient, OrderService orderService,
                                  PaymentMethodMapper paymentMethodMapper, RedemptionSaga redemptionSaga) {
        this.identityClient = identityClient;
        this.pointsClient = pointsClient;
        this.catalogClient = catalogClient;
        this.orderService = orderService;
        this.paymentMethodMapper = paymentMethodMapper;
        this.redemptionSaga = redemptionSaga;
    }

    @Override
    public AccountVO getAccount(String uid) {
        IdentityUserDTO user = identityClient.getUser(uid);
        PointsAccountDTO account = pointsClient.getAccount(uid);
        AccountVO vo = new AccountVO();
        vo.setUid(user.getUid());
        vo.setName(user.getName());
        vo.setRole(user.getRole());
        vo.setRoleLabel(user.getRoleLabel());
        vo.setStatus(user.getStatus());
        vo.setStatusLabel(user.getStatusLabel());
        vo.setLevelLabel(account.getLevelLabel());
        vo.setCurrentPoint(account.getCurrentPoint());
        vo.setRegisterTime(user.getRegisterTime());
        return vo;
    }

    @Override
    public PointsMallVO getPointsMall(String uid) {
        PointsMallVO vo = new PointsMallVO();
        vo.setCurrentPoint(pointsClient.getAccount(uid).getCurrentPoint());
        vo.setProducts(catalogClient.listAvailable());
        return vo;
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
    public ConfirmPaymentVO getConfirmPayment(String uid, String pid) {
        CatalogProductDTO product = catalogClient.getProduct(pid);
        ConfirmPaymentVO vo = new ConfirmPaymentVO();
        vo.setPid(product.getPid());
        vo.setName(product.getName());
        vo.setImageUrl(product.getImageUrl());
        vo.setTotalPointsRequired(product.getTotalPointsRequired());
        vo.setMinPointsRequired(product.getMinPointsRequired());
        vo.setAvailableBalance(pointsClient.getAccount(uid).getCurrentPoint());
        vo.setPaymentMethods(paymentMethodMapper.selectAll().stream().map(this::toPaymentMethodVO).toList());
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

    private PaymentMethodVO toPaymentMethodVO(PaymentMethodDO method) {
        PaymentMethodVO vo = new PaymentMethodVO();
        vo.setPmid(method.getPmid());
        vo.setName(method.getName());
        return vo;
    }
}
