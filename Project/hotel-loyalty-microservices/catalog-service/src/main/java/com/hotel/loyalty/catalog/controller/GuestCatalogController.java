package com.hotel.loyalty.catalog.controller;

import com.hotel.loyalty.catalog.common.CurrentUser;
import com.hotel.loyalty.catalog.common.Result;
import com.hotel.loyalty.catalog.service.GuestCatalogService;
import com.hotel.loyalty.catalog.vo.ConfirmPaymentVO;
import com.hotel.loyalty.catalog.vo.PointsMallVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * UC3 guest pages, moved here from redemption-service: the points mall and the
 * confirm-payment page read mostly product data, so Service Cutter assigns them to Catalog.
 * Only the signed-in guest may load their own pages (IDOR defence).
 *
 * @since 2.1
 */
@Tag(name = "Guest catalog", description = "Points mall and confirm-payment pages (UC3)")
@RestController
@RequestMapping("/api/guest")
public class GuestCatalogController {

    private final GuestCatalogService guestCatalogService;

    public GuestCatalogController(GuestCatalogService guestCatalogService) {
        this.guestCatalogService = guestCatalogService;
    }

    private static void checkOwnership(String uid) {
        if (!uid.equals(CurrentUser.uid())) {
            throw new AccessDeniedException("Not your resource");
        }
    }

    @Operation(summary = "UC3 — points mall: products in stock and the guest's balance")
    @GetMapping("/{uid}/points-mall")
    public Result<PointsMallVO> pointsMall(@PathVariable String uid) {
        checkOwnership(uid);
        return Result.success(guestCatalogService.getPointsMall(uid));
    }

    @Operation(summary = "UC3 — confirm payment: price, balance and payment methods")
    @GetMapping("/{uid}/confirm-payment/{pid}")
    public Result<ConfirmPaymentVO> confirmPayment(@PathVariable String uid, @PathVariable String pid) {
        checkOwnership(uid);
        return Result.success(guestCatalogService.getConfirmPayment(uid, pid));
    }
}
