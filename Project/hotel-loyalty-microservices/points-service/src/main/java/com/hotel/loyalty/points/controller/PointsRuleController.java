package com.hotel.loyalty.points.controller;

import com.hotel.loyalty.points.common.Result;
import com.hotel.loyalty.points.dto.PointsRuleDTO;
import com.hotel.loyalty.points.service.PointsRuleService;
import com.hotel.loyalty.points.vo.RuleAdminVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * UC4 Manage Points Rules — admin REST endpoints.
 * <p>
 * No DELETE endpoint: rules are never hard-deleted (audit trail preserved,
 * matching the GUI prototype which only shows an edit button).
 *
 * @author wukewei
 * @since 1.0
 */
@Tag(name = "UC4 Points Rules", description = "Admin points rule management — use case 4")
@RestController
@RequestMapping("/api/admin/rules")
public class PointsRuleController {

    private final PointsRuleService pointsRuleService;

    public PointsRuleController(PointsRuleService pointsRuleService) {
        this.pointsRuleService = pointsRuleService;
    }

    @Operation(summary = "Rule list", description = "All rules for the admin table (GUI points-rules tab)")
    @GetMapping
    public Result<List<RuleAdminVO>> list() {
        return Result.success(pointsRuleService.listRules());
    }

    @Operation(summary = "Rule detail", description = "Get one rule by business key")
    @GetMapping("/{prid}")
    public Result<RuleAdminVO> get(
            @Parameter(description = "Rule business key", example = "PR-L1")
            @PathVariable String prid) {
        return Result.success(pointsRuleService.getRuleByPrid(prid));
    }

    @Operation(summary = "Create rule", description = "UC4 step 2-3 — validates type/threshold/ratio then saves")
    @PostMapping
    public Result<String> create(@Valid @RequestBody PointsRuleDTO dto) {
        return Result.success(pointsRuleService.createRule(dto));
    }

    @Operation(summary = "Edit rule", description = "UC4 step 2-3 — validates then updates an existing rule")
    @PutMapping("/{prid}")
    public Result<Void> update(
            @Parameter(description = "Rule business key", example = "PR-L1")
            @PathVariable String prid,
            @Valid @RequestBody PointsRuleDTO dto) {
        pointsRuleService.updateRule(prid, dto);
        return Result.success();
    }
}