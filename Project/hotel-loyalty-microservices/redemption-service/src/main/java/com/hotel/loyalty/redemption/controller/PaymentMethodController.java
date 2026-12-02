package com.hotel.loyalty.redemption.controller;

import com.hotel.loyalty.redemption.common.Result;
import com.hotel.loyalty.redemption.mapper.PaymentMethodMapper;
import com.hotel.loyalty.redemption.vo.PaymentMethodVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Publishes the payment methods this service owns, for any signed-in caller.
 * catalog-service reads them for the confirm-payment page (UC3).
 *
 * @since 2.1
 */
@Tag(name = "Payment methods", description = "Payment methods offered at checkout (read)")
@RestController
public class PaymentMethodController {

    private final PaymentMethodMapper paymentMethodMapper;

    public PaymentMethodController(PaymentMethodMapper paymentMethodMapper) {
        this.paymentMethodMapper = paymentMethodMapper;
    }

    @Operation(summary = "List payment methods")
    @GetMapping("/api/payment-methods")
    public Result<List<PaymentMethodVO>> list() {
        return Result.success(paymentMethodMapper.selectAll().stream().map(m -> {
            PaymentMethodVO vo = new PaymentMethodVO();
            vo.setPmid(m.getPmid());
            vo.setName(m.getName());
            return vo;
        }).toList());
    }
}
