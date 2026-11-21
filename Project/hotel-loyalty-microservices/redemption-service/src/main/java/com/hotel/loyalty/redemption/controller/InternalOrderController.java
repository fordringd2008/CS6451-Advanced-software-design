package com.hotel.loyalty.redemption.controller;

import com.hotel.loyalty.redemption.common.Result;
import com.hotel.loyalty.redemption.service.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Order facts other services need, published as an API instead of shared tables.
 *
 * @since 2.0
 */
@Tag(name = "Orders (internal)", description = "Used by catalog-service")
@RestController
public class InternalOrderController {

    private final OrderService orderService;

    public InternalOrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    @Operation(summary = "Count pending/paid orders for a product (service token; SecurityConfig allows SERVICE only)")
    @GetMapping("/internal/orders/active-count")
    public Result<Integer> activeCount(@RequestParam String pid) {
        return Result.success(orderService.countActiveByPid(pid));
    }
}
