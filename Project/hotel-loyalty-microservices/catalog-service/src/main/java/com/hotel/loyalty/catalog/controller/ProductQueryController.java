package com.hotel.loyalty.catalog.controller;

import com.hotel.loyalty.catalog.common.Result;
import com.hotel.loyalty.catalog.domain.ProductDO;
import com.hotel.loyalty.catalog.mapper.ProductMapper;
import com.hotel.loyalty.catalog.vo.ProductAdminVO;
import com.hotel.loyalty.catalog.vo.ProductVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Read-only product endpoints for any signed-in user (used by redemption-service).
 *
 * @since 2.0
 */
@Tag(name = "Products", description = "Product catalog (read)")
@RestController
@RequestMapping("/api/products")
public class ProductQueryController {

    private final ProductMapper productMapper;

    public ProductQueryController(ProductMapper productMapper) {
        this.productMapper = productMapper;
    }

    @Operation(summary = "Products in stock (points mall)")
    @GetMapping
    public Result<List<ProductVO>> available() {
        return Result.success(productMapper.selectAvailable().stream().map(p -> {
            ProductVO vo = new ProductVO();
            vo.setPid(p.getPid());
            vo.setName(p.getName());
            vo.setImageUrl(p.getImageUrl());
            vo.setTotalPointsRequired(p.getTotalPointsRequired());
            return vo;
        }).toList());
    }

    @Operation(summary = "Product detail, including min points and remaining stock")
    @GetMapping("/{pid}")
    public Result<ProductAdminVO> detail(@PathVariable String pid) {
        ProductDO product = productMapper.selectByPid(pid);
        if (product == null) {
            throw new IllegalArgumentException("product not found: " + pid);
        }
        ProductAdminVO vo = new ProductAdminVO();
        vo.setPid(product.getPid());
        vo.setName(product.getName());
        vo.setImageUrl(product.getImageUrl());
        vo.setTotalPointsRequired(product.getTotalPointsRequired());
        vo.setMinPointsRequired(product.getMinPointsRequired());
        vo.setRemainingStock(product.getRemainingStock());
        vo.setTotalStock(product.getTotalStock());
        return Result.success(vo);
    }
}
