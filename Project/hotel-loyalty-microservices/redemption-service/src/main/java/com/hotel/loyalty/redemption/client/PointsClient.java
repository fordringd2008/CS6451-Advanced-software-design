package com.hotel.loyalty.redemption.client;

import com.hotel.loyalty.redemption.common.Result;
import com.hotel.loyalty.redemption.vo.PointsHistoryVO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Map;

/**
 * Calls points-service (relaying the caller's token).
 *
 * @since 2.0
 */
@Component
public class PointsClient {

    private static final String SERVICE = "points-service";

    private final RestClient restClient;
    private final ServiceTokenProvider serviceTokens;

    public PointsClient(@Value("${loyalty.services.points-url}") String baseUrl,
                        ServiceTokenProvider serviceTokens) {
        this.restClient = RemoteCalls.restClient(baseUrl);
        this.serviceTokens = serviceTokens;
    }

    public PointsAccountDTO getAccount(String uid) {
        return RemoteCalls.call(SERVICE, () -> restClient.get()
                .uri("/api/points/{uid}/account", uid)
                .retrieve()
                .body(new ParameterizedTypeReference<Result<PointsAccountDTO>>() { }));
    }

    public List<PointsHistoryVO> getHistory(String uid) {
        return RemoteCalls.call(SERVICE, () -> restClient.get()
                .uri("/api/points/{uid}/history", uid)
                .retrieve()
                .body(new ParameterizedTypeReference<Result<List<PointsHistoryVO>>>() { }));
    }

    /** Saga step: deduct points for the order. */
    public void deduct(String uid, String oid, int points) {
        RemoteCalls.call(SERVICE, () -> restClient.post()
                .uri("/internal/points/{uid}/deduct", uid)
                .headers(h -> h.setBearerAuth(serviceTokens.token()))
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("oid", oid, "points", points))
                .retrieve()
                .body(new ParameterizedTypeReference<Result<Void>>() { }));
    }

    /** Compensation: refund the order's points. */
    public void refund(String uid, String oid) {
        RemoteCalls.call(SERVICE, () -> restClient.post()
                .uri("/internal/points/{uid}/refund", uid)
                .headers(h -> h.setBearerAuth(serviceTokens.token()))
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("oid", oid))
                .retrieve()
                .body(new ParameterizedTypeReference<Result<Void>>() { }));
    }
}
