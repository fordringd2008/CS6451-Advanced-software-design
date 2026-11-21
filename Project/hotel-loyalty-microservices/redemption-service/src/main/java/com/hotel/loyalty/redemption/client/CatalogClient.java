package com.hotel.loyalty.redemption.client;

import com.hotel.loyalty.redemption.common.Result;
import com.hotel.loyalty.redemption.vo.ProductVO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/**
 * Calls catalog-service (relaying the caller's token).
 *
 * @since 2.0
 */
@Component
public class CatalogClient {

    private static final String SERVICE = "catalog-service";

    private final RestClient restClient;
    private final ServiceTokenProvider serviceTokens;

    public CatalogClient(@Value("${loyalty.services.catalog-url}") String baseUrl,
                         ServiceTokenProvider serviceTokens) {
        this.restClient = RemoteCalls.restClient(baseUrl);
        this.serviceTokens = serviceTokens;
    }

    public List<ProductVO> listAvailable() {
        return RemoteCalls.call(SERVICE, () -> restClient.get()
                .uri("/api/products")
                .retrieve()
                .body(new ParameterizedTypeReference<Result<List<ProductVO>>>() { }));
    }

    public CatalogProductDTO getProduct(String pid) {
        return RemoteCalls.call(SERVICE, () -> restClient.get()
                .uri("/api/products/{pid}", pid)
                .retrieve()
                .body(new ParameterizedTypeReference<Result<CatalogProductDTO>>() { }));
    }

    /** Saga step: reserve stock for the order. */
    public void reserveStock(String pid, String oid, int quantity) {
        RemoteCalls.call(SERVICE, () -> restClient.post()
                .uri("/internal/products/{pid}/reserve", pid)
                .headers(h -> h.setBearerAuth(serviceTokens.token()))
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("oid", oid, "quantity", quantity))
                .retrieve()
                .body(new ParameterizedTypeReference<Result<Void>>() { }));
    }

    /** Compensation: give the order's stock back. */
    public void releaseStock(String oid) {
        RemoteCalls.call(SERVICE, () -> restClient.post()
                .uri("/internal/stock-reservations/{oid}/release", oid)
                .headers(h -> h.setBearerAuth(serviceTokens.token()))
                .retrieve()
                .body(new ParameterizedTypeReference<Result<Void>>() { }));
    }
}
