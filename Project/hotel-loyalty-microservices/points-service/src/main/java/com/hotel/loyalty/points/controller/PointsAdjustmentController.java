package com.hotel.loyalty.points.controller;

import com.hotel.loyalty.points.common.Result;
import com.hotel.loyalty.points.dto.PointsAdjustmentDTO;
import com.hotel.loyalty.points.service.PointsAdjustmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * UC5 Manually Add Points — admin REST endpoints.
 * <p>
 * Step 1 (verify member) is served by identity-service ({@code GET /api/admin/members/{uid}}),
 * because it reads the user account first. Steps 2-4 (submit → enqueue) return immediately
 * with a queue-accepted confirmation; steps 5-6 (credit points, create transaction) run
 * asynchronously in the JMS consumer.
 *
 * @author wukewei
 * @since 1.0
 */
@Tag(name = "UC5 Points Adjustment", description = "Admin manually add points — use case 5")
@RestController
@RequestMapping("/api/admin/points")
public class PointsAdjustmentController {

    private final PointsAdjustmentService pointsAdjustmentService;

    public PointsAdjustmentController(PointsAdjustmentService pointsAdjustmentService) {
        this.pointsAdjustmentService = pointsAdjustmentService;
    }


    @Operation(summary = "Submit points",
            description = "UC5 steps 2-4 — validates user status then enqueues; consumer credits asynchronously")
    @PostMapping("/adjustment")
    public Result<String> adjust(@Valid @RequestBody PointsAdjustmentDTO dto) {
        return Result.success(pointsAdjustmentService.adjustPoints(dto));
    }
}