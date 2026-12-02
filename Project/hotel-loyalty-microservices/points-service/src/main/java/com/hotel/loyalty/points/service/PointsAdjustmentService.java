package com.hotel.loyalty.points.service;

import com.hotel.loyalty.points.dto.PointsAdjustmentDTO;

/**
 * UC5 Manually Add Points — service layer.
 * <p>
 * Flow (use case steps 2-6; step 1, verify member, is in identity-service):
 * check the user status (precondition 2) → enqueue the adjustment (step 4) → consumer credits points asynchronously
 * (steps 5-6, with automatic retry).
 *
 * @author wukewei
 * @since 1.0
 */
public interface PointsAdjustmentService {

    /**
     * UC5 steps 2-4: validate user status, then enqueue the points adjustment.
     * The consumer credits currentPoint and creates a PointsTransaction
     * asynchronously (steps 5-6).
     *
     * @param dto adjustment request (uid, points, optional reason)
     * @return confirmation message for the GUI queue-status area
     * @throws IllegalArgumentException if the user does not exist
     * @throws IllegalStateException    if the user status is not normal (precondition 2)
     */
    String adjustPoints(PointsAdjustmentDTO dto);
}