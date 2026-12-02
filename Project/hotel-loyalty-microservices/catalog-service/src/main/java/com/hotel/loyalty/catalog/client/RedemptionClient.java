package com.hotel.loyalty.catalog.client;

import com.hotel.loyalty.catalog.common.Result;
import com.hotel.loyalty.catalog.vo.PaymentMethodVO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

/**
 * Calls redemption-service. Replaces the monolith's direct read of the
 * "order" table (orderMapper.countActiveByPid) — catalog no longer sees that table.
 *
 * @since 2.0
 */
@Component
public class RedemptionClient {

    private final RestClient restClient;
    private final ServiceTokenProvider serviceTokens;

    public RedemptionClient(@Value("${loyalty.services.redemption-url}") String baseUrl,
                            ServiceTokenProvider serviceTokens) {
        this.restClient = RemoteCalls.restClient(baseUrl);
        this.serviceTokens = serviceTokens;
    }

    /** Number of pending or paid orders that reference the product. */
    public int countActiveOrders(String pid) {
        Integer count = RemoteCalls.call("redemption-service", () -> restClient.get()
                .uri(uri -> uri.path("/internal/orders/active-count").queryParam("pid", pid).build())
                .headers(h -> h.setBearerAuth(serviceTokens.token()))
                .retrieve()
                .body(new ParameterizedTypeReference<Result<Integer>>() { }));
        return count == null ? 0 : count;
    }

    /**
     * Payment methods offered at checkout (owned by redemption-service). Relays the
     * signed-in guest's token; used by the confirm-payment page (UC3).
     */
    public List<PaymentMethodVO> listPaymentMethods() {
        return RemoteCalls.call("redemption-service", () -> restClient.get()
                .uri("/api/payment-methods")
                .retrieve()
                .body(new ParameterizedTypeReference<Result<List<PaymentMethodVO>>>() { }));
    }
}
