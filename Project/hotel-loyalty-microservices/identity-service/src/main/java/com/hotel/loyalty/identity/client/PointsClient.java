package com.hotel.loyalty.identity.client;

import com.hotel.loyalty.identity.common.Result;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Calls points-service (relaying the caller's token), for the level and balance shown
 * next to the account data that identity-service owns.
 *
 * @since 2.1
 */
@Component
public class PointsClient {

    private final RestClient restClient;

    public PointsClient(@Value("${loyalty.services.points-url}") String baseUrl) {
        this.restClient = RemoteCalls.restClient(baseUrl);
    }

    public PointsAccountDTO getAccount(String uid) {
        return RemoteCalls.call("points-service", () -> restClient.get()
                .uri("/api/points/{uid}/account", uid)
                .retrieve()
                .body(new ParameterizedTypeReference<Result<PointsAccountDTO>>() { }));
    }
}
