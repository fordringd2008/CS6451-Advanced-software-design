package com.hotel.loyalty.points.controller;

import com.hotel.loyalty.points.common.CurrentUser;
import com.hotel.loyalty.points.common.Result;
import com.hotel.loyalty.points.dto.OrderPointsRequest;
import com.hotel.loyalty.points.dto.OrderRefundRequest;
import com.hotel.loyalty.points.service.PointsAccountService;
import com.hotel.loyalty.points.vo.PointsAccountVO;
import com.hotel.loyalty.points.vo.PointsHistoryVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Points balance and history, plus the saga steps called by redemption-service.
 * Every endpoint is limited to the user themself or a manager.
 *
 * @since 2.0
 */
@Tag(name = "Points accounts", description = "Balance, history and redemption saga steps")
@RestController
public class PointsAccountController {

    private final PointsAccountService pointsAccountService;

    public PointsAccountController(PointsAccountService pointsAccountService) {
        this.pointsAccountService = pointsAccountService;
    }

    @Operation(summary = "Points balance and level")
    @GetMapping("/api/points/{uid}/account")
    public Result<PointsAccountVO> account(@PathVariable String uid) {
        CurrentUser.checkSelfOrManager(uid);
        return Result.success(pointsAccountService.getAccount(uid));
    }

    @Operation(summary = "Points history")
    @GetMapping("/api/points/{uid}/history")
    public Result<List<PointsHistoryVO>> history(@PathVariable String uid) {
        CurrentUser.checkSelfOrManager(uid);
        return Result.success(pointsAccountService.getHistory(uid));
    }

    @Operation(summary = "Saga step: deduct points for an order (idempotent per order)")
    @PostMapping("/internal/points/{uid}/deduct")
    public Result<Void> deduct(@PathVariable String uid, @Valid @RequestBody OrderPointsRequest request) {
        pointsAccountService.deductForOrder(uid, request.getOid(), request.getPoints());
        return Result.success();
    }

    @Operation(summary = "Saga compensation: refund the points of an order (idempotent)")
    @PostMapping("/internal/points/{uid}/refund")
    public Result<Void> refund(@PathVariable String uid, @Valid @RequestBody OrderRefundRequest request) {
        pointsAccountService.refundForOrder(uid, request.getOid());
        return Result.success();
    }
}
