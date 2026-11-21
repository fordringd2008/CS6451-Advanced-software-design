package com.hotel.loyalty.catalog.service.impl;

import com.hotel.loyalty.catalog.client.RedemptionClient;
import com.hotel.loyalty.catalog.domain.ProductDO;
import com.hotel.loyalty.catalog.dto.ProductCreateDTO;
import com.hotel.loyalty.catalog.dto.ProductUpdateDTO;
import com.hotel.loyalty.catalog.mapper.ProductMapper;
import com.hotel.loyalty.catalog.service.ProductManagementService;
import com.hotel.loyalty.catalog.vo.ProductAdminVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * UC6 product management. Same rules as the monolith; the only change is the
 * delete check (Extension 6a), which now asks redemption-service instead of
 * reading the order table directly.
 *
 * @since 2.0
 */
@Service
@Transactional
public class ProductManagementServiceImpl implements ProductManagementService {

    private static final Logger log = LoggerFactory.getLogger(ProductManagementServiceImpl.class);

    private final ProductMapper productMapper;
    private final RedemptionClient redemptionClient;

    public ProductManagementServiceImpl(ProductMapper productMapper, RedemptionClient redemptionClient) {
        this.productMapper = productMapper;
        this.redemptionClient = redemptionClient;
    }

    @Override
    public List<ProductAdminVO> listProducts() {
        return productMapper.selectAll().stream().map(ProductManagementServiceImpl::toAdminVO).toList();
    }

    @Override
    public ProductAdminVO getProductByPid(String pid) {
        return toAdminVO(findProduct(pid));
    }

    @Override
    public String createProduct(ProductCreateDTO dto) {
        if (dto.getMinPointsRequired() > dto.getTotalPointsRequired()) {
            throw new IllegalArgumentException("min points required (" + dto.getMinPointsRequired()
                    + ") cannot exceed total points required (" + dto.getTotalPointsRequired() + ")");
        }
        LocalDateTime now = LocalDateTime.now();
        ProductDO product = new ProductDO();
        product.setPid("P-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        product.setName(dto.getName());
        product.setImageUrl(dto.getImageUrl());
        product.setTotalPointsRequired(dto.getTotalPointsRequired());
        product.setMinPointsRequired(dto.getMinPointsRequired());
        product.setTotalStock(dto.getTotalStock());
        product.setRemainingStock(dto.getTotalStock());
        product.setGmtCreate(now);
        product.setGmtModified(now);
        productMapper.insert(product);
        log.info("product created: pid={}, name={}", product.getPid(), product.getName());
        return product.getPid();
    }

    @Override
    public void updateProduct(ProductUpdateDTO dto) {
        if (dto.getMinPointsRequired() > dto.getTotalPointsRequired()) {
            throw new IllegalArgumentException("min points required (" + dto.getMinPointsRequired()
                    + ") cannot exceed total points required (" + dto.getTotalPointsRequired() + ")");
        }
        if (dto.getRemainingStock() > dto.getTotalStock()) {
            throw new IllegalArgumentException("remaining stock (" + dto.getRemainingStock()
                    + ") cannot exceed total stock (" + dto.getTotalStock() + ")");
        }
        findProduct(dto.getPid());
        ProductDO product = new ProductDO();
        product.setPid(dto.getPid());
        product.setName(dto.getName());
        product.setImageUrl(dto.getImageUrl());
        product.setTotalPointsRequired(dto.getTotalPointsRequired());
        product.setMinPointsRequired(dto.getMinPointsRequired());
        product.setTotalStock(dto.getTotalStock());
        product.setRemainingStock(dto.getRemainingStock());
        product.setGmtModified(LocalDateTime.now());
        productMapper.updateByPid(product);
        log.info("product updated: pid={}", dto.getPid());
    }

    @Override
    public void deleteProduct(String pid) {
        findProduct(pid);
        // UC6 Extension 6a: block delete if pending/paid orders exist (asked via API, not via SQL)
        int activeOrders = redemptionClient.countActiveOrders(pid);
        if (activeOrders > 0) {
            throw new IllegalStateException(
                    "cannot delete product " + pid + ": " + activeOrders + " active order(s) reference it");
        }
        productMapper.deleteByPid(pid);
        log.info("product deleted: pid={}", pid);
    }

    private ProductDO findProduct(String pid) {
        ProductDO product = productMapper.selectByPid(pid);
        if (product == null) {
            throw new IllegalArgumentException("product not found: " + pid);
        }
        return product;
    }

    static ProductAdminVO toAdminVO(ProductDO product) {
        ProductAdminVO vo = new ProductAdminVO();
        vo.setPid(product.getPid());
        vo.setName(product.getName());
        vo.setImageUrl(product.getImageUrl());
        vo.setTotalPointsRequired(product.getTotalPointsRequired());
        vo.setMinPointsRequired(product.getMinPointsRequired());
        vo.setRemainingStock(product.getRemainingStock());
        vo.setTotalStock(product.getTotalStock());
        return vo;
    }
}
