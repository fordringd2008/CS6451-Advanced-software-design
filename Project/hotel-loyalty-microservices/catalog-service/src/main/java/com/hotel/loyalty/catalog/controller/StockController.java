package com.hotel.loyalty.catalog.controller;

import com.hotel.loyalty.catalog.common.Result;
import com.hotel.loyalty.catalog.dto.StockReservationRequest;
import com.hotel.loyalty.catalog.service.StockService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Saga steps called by redemption-service.
 *
 * @since 2.0
 */
@Tag(name = "Stock (internal)", description = "Redemption saga: reserve and release stock")
@RestController
public class StockController {

    private final StockService stockService;

    public StockController(StockService stockService) {
        this.stockService = stockService;
    }

    @Operation(summary = "Reserve stock for an order (idempotent per order)")
    @PostMapping("/internal/products/{pid}/reserve")
    public Result<Void> reserve(@PathVariable String pid, @Valid @RequestBody StockReservationRequest request) {
        stockService.reserve(pid, request.getOid(), request.getQuantity());
        return Result.success();
    }

    @Operation(summary = "Compensation: release the stock of an order (idempotent)")
    @PostMapping("/internal/stock-reservations/{oid}/release")
    public Result<Void> release(@PathVariable String oid) {
        stockService.release(oid);
        return Result.success();
    }
}
