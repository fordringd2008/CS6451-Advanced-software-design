package com.hotel.loyalty.catalog.service.impl;

import com.hotel.loyalty.catalog.client.PointsClient;
import com.hotel.loyalty.catalog.client.RedemptionClient;
import com.hotel.loyalty.catalog.domain.ProductDO;
import com.hotel.loyalty.catalog.mapper.ProductMapper;
import com.hotel.loyalty.catalog.service.GuestCatalogService;
import com.hotel.loyalty.catalog.vo.ConfirmPaymentVO;
import com.hotel.loyalty.catalog.vo.PointsMallVO;
import com.hotel.loyalty.catalog.vo.ProductVO;
import org.springframework.stereotype.Service;

/**
 * Guest catalog pages. Product data comes from this service's own table; the balance
 * comes from points-service and the payment methods from redemption-service.
 *
 * @since 2.1
 */
@Service
public class GuestCatalogServiceImpl implements GuestCatalogService {

    private final ProductMapper productMapper;
    private final PointsClient pointsClient;
    private final RedemptionClient redemptionClient;

    public GuestCatalogServiceImpl(ProductMapper productMapper, PointsClient pointsClient,
                                   RedemptionClient redemptionClient) {
        this.productMapper = productMapper;
        this.pointsClient = pointsClient;
        this.redemptionClient = redemptionClient;
    }

    @Override
    public PointsMallVO getPointsMall(String uid) {
        PointsMallVO vo = new PointsMallVO();
        vo.setProducts(productMapper.selectAvailable().stream().map(this::toProductVO).toList());
        vo.setCurrentPoint(pointsClient.getAccount(uid).getCurrentPoint());
        return vo;
    }

    @Override
    public ConfirmPaymentVO getConfirmPayment(String uid, String pid) {
        ProductDO product = productMapper.selectByPid(pid);
        if (product == null) {
            throw new IllegalArgumentException("product not found: " + pid);
        }
        ConfirmPaymentVO vo = new ConfirmPaymentVO();
        vo.setPid(product.getPid());
        vo.setName(product.getName());
        vo.setImageUrl(product.getImageUrl());
        vo.setTotalPointsRequired(product.getTotalPointsRequired());
        vo.setMinPointsRequired(product.getMinPointsRequired());
        vo.setAvailableBalance(pointsClient.getAccount(uid).getCurrentPoint());
        vo.setPaymentMethods(redemptionClient.listPaymentMethods());
        return vo;
    }

    private ProductVO toProductVO(ProductDO product) {
        ProductVO vo = new ProductVO();
        vo.setPid(product.getPid());
        vo.setName(product.getName());
        vo.setImageUrl(product.getImageUrl());
        vo.setTotalPointsRequired(product.getTotalPointsRequired());
        return vo;
    }
}
